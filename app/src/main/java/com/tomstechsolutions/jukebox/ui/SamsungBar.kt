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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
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

/** 0.9.18 Màu Thanh Nhạc (like Tom's Car #566): Theo ảnh bìa or a fixed One UI colour. top / bottom of the glass, and whether words turn dark. */
object BarTint {
    data class T(val key: String, val en: String, val vi: String, val top: Color, val bot: Color, val light: Boolean = false)
    val list = listOf(
        T("cover", "From The Album Cover", "Theo ảnh bìa", Color(0xFF2A2E36), Color(0xFF16181C)),
        T("blue", "Blue", "Xanh dương", Color(0xFF4A82E6), Color(0xFF1E46A0)),
        T("teal", "Teal", "Xanh ngọc", Color(0xFF28AAA5), Color(0xFF0C6060)),
        T("purple", "Purple", "Tím", Color(0xFF8264DC), Color(0xFF3E288C)),
        T("pink", "Pink", "Hồng", Color(0xFFE15FA0), Color(0xFF82245A)),
        T("orange", "Orange", "Cam", Color(0xFFEB8C3C), Color(0xFF964614)),
        T("green", "Green", "Xanh lá", Color(0xFF3CB46E), Color(0xFF14643C)),
        T("light", "Light", "Sáng", Color(0xFFFFFFFF), Color(0xFFDCE4EE), light = true),
        T("char", "Charcoal", "Than đen", Color(0xFF3A3E46), Color(0xFF16181E)),
    )
    fun now(): T = list.firstOrNull { it.key == Prefs.barTint.value } ?: list[0]
    fun name(k: String) = list.firstOrNull { it.key == k }?.let { t(it.en, it.vi) } ?: k
    /** words / icons on the bar */
    fun ink(): Color = if (now().light) Color(0xFF14202C) else Color.White
}

/** 0.9.18 Kiểu Sóng Nhạc (like Tom's Car #535): Samsung's straight thick bar with soft see-through hills over the played part. */
object WaveKinds {
    val list = listOf("soft" to ("Soft Layered Waves" to "Sóng mềm nhiều lớp"), "strong" to ("Strong Beat Waves" to "Sóng nhịp mạnh"), "light" to ("Light Single Wave" to "Sóng nhẹ một lớp"))
    fun name(k: String) = list.firstOrNull { it.first == k }?.second?.let { t(it.first, it.second) } ?: k
}

/** Waves on the time bar in the bar's colour (Samsung). Radio has no length: the waves run over the whole bar, no knob. */
@Composable
fun SamsungProgress(accent: Color, modifier: Modifier = Modifier, height: Dp = 26.dp, kind: String = Prefs.waveKind.value, preview: Boolean = false) {
    val clock by rememberClock()
    val radio = !preview && Core.kind.value == "radio"
    val dur = if (preview) 1L else Core.duration.longValue
    var drag by remember { mutableStateOf<Float?>(null) }
    val frac = if (preview) 0.62f else if (radio) 1f else drag ?: if (dur > 0) (Core.position.longValue.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val dark = BarTint.now().light
    Canvas(modifier.fillMaxWidth().height(height)
        .pointerInput(dur, radio, preview) { if (!radio && !preview) detectTapGestures { o -> if (dur > 0) Core.seekTo((o.x / size.width * dur).toLong()) } }
        .pointerInput(dur, radio, preview) {
            if (!radio && !preview) detectHorizontalDragGestures(onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { drag?.let { if (dur > 0) Core.seekTo((it * dur).toLong()) }; drag = null }, onDragCancel = { drag = null }
            ) { ch, dx -> ch.consume(); drag = ((drag ?: frac) + dx / size.width).coerceIn(0f, 1f) }
        }) {
        val kr = 6.dp.toPx(); val left = kr; val w = size.width - 2 * kr
        val th = 4.dp.toPx(); val y = size.height - kr - 1.dp.toPx(); val x = left + w * frac
        val live = preview || (Core.playing.value && !Anim.lowPower.value)
        val lv = levelsAt(clock)
        val room = (y - th / 2 - 1.dp.toPx()).coerceAtLeast(2f)
        // soft hills over the played part: see-through layers, clear at the top and stronger near the bar
        if (x - left > 6f) {
            val layers = when (kind) { "light" -> 1; "strong" -> 2; else -> 3 }
            val amp = when (kind) { "strong" -> 1f; "light" -> 0.55f; else -> 0.8f }
            for (li in 0 until layers) {
                val p = Path(); val steps = 48; val base = y - th / 2
                p.moveTo(left, base)
                for (k in 0..steps) {
                    val fx = k / steps.toFloat(); val px = left + (x - left) * fx
                    val lvl = lv[(k * 2 + li * 7) % lv.size]
                    val beat = if (kind == "strong") 0.35f + 0.65f * lvl else 0.55f + 0.45f * lvl
                    val hill = (0.5f + 0.5f * sin(fx * (6f + li * 2f) + clock * (1.6f + li * 0.7f) + li * 2.1f))
                    val edge = (fx * 6f).coerceAtMost(1f) * ((1f - fx) * 10f + 0.4f).coerceAtMost(1f)
                    val a = hill * beat * edge * amp * (if (live) 1f else 0.3f) * (1f - li * 0.22f)
                    p.lineTo(px, base - room * a)
                }
                p.lineTo(x, base); p.close()
                drawPath(p, Brush.verticalGradient(listOf(accent.copy(alpha = 0f), accent.copy(alpha = 0.42f - li * 0.08f)), startY = base - room, endY = base))
            }
        }
        drawRoundRect((if (dark) Color(0xFF14202C) else Color.White).copy(alpha = 0.22f), Offset(left, y - th / 2), Size(w, th), CornerRadius(th / 2))
        drawRoundRect(accent, Offset(left, y - th / 2), Size((x - left).coerceAtLeast(0f), th), CornerRadius(th / 2))
        if (!radio) {
            val r = if (drag != null) kr * 1.25f else kr
            drawCircle(accent.copy(alpha = 0.35f), r * 1.9f, Offset(x, y))
            drawCircle(Color.Black.copy(alpha = 0.22f), r + 1.5f, Offset(x, y + 1.2f))
            drawCircle(Color.White, r, Offset(x, y)); drawCircle(accent, r * 0.45f, Offset(x, y))
        }
    }
}

/** 0.9.18 raised block button (Tom's Car #564): light top face, light rim, dark lower edge, soft shadow; sinks in when pressed. */
@Composable
fun BlockBtn(icon: ImageVector, size: Dp, iconSize: Dp, desc: String, tint: Color? = null, big: Boolean = false, label: String = "", mirror: Boolean = false, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val hp = haptic()
    val tn = BarTint.now(); val lightBar = tn.light
    val face = when {
        big && lightBar -> listOf(Color(0xFF4C9BFF), Color(0xFF1F64D8))
        big -> listOf(Color.White, Color(0xFFEEF1F5), Color(0xFFC9D0DA))
        lightBar -> listOf(Color.White, Color(0xFFE9EEF4), Color(0xFFCDD6E1))
        tn.key != "cover" -> listOf(Motifs.lighten(tn.top, 0.18f), tn.bot)
        else -> listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.10f))
    }
    val ink = tint ?: when { big && lightBar -> Color.White; big -> Color(0xFF16202C); lightBar -> Color(0xFF14202C); else -> Color.White }
    Box(Modifier.size(size + 4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).graphicsLayer { translationY = if (pressed) 2.dp.toPx() else 0f }
            .shadow(if (pressed) 1.dp else 4.dp, CircleShape, clip = false)
            .clip(CircleShape).background(Brush.verticalGradient(face))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (big) 0.9f else 0.55f), Color.Black.copy(alpha = 0.22f))), CircleShape)
            .clickable(src, null) { hp(); onClick() }, contentAlignment = Alignment.Center) {
            if (pressed) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.12f)))
            Icon(icon, desc, Modifier.size(iconSize).graphicsLayer(scaleX = if (mirror) -1f else 1f), tint = ink)
            if (label.isNotEmpty()) Text(label, color = ink, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/** The bar shown under the lists. Tap the words = open Now Playing; long-press = sleep timer; swipe left / right = next / previous (Tom's Car #572). */
@Composable
fun SamsungBar(modifier: Modifier = Modifier, onLong: () -> Unit = {}, preview: Boolean = false, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val kind = if (preview) "track" else Core.kind.value.ifBlank { "track" }
    val tn = BarTint.now(); val ink = BarTint.ink()
    val accent = if (tn.key == "cover") SamsungColours.accent() else if (tn.light) Color(0xFF1F64D8) else Motifs.lighten(tn.top, 0.35f)
    val art = if (preview) null else Core.art.value
    var menu by remember { mutableStateOf(false) }
    var swiped by remember { mutableStateOf("") }
    val hp = haptic()
    androidx.compose.runtime.LaunchedEffect(swiped) { if (swiped.isNotEmpty()) { kotlinx.coroutines.delay(1400); swiped = "" } }
    var dx by remember { mutableStateOf(0f) }
    Box(modifier.widthIn(max = 560.dp).fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp), clip = false).clip(RoundedCornerShape(24.dp))
        .pointerInput(preview) {
            if (!preview) detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragCancel = { dx = 0f }, onDragEnd = {
                val lim = 70.dp.toPx()
                if (kotlin.math.abs(dx) > lim) {
                    hp()
                    if (dx < 0) { if (kind == "radio") Core.nextStation() else Core.next() } else { if (kind == "radio") Core.prevStation() else Core.prev() }
                    swiped = if (dx < 0) "›" else "‹"
                }
                dx = 0f
            }) { ch, d -> ch.consume(); dx += d }
        }) {
        // glass: Theo ảnh bìa = the cover blurred behind; a fixed colour = coloured glass
        if (tn.key == "cover") {
            Box(Modifier.matchParentSize().background(if (art == null) Brush.verticalGradient(listOf(Color(0xFF3B4556), Color(0xFF262C36)))
                else Brush.verticalGradient(listOf(Color(0xFF202226), Color(0xFF141518)))))
            if (art != null) {
                val m = if (Build.VERSION.SDK_INT >= 31) Modifier.matchParentSize().blur(40.dp) else Modifier.matchParentSize()
                Image(art.asImageBitmap(), null, m, contentScale = ContentScale.Crop, alpha = if (Build.VERSION.SDK_INT >= 31) 0.85f else 0.35f)
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)))
            }
        } else Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(tn.top.copy(alpha = 0.95f), tn.bot.copy(alpha = 0.97f)))))
        // light rim on top + soft shine (raised glass, Samsung)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (tn.light) 0.5f else 0.10f), Color.Transparent), endY = 60f)))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.04f))), RoundedCornerShape(24.dp)))
        Column(Modifier.fillMaxWidth().graphicsLayer { translationX = dx * 0.25f }.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 6.dp)) {
            // row 1: cover + title + ⋯
            Row(Modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(Core.palette.value.map { Color(it) })), contentAlignment = Alignment.Center) {
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else JukeMark(20.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).pointerInput(Unit) { detectTapGestures(onTap = { if (!preview) onOpen() }, onLongPress = { if (!preview) onLong() }) }) {
                    val main = if (preview) t("Song Title", "Tên Bài Hát") else if (kind == "radio" && Core.radioSong.value.isNotBlank()) Core.radioSong.value else Core.title.value.ifBlank { "Tom's Jukebox" }
                    val sub = if (preview) t("Artist", "Ca Sĩ") else if (kind == "radio") Core.title.value.takeIf { Core.radioSong.value.isNotBlank() } ?: t("Radio", "Radio") else subLine().ifBlank { if (kind == "podcast") "Podcast" else t("Music", "Nhạc") }
                    Text(main, color = ink, fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee())
                    Text(sub, color = ink.copy(alpha = 0.72f), fontSize = 11.5.sp, lineHeight = 14.sp, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee())
                }
                Box {
                    BlockBtn(Icons.Rounded.MoreHoriz, 30.dp, 18.dp, t("More", "Thêm")) { if (!preview) menu = true }
                    if (!preview) BarMenu(menu, kind, ctx) { menu = false }
                }
            }
            // row 2: time · thin Samsung waves · time, on one line
            Row(Modifier.fillMaxWidth().height(18.dp).padding(top = 1.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (kind == "radio") "" else fmtTime(if (preview) 83_000 else Core.position.longValue), color = ink.copy(alpha = 0.8f), fontSize = 10.5.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false,
                    modifier = Modifier.widthIn(min = 34.dp))
                SamsungProgress(accent, Modifier.weight(1f), 18.dp, preview = preview)
                Text(if (kind == "radio") "" else fmtTime(if (preview) 214_000 else Core.duration.longValue), color = ink.copy(alpha = 0.8f), fontSize = 10.5.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.widthIn(min = 34.dp))
            }
            SamsungButtons(kind, accent, Modifier.padding(top = 2.dp, end = 4.dp))
        }
        if (swiped.isNotEmpty()) {
            val nm = if (kind == "radio") Core.title.value else Core.title.value
            Box(Modifier.align(Alignment.Center).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("$swiped  $nm", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** ⏮ ⏯ ⏭ in the middle; left and right buttons depend on what is playing. Same-size raised blocks, play only a little bigger. */
@Composable
fun SamsungButtons(kind: String, accent: Color, modifier: Modifier = Modifier, big: Boolean = false) {
    val s = if (big) 52.dp else 38.dp; val sp = if (big) 60.dp else 44.dp; val ic = if (big) 26.dp else 20.dp
    val ink = BarTint.ink()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        when (kind) {
            "radio" -> BlockBtn(Icons.Rounded.Replay30, s, ic, t("Back 30 s", "Lùi 30 giây")) { if (Core.canGoBack()) Core.radioBack(true) }
            "podcast" -> BlockBtn(Icons.Rounded.Replay, s, ic, t("Back 15 s", "Lùi 15 giây"), label = "15") { Core.seekBy(-15_000) }
            else -> BlockBtn(Icons.Rounded.Shuffle, s, ic, t("Shuffle", "Trộn Bài"), tint = if (Core.shuffle.value) accent else null) { Core.toggleShuffle() }
        }
        BlockBtn(Icons.Rounded.SkipPrevious, s, ic + 2.dp, t("Previous", "Bài Trước")) { if (kind == "radio") Core.prevStation() else Core.prev() }
        BlockBtn(if (Core.playing.value) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, sp, ic + 4.dp, t("Play / Pause", "Phát / Dừng"), big = true) { Core.toggle() }
        BlockBtn(Icons.Rounded.SkipNext, s, ic + 2.dp, t("Next", "Bài Sau")) { if (kind == "radio") Core.nextStation() else Core.next() }
        when (kind) {
            "radio" -> LivePill(accent)
            "podcast" -> BlockBtn(Icons.Rounded.Replay, s, ic, "+15 s", label = "15", mirror = true) { Core.seekBy(15_000) }
            else -> BlockBtn(Icons.Rounded.Lyrics, s, ic, t("Lyrics", "Lời Bài Hát"), tint = if (Prefs.lockLyrics.value) accent else null) { LyricsOpen.request() }
        }
    }
    @Suppress("UNUSED_VARIABLE") val unused = ink
}

/** Radio: red dot + LIVE when live; after ⟲30 it shows how far behind and goes back to live when tapped. */
@Composable
private fun LivePill(accent: Color) {
    @Suppress("UNUSED_VARIABLE") val tick = Core.position.longValue
    val behind = if (Core.canGoBack()) Core.behindSec() else 0
    val live = behind < 4
    Row(Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(if (live) BarTint.ink().copy(alpha = 0.14f) else accent.copy(alpha = 0.9f))
        .then(if (!live) Modifier.clickable { Core.radioBack(false) } else Modifier).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (live) { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF4D4D))); Spacer(Modifier.width(6.dp)) }
        Text(if (live) t("LIVE", "TRỰC TIẾP") else "−" + fmtTime(behind * 1000L), color = if (live) BarTint.ink() else Color(0xFF141414), fontSize = 11.sp,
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
