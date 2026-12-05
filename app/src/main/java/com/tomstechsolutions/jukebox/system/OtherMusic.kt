package com.tomstechsolutions.jukebox.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.media.MediaMetadata
import android.media.audiofx.Visualizer
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.ui.EdgeLight
import com.tomstechsolutions.jukebox.ui.ViewOwner
import com.tomstechsolutions.jukebox.ui.screenCorner
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 0.9.11 – Viền theo nhạc của app khác (Spotify, YouTube Music, Samsung Music…). "Truy cập thông báo" tells us which
 * app is playing and what; the microphone permission lets Android's Visualizer measure the sound going to the speaker
 * (nothing is recorded, saved or sent). Without it the edge runs on a gentle made-up beat. The edge sits in a see-through,
 * untouchable window over the other app while it plays.
 */
class MusicWatch : NotificationListenerService() {
    override fun onListenerConnected() { OtherMusic.start(this) }
    override fun onListenerDisconnected() { OtherMusic.stop() }
}

object OtherMusic {
    val playing = mutableStateOf(false)
    val app = mutableStateOf("")          // package name of the app playing
    val title = mutableStateOf("")
    val seenApps = mutableStateOf<List<String>>(emptyList())
    private var msm: MediaSessionManager? = null
    private var ctx: Context? = null
    private val h = Handler(Looper.getMainLooper())
    private var controllers: List<MediaController> = emptyList()
    private val cbs = HashMap<MediaController, MediaController.Callback>()

    fun hasAccess(c: Context): Boolean = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")?.contains(c.packageName) == true
    fun askAccess(c: Context) { try { c.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { } }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list -> watch(list ?: emptyList()) }

    fun start(c: Context) {
        ctx = c.applicationContext
        try {
            val m = c.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager; msm = m
            val comp = ComponentName(c, MusicWatch::class.java)
            m.addOnActiveSessionsChangedListener(sessionsListener, comp, h)
            watch(m.getActiveSessions(comp))
        } catch (_: Exception) { }
    }
    fun stop() {
        try { msm?.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: Exception) { }
        controllers.forEach { mc -> cbs.remove(mc)?.let { mc.unregisterCallback(it) } }; controllers = emptyList()
        set(false, "", "")
    }

    private fun watch(list: List<MediaController>) {
        controllers.forEach { mc -> cbs.remove(mc)?.let { try { mc.unregisterCallback(it) } catch (_: Exception) { } } }
        val mine = ctx?.packageName
        controllers = list.filter { it.packageName != mine }
        controllers.forEach { mc -> val cb = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) { pick() }
            override fun onMetadataChanged(metadata: MediaMetadata?) { pick() }
        }; cbs[mc] = cb; try { mc.registerCallback(cb, h) } catch (_: Exception) { } }
        seenApps.value = (seenApps.value + controllers.map { it.packageName }).distinct()
        pick()
    }

    private fun pick() {
        val off = Prefs.otherEdgeOff.value.split('\n').toSet()
        val p = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING && it.packageName !in off }
        set(p != null, p?.packageName ?: "", p?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "")
    }

    private fun set(on: Boolean, pkg: String, t: String) {
        playing.value = on; app.value = pkg; title.value = t
        ctx?.let { c -> if (on && Prefs.otherEdge.value && !Core.playing.value) { OtherViz.start(c); OtherEdgeOverlay.show(c) } else { OtherViz.stop(); OtherEdgeOverlay.hide() } }
    }
    fun refresh() = pick()

    fun appName(c: Context, pkg: String): String = try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString() } catch (_: Exception) { pkg }
}

/** Sound levels of everything going to the speaker (Visualizer on the output mix). Needs the microphone permission. */
object OtherViz {
    private var v: Visualizer? = null
    private var avgEnergy = 0f
    fun start(c: Context) {
        if (v != null) return
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { Core.realLevels = false; return }
        try {
            val vis = Visualizer(0)
            vis.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            vis.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(vz: Visualizer?, waveform: ByteArray?, rate: Int) {}
                override fun onFftDataCapture(vz: Visualizer?, fft: ByteArray?, rate: Int) { fft?.let { onFft(it) } }
            }, Visualizer.getMaxCaptureRate() / 2, false, true)
            vis.enabled = true; v = vis; Core.realLevels = true
        } catch (_: Exception) { Core.realLevels = false }
    }
    private fun onFft(fft: ByteArray) {
        val n = fft.size / 2; val out = FloatArray(24); var energy = 0f
        for (b in 0 until 24) {
            val lo = max(1, (n * (2.0.pow(b / 24.0 * 9.5) / 2.0.pow(9.5))).toInt()); val hi = max(lo + 1, min(n - 1, (n * (2.0.pow((b + 1) / 24.0 * 9.5) / 2.0.pow(9.5))).toInt()))
            var m = 0f; for (k in lo until hi) m = max(m, hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat()))
            val db = (ln(1 + m) / ln(129f)).coerceIn(0f, 1f); out[b] = db; energy += db
        }
        val prev = Core.levels.value; Core.levels.value = FloatArray(24) { max(out[it], prev[it] * 0.82f) }
        avgEnergy = avgEnergy * 0.92f + energy * 0.08f
        if (energy > avgEnergy * 1.35f && energy > 4f) Core.beat.longValue = System.currentTimeMillis()
    }
    fun stop() { try { v?.enabled = false; v?.release() } catch (_: Exception) { }; if (v != null) { v = null; Core.realLevels = false } }
}

/** The edge over the other app: see-through, untouchable, only while that app plays and Tom's Jukebox is not in front. */
object OtherEdgeOverlay {
    private var view: ComposeView? = null
    private var owner: ViewOwner? = null
    var appInFront = false
    fun canDraw(c: Context) = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c)
    fun askDraw(c: Context) { try { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { } }

    @SuppressLint("ClickableViewAccessibility")
    fun show(c: Context) {
        if (view != null || appInFront || !canDraw(c)) return
        try {
            val app = c.applicationContext; val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            if (Build.VERSION.SDK_INT >= 31) lp.alpha = 0.8f
            val o = ViewOwner(); o.start()
            val v = ComposeView(app).apply { o.attach(this); setContent { EdgeLight(Modifier.fillMaxSize(), screenCorner(), effectOverride = Prefs.otherEdgeEffect.value.takeIf { it >= 0 }, force = true) } }
            wm.addView(v, lp); view = v; owner = o
        } catch (_: Exception) { view = null }
    }
    fun hide() {
        val v = view ?: return
        try { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (_: Exception) { }
        owner?.stop(); view = null; owner = null
    }
}
