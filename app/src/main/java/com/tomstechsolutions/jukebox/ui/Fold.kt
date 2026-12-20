package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.basicMarquee
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Where the fold is right now (Galaxy Z Fold8 and other foldables). Bounds are in window pixels. */
data class FoldInfo(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0, val has: Boolean = false,
                    val vertical: Boolean = false, val halfOpen: Boolean = false)

object Fold {
    val info = mutableStateOf(FoldInfo())
    val forceCover = mutableStateOf(false)   // emulator test: pretend this is the cover screen
    val forceTabletop = mutableStateOf(false)

    fun start(act: ComponentActivity) {
        act.lifecycleScope.launch {
            act.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    WindowInfoTracker.getOrCreate(act).windowLayoutInfo(act).collect { li ->
                        val f = li.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                        if (f != null && !Prefs.foldable.value) Prefs.foldable.value = true
                        info.value = if (f == null) FoldInfo() else FoldInfo(f.bounds.left, f.bounds.top, f.bounds.right, f.bounds.bottom, true,
                            f.orientation == FoldingFeature.Orientation.VERTICAL, f.state == FoldingFeature.State.HALF_OPENED)
                    }
                } catch (_: Exception) { }
            }
        }
    }

    /** True on a foldable's small outside screen: the whole display (not just our window) is narrow and no fold is shown. */
    fun coverNow(ctx: Context): Boolean {
        if (forceCover.value) return true
        if (!Prefs.foldable.value || info.value.has) return false
        return try {
            val d = ctx.resources.displayMetrics.density
            val small = if (Build.VERSION.SDK_INT >= 30) {
                val b = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).maximumWindowMetrics.bounds
                minOf(b.width(), b.height()) / d
            } else ctx.resources.configuration.smallestScreenWidthDp.toFloat()
            small < 600f
        } catch (_: Exception) { false }
    }

    fun tabletop() = forceTabletop.value || (info.value.has && info.value.halfOpen && !info.value.vertical)
    fun book() = info.value.has && info.value.vertical
}

/** Recomposes when the screen changes (fold / unfold). */
@Composable
fun isCoverScreen(): Boolean {
    LocalConfiguration.current.screenWidthDp   // read so a fold/unfold recomposes
    val ctx = LocalContext.current
    return Fold.coverNow(ctx)
}

/** Unfolded: the left column ends at the fold, the right column starts after it. */
@Composable
fun foldSplit(totalWidth: Dp): Pair<Dp, Dp>? {
    val fi = Fold.info.value
    if (!Prefs.foldSplit.value || !fi.has || !fi.vertical) return null
    val d = LocalDensity.current
    val l = with(d) { fi.left.toDp() }; val gap = with(d) { (fi.right - fi.left).toDp() }
    if (l < 200.dp || l > totalWidth - 200.dp) return null
    return l to gap
}

/**
 * 0.9.12: unfolded and held upright (Z Fold8 inner screen in 3:4) the fold runs ACROSS the screen.
 * Returns (height of the top part, height of the fold gap) so Now Playing sits above the fold and the lists below.
 * Without fold info (emulator, other tablets) a tall wide window is split at 46 %.
 */
@Composable
fun foldSplitH(totalWidth: Dp, totalHeight: Dp): Pair<Dp, Dp>? {
    if (totalWidth < 600.dp || totalHeight < totalWidth * 1.08f || totalHeight < 700.dp) return null
    val fi = Fold.info.value
    val d = LocalDensity.current
    if (fi.has && !fi.vertical) {
        val top = with(d) { fi.top.toDp() }; val gap = with(d) { (fi.bottom - fi.top).toDp() }
        if (top > 260.dp && top < totalHeight - 300.dp) return top to gap
    }
    if (fi.has && fi.vertical) return null
    return totalHeight * 0.46f to 0.dp
}

/**
 * Flex Mode: the phone half-folded on a table. Top half = cover, title and the visualisation;
 * bottom half = time bar and big buttons, so nothing sits on the fold.
 */
@Composable
fun TabletopScreen(th: JTheme, hingeTopPx: Int, hingeBottomPx: Int) {
    val d = LocalDensity.current
    val topH = with(d) { hingeTopPx.toDp() }; val gap = with(d) { (hingeBottomPx - hingeTopPx).coerceAtLeast(0).toDp() }
    Column(Modifier.fillMaxSize().background(th.bg)) {
        Box(Modifier.fillMaxWidth().height(if (topH > 120.dp) topH else 300.dp).windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (Prefs.vizOn.value && !Anim.lowPower.value) Visualizer(Modifier.fillMaxSize())
            Row(Modifier.fillMaxSize().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.fillMaxHeight(0.86f).aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF1C2A33)), contentAlignment = Alignment.Center) {
                    val art = Core.art.value
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else JukeLogo(80.dp)
                }
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(Core.title.value.ifBlank { "Tom's Jukebox" }, color = th.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, modifier = Modifier.basicMarquee())
                    if (Core.artist.value.isNotBlank()) Text(Core.artist.value, color = th.muted, fontSize = 18.sp, maxLines = 1, modifier = Modifier.basicMarquee())
                }
            }
        }
        Spacer(Modifier.height(gap))
        Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            WaveSeekBar(height = 48.dp)
            BigButtons(th, 84.dp)
        }
    }
}

@Composable
fun BigButtons(th: JTheme, big: Dp) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        IconBtn(Gl.prev, th.text, big * 0.55f) { Core.prev() }
        Box(Modifier.size(big).clip(CircleShape).background(th.accent).clickable { Core.toggle() }, contentAlignment = Alignment.Center) {
            G(if (Core.playing.value) Gl.pause else Gl.play, th.onAccent, big * 0.5f)
        }
        IconBtn(Gl.next, th.text, big * 0.55f) { Core.next() }
    }
}

// ------------------------- Màn Hình Chờ Khi Sạc -------------------------

object Charging {
    val on = mutableStateOf(false)
    val dismissed = mutableStateOf(false)    // closed by Tom for this charge
    fun check(ctx: Context) {
        val i: Intent? = try { ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) } catch (_: Exception) { null }
        val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val now = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        if (!now) dismissed.value = false
        on.value = now
    }
    fun night(): Boolean { val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); return h >= 22 || h < 6 }
}

/** Big clock, cover, title and big buttons; dim red at night; sleep timer button. Used in the app and as the Android screen saver. */
@Composable
fun StandbyScreen(th: JTheme, onClose: (() -> Unit)?, onSleep: () -> Unit) {
    if (AodFaces.current() != "classic") { AodStandby(th, onClose, onSleep); return }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val now = remember(tick) { Date() }
    val night = Prefs.standbyNight.value && Charging.night()
    val ink = if (night) Color(0xFFB3261E) else Color.White
    val dim = if (night) 0.55f else 1f
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (!night) Core.art.value?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.18f) }
        val portrait = maxWidth < maxHeight
        val clockSp = (minOf(maxWidth.value * (if (portrait) 0.26f else 0.16f), 110f)).sp
        val parts: @Composable (Modifier, Modifier) -> Unit = { m1, m2 ->
            Column(m1) {
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = ink.copy(alpha = dim), fontSize = clockSp, maxLines = 1, softWrap = false, fontWeight = FontWeight.Light, fontFamily = AppFonts.title())
                Text(SimpleDateFormat(if (com.tomstechsolutions.jukebox.L.vi.value) "EEEE, d 'tháng' M" else "EEEE d MMMM", if (com.tomstechsolutions.jukebox.L.vi.value) Locale("vi") else Locale.ENGLISH).format(now)
                    .replaceFirstChar { it.uppercase() }, color = ink.copy(alpha = 0.7f * dim), fontSize = 20.sp)
                Spacer(Modifier.height(18.dp))
                Text(Core.title.value.ifBlank { "Tom's Jukebox" }, color = ink.copy(alpha = dim), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.basicMarquee())
                if (Core.artist.value.isNotBlank()) Text(Core.artist.value, color = ink.copy(alpha = 0.7f * dim), fontSize = 16.sp, maxLines = 1)
            }
            Column(m2, horizontalAlignment = Alignment.CenterHorizontally) {
                if (!night) Box(Modifier.size(150.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF1C2A33)), contentAlignment = Alignment.Center) {
                    val art = Core.art.value
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else JukeLogo(70.dp)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBtn(Gl.prev, ink.copy(alpha = dim), 40.dp) { Core.prev() }
                    Box(Modifier.size(76.dp).clip(CircleShape).background(ink.copy(alpha = 0.25f * dim)).clickable { Core.toggle() }, contentAlignment = Alignment.Center) {
                        G(if (Core.playing.value) Gl.pause else Gl.play, ink.copy(alpha = dim), 40.dp) }
                    IconBtn(Gl.next, ink.copy(alpha = dim), 40.dp) { Core.next() }
                }
                Spacer(Modifier.height(10.dp))
                BtnRow {
                    IconBtn(Gl.timer, if (Core.sleepMode.value != "NONE") ORANGE else ink.copy(alpha = 0.8f * dim), 30.dp) { onSleep() }
                    if (onClose != null) IconBtn(Gl.close, ink.copy(alpha = 0.8f * dim), 30.dp) { onClose() }
                }
            }
        }
        if (portrait) Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.SpaceEvenly) { parts(Modifier.fillMaxWidth(), Modifier.fillMaxWidth()) }
        else Row(Modifier.fillMaxSize().padding(24.dp), verticalAlignment = Alignment.CenterVertically) { parts(Modifier.weight(1.1f), Modifier.weight(1f)) }
    }
}

