package com.tomstechsolutions.jukebox.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlin.math.PI
import kotlin.math.sin

/**
 * 0.9.17 (Tom's Car #500 for Jukebox): the player bar made like Samsung's music card.
 * Blurred cover (or station logo) behind frosted glass; waves, time bar and knob take the cover's colour;
 * buttons per kind – music 🔀 ⏮ ⏯ ⏭ lyrics · podcast ⟲15 ⏮ ⏯ ⏭ 15⟳ · radio ⟲30 ⏮ ⏯ ⏭ live.
 * Heart, repeat, record, sleep timer and speaker live behind ⋯ so nothing of the old bars is lost.
 */
object SamsungColours {
    /** Samsung uses the cover's own colour; no cover → slate grey-blue. */
    fun accent(): Color {
        if (Core.art.value == null) return Color(0xFF8FA6C4)
        val cols = Core.palette.value.map { Color(it) }
        val c = cols.maxByOrNull { sat(it) * (0.4f + it.lum()) } ?: return Color(0xFF8FA6C4)
        return when { c.lum() < 0.35f -> Motifs.lighten(c, 0.45f); c.lum() > 0.85f -> Motifs.lighten(c, -0.15f); else -> c }
    }
    private fun sat(c: Color): Float { val mx = maxOf(c.red, c.green, c.blue); val mn = minOf(c.red, c.green, c.blue); return if (mx <= 0f) 0f else (mx - mn) / mx }
}

/** Round glass button, One UI style: light frosted circle, thin white icon, brightens and shrinks a little when pressed. */
@Composable
fun GlassBtn(icon: ImageVector, size: Dp = 44.dp, iconSize: Dp = 24.dp, tint: Color = Color.White, filled: Boolean = false, label: String = "",
             desc: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val hp = haptic()
    Box(Modifier.size(size).scale(if (pressed) 0.92f else 1f).clip(CircleShape)
        .background(when { filled -> Color.White.copy(alpha = if (pressed) 1f else 0.94f); pressed -> Color.White.copy(alpha = 0.32f); else -> Color.White.copy(alpha = 0.12f) })
        .clickable(src, null) { hp(); onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, desc, Modifier.size(iconSize).then(if (label.isNotEmpty() && icon == Icons.Rounded.Replay && desc.startsWith("+")) Modifier.graphicsLayer(scaleX = -1f) else Modifier),
            tint = if (filled) Color(0xFF141414) else tint)
        if (label.isNotEmpty()) Text(label, color = if (filled) Color(0xFF141414) else tint, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/** Waves on the time bar in the cover's colour (Samsung). Radio has no length: the waves run over the whole bar, no knob. */
@Composable
fun SamsungProgress(accent: Color, modifier: Modifier = Modifier, height: Dp = 26.dp) {
    val clock by rememberClock()
    val radio = Core.kind.value == "radio"
    val dur = Core.duration.longValue
    var drag by remember { mutableStateOf<Float?>(null) }
    val frac = if (radio) 1f else drag ?: if (dur > 0) (Core.position.longValue.toFloat() / dur).coerceIn(0f, 1f) else 0f
    Canvas(modifier.fillMaxWidth().height(height)
        .pointerInput(dur, radio) { if (!radio) detectTapGestures { o -> if (dur > 0) Core.seekTo((o.x / size.width * dur).toLong()) } }
        .pointerInput(dur, radio) {
            if (!radio) detectHorizontalDragGestures(onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { drag?.let { if (dur > 0) Core.seekTo((it * dur).toLong()) }; drag = null }, onDragCancel = { drag = null }
            ) { ch, dx -> ch.consume(); drag = ((drag ?: frac) + dx / size.width).coerceIn(0f, 1f) }
        }) {
        val kr = 6.dp.toPx(); val left = kr; val w = size.width - 2 * kr
        val th = 3.dp.toPx(); val y = size.height - kr - 1.dp.toPx(); val x = left + w * frac
        val live = Core.playing.value && !Anim.lowPower.value
        val lv = levelsAt(clock)
        // waves over the played part
        if (x - left > 6f) {
            val top = (y - th - 2f).coerceAtLeast(4f)
            for (li in 0..1) {
                val p = Path(); val steps = 60
                for (k in 0..steps) {
                    val fx = k / steps.toFloat(); val px = left + (x - left) * fx
                    val lvl = lv[(k * 3 + li * 5) % lv.size]
                    val a = (0.25f + 0.75f * lvl) * (0.5f + 0.5f * sin(fx * 14f + clock * (3f + li) + li * 1.7f)) * sin(fx * PI.toFloat()).coerceAtLeast(0f)
                    val py = y - th / 2 - top * a * (if (live) 1f else 0.25f) * (if (li == 0) 1f else 0.6f)
                    if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                drawPath(p, accent.copy(alpha = if (li == 0) 0.9f else 0.45f), style = Stroke(if (li == 0) 2.2f.dp.toPx() / 1f * 0.9f else 1.4f.dp.toPx()))
            }
        }
        drawRoundRect(Color.White.copy(alpha = 0.28f), Offset(left, y - th / 2), Size(w, th), CornerRadius(th / 2))
        drawRoundRect(accent, Offset(left, y - th / 2), Size((x - left).coerceAtLeast(0f), th), CornerRadius(th / 2))
        if (!radio) { drawCircle(Color.Black.copy(alpha = 0.25f), kr + 1.5f, Offset(x, y + 1f)); drawCircle(Color.White, if (drag != null) kr * 1.25f else kr, Offset(x, y)) }
    }
}

/** The bar shown under the lists. Tap the words = open Now Playing; long-press = sleep timer. */
@Composable
fun SamsungBar(modifier: Modifier = Modifier, onLong: () -> Unit = {}, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val kind = Core.kind.value.ifBlank { "track" }
    val accent = SamsungColours.accent()
    val art = Core.art.value
    var menu by remember { mutableStateOf(false) }
    Box(modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))) {
        // frosted glass: the cover blurred behind, darkened so white words stay clear
        Box(Modifier.matchParentSize().background(if (art == null) Brush.verticalGradient(listOf(Color(0xFF3B4556), Color(0xFF262C36)))
            else Brush.verticalGradient(listOf(Color(0xFF202226), Color(0xFF141518)))))
        if (art != null) {
            val m = if (Build.VERSION.SDK_INT >= 31) Modifier.matchParentSize().blur(40.dp) else Modifier.matchParentSize()
            Image(art.asImageBitmap(), null, m, contentScale = ContentScale.Crop, alpha = if (Build.VERSION.SDK_INT >= 31) 0.85f else 0.35f)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.42f)))
        } else Icon(Icons.Rounded.MusicNote, null, Modifier.align(Alignment.Center).size(64.dp), tint = Color.White.copy(alpha = 0.08f))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent))))
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(Core.palette.value.map { Color(it) })), contentAlignment = Alignment.Center) {
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else JukeMark(22.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).pointerInput(Unit) { detectTapGestures(onTap = { onOpen() }, onLongPress = { onLong() }) }) {
                    val main = if (kind == "radio" && Core.radioSong.value.isNotBlank()) Core.radioSong.value else Core.title.value.ifBlank { "Tom's Jukebox" }
                    val sub = if (kind == "radio") Core.title.value.takeIf { Core.radioSong.value.isNotBlank() } ?: t("Radio", "Radio") else subLine().ifBlank { if (kind == "podcast") "Podcast" else t("Music", "Nhạc") }
                    Text(main, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee())
                    Text(sub, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    GlassBtn(Icons.Rounded.MoreHoriz, 38.dp, 22.dp, desc = t("More", "Thêm")) { menu = true }
                    BarMenu(menu, kind, ctx) { menu = false }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp, end = 6.dp), verticalAlignment = Alignment.Bottom) {
                Text(if (kind == "radio") "" else fmtTime(Core.position.longValue), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, softWrap = false,
                    modifier = Modifier.width(38.dp).padding(bottom = 2.dp))
                SamsungProgress(accent, Modifier.weight(1f), 24.dp)
                Text(if (kind == "radio") "" else fmtTime(Core.duration.longValue), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, softWrap = false,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(38.dp).padding(bottom = 2.dp))
            }
            SamsungButtons(kind, accent, Modifier.padding(top = 4.dp, end = 6.dp))
        }
    }
}

/** ⏮ ⏯ ⏭ in the middle; left and right buttons depend on what is playing. */
@Composable
fun SamsungButtons(kind: String, accent: Color, modifier: Modifier = Modifier, big: Boolean = false) {
    val s = if (big) 56.dp else 44.dp; val sp = if (big) 64.dp else 50.dp
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        when (kind) {
            "radio" -> GlassBtn(Icons.Rounded.Replay30, s, desc = t("Back 30 s", "Lùi 30 giây")) { if (Core.canGoBack()) Core.radioBack(true) }
            "podcast" -> GlassBtn(Icons.Rounded.Replay, s, 26.dp, label = "15", desc = t("Back 15 s", "Lùi 15 giây")) { Core.seekBy(-15_000) }
            else -> GlassBtn(Icons.Rounded.Shuffle, s, tint = if (Core.shuffle.value) accent else Color.White, desc = t("Shuffle", "Trộn Bài")) { Core.toggleShuffle() }
        }
        GlassBtn(Icons.Rounded.SkipPrevious, s, 28.dp, desc = t("Previous", "Bài Trước")) { if (kind == "radio") Core.prevStation() else Core.prev() }
        GlassBtn(if (Core.playing.value) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, sp, 32.dp, filled = true, desc = t("Play / Pause", "Phát / Dừng")) { Core.toggle() }
        GlassBtn(Icons.Rounded.SkipNext, s, 28.dp, desc = t("Next", "Bài Sau")) { if (kind == "radio") Core.nextStation() else Core.next() }
        when (kind) {
            "radio" -> LivePill(accent)
            "podcast" -> GlassBtn(Icons.Rounded.Replay, s, 26.dp, label = "15", desc = "+15 s") { Core.seekBy(15_000) }
            else -> GlassBtn(Icons.Rounded.Lyrics, s, tint = if (Prefs.lockLyrics.value) accent else Color.White, desc = t("Lyrics", "Lời Bài Hát")) { LyricsOpen.request() }
        }
    }
}

/** Radio: red dot + LIVE when live; after ⟲30 it shows how far behind and goes back to live when tapped. */
@Composable
private fun LivePill(accent: Color) {
    @Suppress("UNUSED_VARIABLE") val tick = Core.position.longValue
    val behind = if (Core.canGoBack()) Core.behindSec() else 0
    val live = behind < 4
    Row(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (live) Color.White.copy(alpha = 0.12f) else accent.copy(alpha = 0.9f))
        .then(if (!live) Modifier.clickable { Core.radioBack(false) } else Modifier).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (live) { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF4D4D))); Spacer(Modifier.width(6.dp)) }
        Text(if (live) t("LIVE", "TRỰC TIẾP") else "−" + fmtTime(behind * 1000L), color = if (live) Color.White else Color(0xFF141414), fontSize = 12.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/** ⋯ : everything the old bars had that is not on the bar itself. */
@Composable
private fun BarMenu(open: Boolean, kind: String, ctx: android.content.Context, onClose: () -> Unit) {
    DropdownMenu(open, onClose) {
        val fav = when (kind) {
            "radio" -> Core.station.value?.name?.let { it in Prefs.radioFavs.value.split('\n') } ?: false
            else -> Core.uri.value in Prefs.favSet()
        }
        DropdownMenuItem({ Text(if (fav) t("Remove From Favourites", "Bỏ Yêu Thích") else t("Add To Favourites", "Thêm Vào Yêu Thích")) },
            leadingIcon = { Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) }, onClick = {
                onClose()
                if (kind == "radio") { val n = Core.station.value?.name ?: return@DropdownMenuItem; val l = Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }
                    Prefs.radioFavs.value = (if (n in l) l - n else l + n).joinToString("\n")
                    Snack.show(if (n in l) t("Removed from favourites", "Đã bỏ khỏi Yêu Thích") else t("Added to favourites", "Đã thêm vào Yêu Thích")) {
                        Prefs.radioFavs.value = l.joinToString("\n") } }
                else if (Core.uri.value.isNotBlank()) { val u = Core.uri.value; val now = Prefs.toggleFav(u)
                    Snack.show(if (now) t("Added to favourites", "Đã thêm vào Yêu Thích") else t("Removed from favourites", "Đã bỏ khỏi Yêu Thích")) { Prefs.toggleFav(u) } }
            })
        if (kind == "track") DropdownMenuItem({ Text(t("Repeat", "Lặp Lại") + ": " + when (Core.repeat.value) { 1 -> t("One", "Một Bài"); 2 -> t("All", "Tất Cả"); else -> t("Off", "Tắt") }) },
            leadingIcon = { Icon(if (Core.repeat.value == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, null) }, onClick = { Core.cycleRepeat() })
        if (kind == "radio" || kind == "podcast") DropdownMenuItem({ Text(if (Core.recording.value) t("Stop Recording", "Dừng Thâu") else t("Record", "Thâu")) },
            leadingIcon = { Icon(if (Core.recording.value) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord, null, tint = Color(0xFFFF4D4D)) },
            onClick = { onClose(); if (Core.recording.value) Core.stopRecording() else Core.startRecording() })
        DropdownMenuItem({ Text(t("Sleep Timer…", "Hẹn Giờ Tắt…")) }, leadingIcon = { Icon(Icons.Rounded.Timer, null) }, onClick = { onClose(); SleepOpen.request() })
        DropdownMenuItem({ Text(t("Choose Speaker…", "Chọn Loa…") + "  (" + outputName(ctx) + ")") }, leadingIcon = { Icon(Icons.Rounded.Speaker, null) },
            onClick = { onClose(); openOutputSwitcher(ctx) })
    }
}

/** Small signals so the bar can open things that live on MainActivity. */
object LyricsOpen { val ask = mutableStateOf(0); fun request() { ask.value++ } }
object SleepOpen { val ask = mutableStateOf(0); fun request() { ask.value++ } }
