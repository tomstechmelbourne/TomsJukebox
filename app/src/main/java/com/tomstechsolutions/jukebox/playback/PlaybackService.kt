package com.tomstechsolutions.jukebox.playback

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.system.LockActivity
import com.tomstechsolutions.jukebox.system.Widgets
import com.tomstechsolutions.jukebox.ui.MainActivity
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import com.tomstechsolutions.jukebox.t
import kotlin.math.sqrt

/** Background playback (foreground service type mediaPlayback, as Android 14–17 require). The session it publishes
 *  is what the lock screen, notification, Samsung Now Bar, Bluetooth cars and watches show. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    lateinit var player: ExoPlayer
    private var session: MediaSession? = null
    private lateinit var sp: SessionPlayer
    private var retries = 0
    val eq = EqEngine()
    lateinit var viz: Viz
    lateinit var recorder: Recorder
    private val scope = MainScope()
    val sleep = SleepTimer(scope) { if (::player.isInitialized) player else null }
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        viz = Viz(this)
        recorder = Recorder(this)
        // DSD (.dsf / .dff) songs come as "dsd:<uri>" and are turned into PCM on the loading thread first
        // 0.9.16: radio streams can come from RadioTap's memory ("tap://…") so Tom can go back 30 seconds
        RadioTap.onTitle = { t -> main.post { if (t.isNotBlank() && Core.kind.value == "radio" && Core.tapG >= 0) { Core.artist.value = t; Core.radioSong.value = t; updateWidgets(); refreshCard() } } }
        RadioTap.onBytes = { n -> DataUse.add(n) }
        val dataFactory = androidx.media3.datasource.ResolvingDataSource.Factory(TapFactory(this)) { spec ->
            if (spec.uri.scheme == "dsd") {
                val orig = spec.uri.schemeSpecificPart
                val wav = com.tomstechsolutions.jukebox.data.HiRes.dsdToWav(this, orig) ?: throw java.io.IOException("DSD")
                spec.buildUpon().setUri(Uri.fromFile(wav)).build()
            } else spec
        }
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataFactory))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { PlayLog.add((if (playWhenReady) "▶ phát" else "⏸ dừng") + " — " + PlayLog.pwrName(reason)) }
            override fun onPlaybackSuppressionReasonChanged(r: Int) { if (r != 0) PlayLog.add("tạm im (app khác giữ âm thanh / loa), mã $r") }
            override fun onAudioSessionIdChanged(audioSessionId: Int) { eq.attach(audioSessionId); viz.attach(audioSessionId) }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) sleep.onAutoTransition()
                mediaItem?.mediaId?.let { id -> com.tomstechsolutions.jukebox.data.Library.byUri(id)?.let { com.tomstechsolutions.jukebox.ui.History.add(this@PlaybackService, it) } }
                Core.saveQueue(); updateWidgets()
                LockMedia.reconnecting = false; LockMedia.paused = null; retries = 0
                mediaItem?.mediaId?.let { id -> if (id.startsWith("content:") || id.startsWith("file:")) com.tomstechsolutions.jukebox.ui.PlayStats.add(id) }   // 0.9.13 Nghe Nhiều
                mediaItem?.mediaId?.let { Core.onEpisodeStarts(it, reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) }   // 0.9.14: next part of a book → Đang Nghe Dở
                Core.radioSong.value = if (Core.tapG >= 0 && RadioTap.active(Core.tapG)) RadioTap.title else ""   // 0.9.12: the last station's song name must not stay on the new station's card
                main.postDelayed({ refreshButtons(); loadLyrics() }, 300)
            }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED || state == Player.STATE_IDLE) PlayLog.add("trạng thái " + PlayLog.stateName(state)); if (state == Player.STATE_ENDED) sleep.onEnded(); updateWidgets()
                // 0.9.16: the memory stream of a station ended (connection lost for good) → open the station again, at most 3 times
                if (state == Player.STATE_ENDED && player.mediaMetadata.extras?.getString("kind") == "radio" && retries < 3) { retries++; main.postDelayed({ Core.station.value?.let { Core.playStation(it) } }, 2000) } }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateWidgets()
                main.removeCallbacks(cardWatch); if (isPlaying && LockMedia.enabled) main.postDelayed(cardWatch, 9000)
                try { com.tomstechsolutions.jukebox.system.OtherMusic.refresh() } catch (_: Exception) { }
                if (isPlaying && (LockMedia.reconnecting || LockMedia.paused != null)) { LockMedia.reconnecting = false; LockMedia.paused = null; retries = 0; refreshCard() }
                main.removeCallbacks(widgetTick); if (isPlaying) main.postDelayed(widgetTick, 20_000)
                if (!isPlaying) { Core.saveQueue(); Core.savePodPos() }
                setShake(isPlaying && Prefs.shakeSkip.value)
            }
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) { updateWidgets() }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { applyReplayGain(tracks) }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                PlayLog.add("lỗi phát: " + error.errorCodeName + " " + (error.cause?.javaClass?.simpleName ?: ""))
                // radio dropped: "Đang nối lại…" on the card, try 3 times, then suggest another station of the same group
                if (player.mediaMetadata.extras?.getString("kind") != "radio") return
                if (retries < 3) { retries++; LockMedia.reconnecting = true; refreshCard()
                    main.postDelayed({ try { player.prepare(); player.play() } catch (_: Exception) { } }, 3000L * retries) }
                else { LockMedia.reconnecting = false
                    val alt = neighbourStation(1)
                    LockMedia.paused = t("Station paused", "Đài tạm ngưng") + (alt?.let { " · " + t("try ", "thử ") + it.name + "?" } ?: ""); refreshCard() }
            }
            override fun onMetadata(metadata: androidx.media3.common.Metadata) {
                // radio: the song name the station sends (ICY StreamTitle)
                for (i in 0 until metadata.length()) {
                    val e = metadata.get(i)
                    if (e is androidx.media3.extractor.metadata.icy.IcyInfo && !e.title.isNullOrBlank() && Core.kind.value == "radio") {
                        Core.artist.value = e.title!!; Core.radioSong.value = e.title!!; updateWidgets(); refreshCard()
                    }
                }
            }
        })
        eq.attach(player.audioSessionId)
        viz.attach(player.audioSessionId)

        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("open_now", true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        LockMedia.enabled = !Prefs.lockClassic.value
        sp = SessionPlayer(player)
        PlayLog.add("dịch vụ phát nhạc bắt đầu · thẻ " + (if (LockMedia.enabled) "mới" else "kiểu cũ"))
        session = MediaSession.Builder(this, if (LockMedia.enabled) sp else player).setSessionActivity(open).setCallback(Callback())
            .setMediaButtonPreferences(LockMedia.buttons("track", false, false)).build()
        main.post(cardTick)
        Core.service = this

        ContextCompat.registerReceiver(this, screenReceiver, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
        audioManager().registerAudioDeviceCallback(deviceCallback, main)
        deviceCallbackSince = System.currentTimeMillis()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        PlayLog.add("app bị vuốt tắt khỏi đa nhiệm")
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        PlayLog.add("dịch vụ phát nhạc kết thúc" + (if (::player.isInitialized && player.playWhenReady) " (đang phát!)" else ""))
        main.removeCallbacks(cardWatch)
        Core.saveQueue()
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) { }
        try { audioManager().unregisterAudioDeviceCallback(deviceCallback) } catch (_: Exception) { }
        setShake(false)
        sleep.cancel()
        recorder.stop()
        eq.release(); viz.release()
        session?.run { player.release(); release() }
        session = null
        Core.service = null
        main.removeCallbacks(cardTick)
        scope.cancel()
        super.onDestroy()
    }

    private fun audioManager() = getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun volumeStep(dir: Int) {
        audioManager().adjustStreamVolume(AudioManager.STREAM_MUSIC, if (dir > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    }

    fun refreshViz() { viz.attach(player.audioSessionId) }

    private fun updateWidgets() {
        val md = player.mediaMetadata
        val idx = player.currentMediaItemIndex
        val next = (1..3).mapNotNull { k -> if (idx + k < player.mediaItemCount) player.getMediaItemAt(idx + k).mediaMetadata.title?.toString() else null }
        Widgets.update(this, com.tomstechsolutions.jukebox.system.WState(md.title?.toString() ?: "", md.artist?.toString() ?: "", player.isPlaying, md.artworkData,
            player.currentPosition, if (player.duration > 0) player.duration else 0, next, player.currentMediaItem?.mediaId ?: "",
            player.shuffleModeEnabled, player.repeatMode, md.extras?.getString("kind") ?: ""))
    }

    private val widgetTick = object : Runnable {
        override fun run() { if (::player.isInitialized && player.isPlaying) { updateWidgets(); main.postDelayed(this, 20_000) } }
    }

    // ---------- media buttons: 1 press play/pause, 2 next, 3 previous ----------
    private var presses = 0
    private val pressRunnable = Runnable {
        when (presses) { 1 -> if (player.isPlaying) player.pause() else player.play(); 2 -> player.seekToNextMediaItem(); else -> player.seekToPreviousMediaItem() }
        presses = 0
    }

    private inner class Callback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val sc = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().apply { LockMedia.ALL.forEach { add(LockMedia.cmd(it)) } }.build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailableSessionCommands(sc).build()
        }

        override fun onCustomCommand(session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: androidx.media3.session.SessionCommand, args: android.os.Bundle):
            ListenableFuture<androidx.media3.session.SessionResult> {
            when (customCommand.customAction) {
                LockMedia.FAV -> { toggleFavNow(); refreshButtons() }
                LockMedia.REC -> { if (Core.recording.value) Core.stopRecording() else Core.startRecording() }
                LockMedia.PREV_ST -> neighbourStation(-1)?.let { Core.playStation(it) }
                LockMedia.NEXT_ST -> neighbourStation(1)?.let { Core.playStation(it) }
                LockMedia.BACK15 -> player.seekTo((player.currentPosition - 15_000).coerceAtLeast(0))
                LockMedia.FWD30 -> player.seekTo(player.currentPosition + 30_000)
                LockMedia.SPEED -> { val sp0 = listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 0.8f); val cur = player.playbackParameters.speed
                    player.setPlaybackSpeed(sp0[(sp0.indexOfFirst { kotlin.math.abs(it - cur) < 0.01f } + 1) % sp0.size]) }
                LockMedia.PLUS15 -> { sleep.addMinutes(15); refreshCard() }
                LockMedia.LYR -> { Prefs.lockLyrics.value = !Prefs.lockLyrics.value; refreshCard() }
            }
            return Futures.immediateFuture(androidx.media3.session.SessionResult(androidx.media3.session.SessionResult.RESULT_SUCCESS))
        }

        override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<MutableList<MediaItem>> {
            val fixed = mediaItems.map { m ->
                val u = m.requestMetadata.mediaUri ?: m.localConfiguration?.uri ?: Uri.parse(m.mediaId)
                val b = m.buildUpon().setUri(u)
                // a song inside one long FLAC (CUE): play only its part
                com.tomstechsolutions.jukebox.data.HiRes.cueParts(m.mediaId)?.let { (real, st, en) ->
                    b.setUri(Uri.parse(real)); val cc = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(st)
                    if (en > st) cc.setEndPositionMs(en); b.setClippingConfiguration(cc.build()) }
                if (com.tomstechsolutions.jukebox.data.HiRes.isDsd(m.mediaId)) b.setUri(Uri.parse("dsd:" + Uri.encode(m.mediaId)))
                if (u.toString().contains(".m3u8")) b.setMimeType("application/x-mpegURL")
                b.build()
            }.toMutableList()
            return Futures.immediateFuture(fixed)
        }

        @Deprecated("kept for older media3 behaviour")
        override fun onPlaybackResumption(mediaSession: MediaSession, controller: MediaSession.ControllerInfo): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val items = Core.savedItems()
            return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(items,
                Prefs.lastIndex.value.coerceIn(0, (items.size - 1).coerceAtLeast(0)), Prefs.lastPos.value))
        }

        override fun onMediaButtonEvent(session: MediaSession, controllerInfo: MediaSession.ControllerInfo, intent: Intent): Boolean {
            if (!Prefs.headsetTriple.value) return false
            @Suppress("DEPRECATION")
            val ev: KeyEvent = (if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            else intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)) ?: return false
            if (ev.keyCode != KeyEvent.KEYCODE_HEADSETHOOK && ev.keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) return false
            if (ev.action == KeyEvent.ACTION_DOWN && ev.repeatCount == 0) {
                presses++
                main.removeCallbacks(pressRunnable)
                main.postDelayed(pressRunnable, 450)
            }
            return true
        }
    }

    /**
     * Safety net (0.9.12): 9 s after music starts, our notification must be showing. If it is not, the new card is not
     * working on this phone: note it, switch to the classic card for the next start, and tell the user.
     */
    private val cardWatch = Runnable {
        try {
            if (!player.isPlaying || Build.VERSION.SDK_INT < 23) return@Runnable
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val ok = nm.activeNotifications.any { it.packageName == packageName && it.id == androidx.media3.session.DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID }
            if (!ok && androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()) {
                PlayLog.add("⚠ đang phát mà không thấy thẻ nhạc → chuyển về thẻ kiểu cũ")
                Prefs.lockClassic.value = true
                com.tomstechsolutions.jukebox.ui.Toasts.show(t("Music card problem — switched to the classic card. Reopen the app.", "Thẻ nhạc mới bị lỗi — đã chuyển về thẻ kiểu cũ. Mở lại app nhé."))
            } else if (ok) PlayLog.add("thẻ nhạc OK")
        } catch (e: Exception) { PlayLog.add("kiểm tra thẻ: " + e) }
    }

    // ---------- 0.9.11: the lock screen card ----------
    private fun kindNow() = player.mediaMetadata.extras?.getString("kind") ?: "track"
    private fun isFavNow(): Boolean = when (kindNow()) {
        "radio" -> Core.station.value?.name?.let { it in Prefs.radioFavs.value.split('\n') } ?: false
        else -> player.currentMediaItem?.mediaId?.let { it in Prefs.favSet() } ?: false
    }
    private fun toggleFavNow() {
        if (kindNow() == "radio") { val n = Core.station.value?.name ?: return; val l = Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }
            Prefs.radioFavs.value = (if (n in l) l - n else l + n).joinToString("\n") }
        else player.currentMediaItem?.mediaId?.let { Prefs.toggleFav(it) }
    }
    /** The station before / after the one playing, in the same group (wraps around). */
    private fun neighbourStation(dir: Int): com.tomstechsolutions.jukebox.data.Station? {
        val cur = Core.station.value ?: return null
        val list = com.tomstechsolutions.jukebox.data.Stations.all.filter { it.group == cur.group && !it.paused }
        if (list.size < 2) return null
        val i = list.indexOfFirst { it.name == cur.name }.coerceAtLeast(0)
        return list[((i + dir) % list.size + list.size) % list.size]
    }
    fun refreshButtons() { try { session?.setMediaButtonPreferences(LockMedia.buttons(kindNow(), Core.sleepMode.value == "MINUTES" || Core.sleepMode.value == "AT", isFavNow())) } catch (_: Exception) { } }
    fun refreshCard() { if (::sp.isInitialized) try { sp.refresh() } catch (_: Exception) { } }
    private var lastSleepMin = -1L; private var lastSleeping = false
    private val cardTick = object : Runnable {
        override fun run() {
            if (::player.isInitialized) {
                // lyric line
                val ly = LockMedia.lyrics
                if (ly.isNotEmpty() && player.isPlaying && kindNow() == "track") {
                    val pos = player.currentPosition; val line = ly.lastOrNull { it.timeMs <= pos }?.text?.trim()?.takeIf { it.isNotBlank() }
                    if (line != LockMedia.lyricLine) { LockMedia.lyricLine = line; refreshCard() }
                }
                // sleep timer: once a minute, and the +15 button while it runs
                val sleeping = Core.sleepMode.value == "MINUTES" || Core.sleepMode.value == "AT"
                val m = if (sleeping) (Core.sleepRemaining.longValue + 59_999) / 60_000 else -1L
                if (m != lastSleepMin) { lastSleepMin = m; refreshCard() }
                if (sleeping != lastSleeping) { lastSleeping = sleeping; refreshButtons() }
            }
            main.postDelayed(this, 1000)
        }
    }
    private fun loadLyrics() {
        LockMedia.lyrics = emptyList(); LockMedia.lyricLine = null
        if (kindNow() != "track" || !Prefs.lockLyrics.value) return
        val md = player.mediaMetadata; val ti = md.title?.toString() ?: return; val ar = md.artist?.toString() ?: ""
        val al = md.albumTitle?.toString() ?: ""; val dur = (player.duration.takeIf { it > 0 } ?: 0L) / 1000
        scope.launch { LockMedia.lyrics = try { com.tomstechsolutions.jukebox.data.Lyrics.get(this@PlaybackService, ti, ar, al, dur).filter { it.timeMs > 0 } } catch (_: Exception) { emptyList() } }
    }

    // ---------- shake to skip ----------
    private var shakeOn = false
    private var lastShake = 0L
    private val shakeListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / SensorManager.GRAVITY_EARTH
            val now = System.currentTimeMillis()
            if (g > 2.7f && now - lastShake > 1200) { lastShake = now; if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun setShake(on: Boolean) {
        if (on == shakeOn) return
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (on) sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(shakeListener, it, SensorManager.SENSOR_DELAY_UI) }
        else sm.unregisterListener(shakeListener)
        shakeOn = on
    }

    // ---------- ReplayGain (0.9.10): even loudness from the song's own tags ----------
    fun applyReplayGain(tracks: androidx.media3.common.Tracks? = try { player.currentTracks } catch (_: Exception) { null }) {
        val mode = Prefs.replayGain.value
        if (mode == "off" || Prefs.pureMode.value || tracks == null) { player.volume = 1f; Core.rgDb.value = null; return }
        val tags = HashMap<String, String>()
        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEach { g -> for (i in 0 until g.length) g.getTrackFormat(i).metadata?.let { md ->
            for (k in 0 until md.length()) { val e = md.get(k)
                try {
                    val cls = e.javaClass
                    when (cls.simpleName) {
                        "VorbisComment" -> { val key = cls.getField("key").get(e) as String; val v = cls.getField("value").get(e) as String; tags[key.uppercase()] = v }
                        "TextInformationFrame" -> { val d = (cls.getField("description").get(e) as? String).orEmpty()
                            val v = try { (cls.getField("values").get(e) as List<*>).firstOrNull()?.toString() } catch (_: Exception) { cls.getField("value").get(e) as? String }
                            if (d.isNotBlank() && v != null) tags[d.uppercase()] = v }
                        "InternalFrame" -> { val d = (cls.getField("description").get(e) as? String).orEmpty(); val v = cls.getField("text").get(e) as? String
                            if (d.isNotBlank() && v != null) tags[d.uppercase()] = v }
                    }
                } catch (_: Exception) { }
            } } }
        val db = com.tomstechsolutions.jukebox.data.HiRes.gainDb(if (mode == "album") tags["REPLAYGAIN_ALBUM_GAIN"] ?: tags["REPLAYGAIN_TRACK_GAIN"] else tags["REPLAYGAIN_TRACK_GAIN"] ?: tags["REPLAYGAIN_ALBUM_GAIN"])
        val peak = (if (mode == "album") tags["REPLAYGAIN_ALBUM_PEAK"] else tags["REPLAYGAIN_TRACK_PEAK"])?.trim()?.toFloatOrNull()
        if (db == null) { player.volume = 1f; Core.rgDb.value = null; return }
        var lin = Math.pow(10.0, (db + Prefs.replayPreamp.value) / 20.0).toFloat()
        if (peak != null && peak > 0f) lin = minOf(lin, 1f / peak)        // never clip
        player.volume = lin.coerceIn(0.05f, 1f)                            // the player can only turn down
        Core.rgDb.value = db
    }

    // ---------- auto-play when headphones / Bluetooth connect ----------
    private var deviceCallbackSince = 0L
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) { main.postDelayed({ EqRoutes.onDevicesChanged(this@PlaybackService, eq) }, 500) }
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            main.postDelayed({ EqRoutes.onDevicesChanged(this@PlaybackService, eq) }, 500)
            if (Prefs.usbDac.value && added.any { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET })
                main.postDelayed({ com.tomstechsolutions.jukebox.ui.Toasts.show(com.tomstechsolutions.jukebox.ui.UsbDac.apply(this@PlaybackService)) }, 800)
            if (System.currentTimeMillis() - deviceCallbackSince < 3000) return
            if (!Prefs.autoPlayHeadset.value || player.isPlaying || player.mediaItemCount == 0) return
            val types = mutableSetOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            if (Build.VERSION.SDK_INT >= 26) types += AudioDeviceInfo.TYPE_USB_HEADSET
            if (added.any { it.isSink && it.type in types }) { player.prepare(); player.play() }
        }
    }

    // ---------- Tom's Jukebox lock screen ----------
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (!Prefs.customLock.value || !player.isPlaying) return
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (!km.isKeyguardLocked) return
            if (Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(c)) return
            try { startActivity(Intent(c, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)) } catch (_: Exception) { }
        }
    }
}
