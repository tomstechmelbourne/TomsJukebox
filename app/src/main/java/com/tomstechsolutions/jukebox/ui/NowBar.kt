package com.tomstechsolutions.jukebox.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/** One line for the bar: the title, plus the artist only when it is not already in the title (0.9.13: no repeated names). */
fun barLine(): String {
    val title = Core.title.value.ifBlank { "Tom's Jukebox" }
    val artist = Core.artist.value.trim()
    val radio = Core.kind.value == "radio"
    val song = if (radio) Core.radioSong.value.trim() else ""
    return when {
        radio && song.isNotBlank() -> "$song  •  $title"
        artist.isBlank() || title.contains(artist, ignoreCase = true) || artist.contains(title, ignoreCase = true) -> title
        else -> "$title  •  $artist"
    }
}

/** The second line of a player: the artist, unless it only repeats the title (0.9.13). */
fun subLine(): String {
    val title = Core.title.value.trim(); val artist = Core.artist.value.trim(); val album = Core.album.value.trim()
    val parts = listOf(artist, album).filter { it.isNotBlank() && !title.equals(it, true) && !(it.length > 6 && title.contains(it, true) && it != artist) }
        .filter { !(it == album && album.equals(title, true)) }
    return parts.distinct().joinToString(" · ")
}

/** Swipe on the bar = next / previous look; shows its name for a second. */
object LookSwipe {
    val shown = mutableStateOf("")
    private var at = 0L
    fun step(dir: Int) {
        val all = Looks.list.filter { it.id !in Looks.REMOVED }
        if (all.isEmpty()) return
        val i = all.indexOfFirst { it.id == Prefs.look.value }.let { if (it < 0) 0 else it }
        val next = all[((i + dir) % all.size + all.size) % all.size]
        Looks.apply(next.id)
        shown.value = t(next.en, next.vi); at = System.currentTimeMillis()
    }
    fun visible() = shown.value.isNotBlank() && System.currentTimeMillis() - at < 1200
}

/** Thin moving waves along the bottom edge of the Now Bar. */
@Composable
private fun EdgeWave(modifier: Modifier) {
    val clock by rememberClock()
    val cols = WaveColours.of(Prefs.waveCols.value)
    Canvas(modifier) {
        val lv = levelsAt(clock); val live = Core.playing.value
        cols.take(3).forEachIndexed { li, c ->
            val p = Path().apply { moveTo(0f, size.height) }
            for (k in 0..40) { val fx = k / 40f
                var a = 0f; for (b in 0 until 3) { val centre = ((b * 0.33f + li * 0.15f + if (live) clock * (0.05f + li * 0.01f) else 0f) % 1f); a += lv[(b * 5 + li * 3) % lv.size] * exp(-((fx - centre) / 0.14f).let { it * it }) }
                p.lineTo(size.width * fx, size.height - size.height * (a * 0.8f).coerceAtMost(1f) * (if (live) 1f else 0.3f)) }
            p.lineTo(size.width, size.height); p.close()
            drawPath(p, c.copy(alpha = 0.6f))
        }
    }
}

/**
 * Small Now Bar (Samsung Music style): round cover, one scrolling line, ⏮ ⏸ ⏭, waves on the bottom edge.
 * Tap = [onOpen]; long swipe left / right = change the look (lock screen and in the app, Tom chose swipe on 6/12).
 */
@Composable
fun NowBar(modifier: Modifier = Modifier, swipeLooks: Boolean = true, onLong: () -> Unit = {}, onOpen: () -> Unit) {
    val hp = LocalHapticFeedback.current
    var dx by remember { mutableFloatStateOf(0f) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(LookSwipe.shown.value, tick) { if (LookSwipe.shown.value.isNotBlank()) { delay(1250); tick++ } }
    Box(modifier.widthIn(max = 520.dp).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(62.dp).offset { IntOffset((dx * 0.35f).roundToInt(), 0) }.clip(RoundedCornerShape(31.dp))
            .background(Color(0xE61E1822))
            .pointerInput(swipeLooks) {
                if (swipeLooks) detectHorizontalDragGestures(onDragEnd = {
                    if (abs(dx) > 60.dp.toPx()) { hp.performHapticFeedback(HapticFeedbackType.LongPress); LookSwipe.step(if (dx < 0) 1 else -1) }
                    dx = 0f }, onDragCancel = { dx = 0f }) { ch, d -> ch.consume(); dx += d }
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { onOpen() }, onLongPress = { onLong() }) }) {
            EdgeWave(Modifier.fillMaxWidth().height(10.dp).align(Alignment.BottomCenter))
            Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).clip(CircleShape).background(Brush.linearGradient(Core.palette.value.map { Color(it) })), contentAlignment = Alignment.Center) {
                    Core.art.value?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: JukeMark(26.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(barLine(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee())
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        CtlBtn(ButtonArt.PREV, 22.dp, Color.White, -1) { Core.prev() }
                        CtlBtn(if (Core.playing.value) ButtonArt.PAUSE else ButtonArt.PLAY, 26.dp, Color.White) { Core.toggle() }
                        CtlBtn(ButtonArt.NEXT, 22.dp, Color.White, 1) { if (Core.kind.value == "radio") Core.nextStation() else Core.next() }
                    }
                }
            }
        }
        if (LookSwipe.visible()) Text(t("Look: ", "Giao diện: ") + LookSwipe.shown.value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-40).dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB8000000)).padding(horizontal = 14.dp, vertical = 6.dp))
    }
}

/** Lock screen: the small bar. */
@Composable
fun LockNowBar(modifier: Modifier = Modifier, onOpen: () -> Unit) = NowBar(modifier, swipeLooks = true, onOpen = onOpen)

/**
 * Lock screen: the big card after tapping the bar (demo tab G): blurred cover background, small clock top-left,
 * big square cover with title + artist on its lower edge, "This phone" + speaker, waves on the time bar, ⇄ ⏮ ⏸ ⏭ + own button.
 */
@Composable
fun LockBigCard(now: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { onClose() }) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(Core.palette.value[0]).copy(alpha = 0.55f), Color(0xFF15110F), Color(0xFF0A0909)))))
        Core.art.value?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(60.dp) else Modifier), contentScale = ContentScale.Crop, alpha = 0.3f) }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column {
                    Text(SimpleDateFormat("HH", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                    Text(SimpleDateFormat("mm", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                    Text(SimpleDateFormat("EEEE", if (t("en", "vi") == "vi") Locale("vi") else Locale.ENGLISH).format(Date(now)), color = Color(0xFFDDDDDD), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text("⌄", color = Color(0xCCFFFFFF), fontSize = 26.sp, modifier = Modifier.clip(CircleShape).clickable { onClose() }.padding(horizontal = 10.dp))
                Spacer(Modifier.weight(1f)); Spacer(Modifier.width(40.dp))
            }
            Spacer(Modifier.weight(0.5f))
            Box(Modifier.fillMaxWidth(0.82f).widthIn(max = 420.dp).aspectRatio(1f).clip(RoundedCornerShape(26.dp)).clickable(interactionSource = null, indication = null) { }
                .background(Brush.linearGradient(Core.palette.value.map { Color(it) }))) {
                Core.art.value?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: JukeLogo(110.dp, Modifier.align(Alignment.Center))
                Box(Modifier.fillMaxWidth().height(96.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)))))
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Core.title.value.ifBlank { "Tom's Jukebox" }, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.basicMarquee())
                    val sub = if (Core.kind.value == "radio") Core.radioSong.value.ifBlank { subLine() } else subLine()
                    if (sub.isNotBlank()) Text(sub, color = Color(0xFFE6E6E6), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // "Lời" button: the line being sung, updated by the player service
                    val clock by rememberClock()
                    val ly = if (Prefs.lockLyrics.value && Core.kind.value == "track" && clock >= 0f) com.tomstechsolutions.jukebox.playback.LockMedia.lyricLine else null
                    if (!ly.isNullOrBlank()) Text("♪ $ly", color = Color(0xFFFFE0A0), fontSize = 13.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Column(Modifier.widthIn(max = 460.dp).clickable(interactionSource = null, indication = null) { }) {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(outputName(ctx), color = Color(0xFFE0E0E0), fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1)
                    IconBtn(Gl.cast, Color.White, 22.dp) { openOutputSwitcher(ctx) }
                }
                LockBigControls()
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

/** Time bar + ⇄ ⏮ ⏸ ⏭ + Lời (song) / ● Thâu (radio) / 30» (podcast). */
@Composable
private fun LockBigControls() {
    val kind = Core.kind.value
    WaveSeekBar(height = 44.dp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(fmtTime(Core.position.longValue), color = Color(0xFFBDBDBD), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(if (kind == "radio") t("LIVE", "TRỰC TIẾP") else fmtTime(Core.duration.longValue), color = Color(0xFFBDBDBD), fontSize = 13.sp)
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconBtn(Gl.shuffle, if (Core.shuffle.value) ORANGE else Color.White, 24.dp, active = Core.shuffle.value) { Core.toggleShuffle() }
        for ((k, act) in listOf<Pair<Int, () -> Unit>>(ButtonArt.PREV to { Core.prev() }, (if (Core.playing.value) ButtonArt.PAUSE else ButtonArt.PLAY) to { Core.toggle() },
            ButtonArt.NEXT to { if (kind == "radio") Core.nextStation() else Core.next() }))
            Box(Modifier.size(58.dp).clip(CircleShape).background(Color(0x26FFFFFF)).clickable { act() }, contentAlignment = Alignment.Center) { CtlBtn(k, 26.dp, Color.White) { act() } }
        when (kind) {
            "radio" -> CtlBtn(if (Core.recording.value) ButtonArt.REC_STOP else ButtonArt.REC, 26.dp, Color(0xFFFF4D4D)) { if (Core.recording.value) Core.stopRecording() else Core.startRecording() }
            "podcast" -> Text("30»", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(CircleShape).clickable { Core.seekTo(Core.position.longValue + 30_000) }.padding(10.dp))
            else -> IconBtn(Gl.lyrics, if (Prefs.lockLyrics.value) ORANGE else Color.White, 24.dp, active = Prefs.lockLyrics.value) { Prefs.lockLyrics.value = !Prefs.lockLyrics.value }
        }
    }
}
