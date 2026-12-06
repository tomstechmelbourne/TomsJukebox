package com.tomstechsolutions.jukebox.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.App
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t
import java.text.Normalizer
import kotlin.math.abs

/** 0.9.13 – shared pieces for the three tabs (Radio / Thư Viện / Podcast). */

/** Lower-case, no accents, đ → d: "Hương Lan" and "huong lan" match. */
fun norm(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd').replace('Đ', 'd')
fun matches(q: String, vararg fields: String): Boolean { val n = norm(q.trim()); return n.isEmpty() || fields.any { norm(it).contains(n) } }

/** How many times each song was played (for "Nghe Nhiều"). Kept on the phone only. */
object PlayStats {
    private fun sp() = App.ctx.getSharedPreferences("play_counts", Context.MODE_PRIVATE)
    fun add(uri: String) { if (uri.isBlank()) return; try { val p = sp(); p.edit().putInt(uri, p.getInt(uri, 0) + 1).apply() } catch (_: Exception) { } }
    fun count(uri: String): Int = try { sp().getInt(uri, 0) } catch (_: Exception) { 0 }
}

/** Gọn / Vừa / Rộng – row height and cover size for the lists. */
object RowSize {
    fun pad() = when (Prefs.rowSize.value) { "compact" -> 4.dp; "wide" -> 11.dp; else -> 7.dp }
    fun cover() = when (Prefs.rowSize.value) { "compact" -> 40.dp; "wide" -> 56.dp; else -> 48.dp }
    fun title() = when (Prefs.rowSize.value) { "compact" -> 14.sp; "wide" -> 17.sp; else -> 15.sp }
    fun sub() = when (Prefs.rowSize.value) { "compact" -> 11.sp; "wide" -> 14.sp; else -> 12.sp }
}

/** The order of things the user can drag (library chips, bottom tabs): "6,0,1,…". */
fun orderOf(saved: String, default: List<Int>): List<Int> {
    val l = saved.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in default }.distinct()
    return l + default.filter { it !in l }
}
fun moved(list: List<Int>, from: Int, to: Int): List<Int> = list.toMutableList().apply { add(to.coerceIn(0, size - 1), removeAt(from)) }

/**
 * A row you can scroll sideways; hold an item for a moment and drag it to a new place (0.9.13, Tom asked to move the chips).
 * [onMove] is called each time the item passes a neighbour.
 */
@Composable
fun <T> ReorderRow(items: List<T>, key: (T) -> Any, onMove: (Int, Int) -> Unit, modifier: Modifier = Modifier, content: @Composable (T, Boolean) -> Unit) {
    val hp = LocalHapticFeedback.current
    val widths = remember { mutableStateMapOf<Any, Float>() }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    var dx by remember { mutableFloatStateOf(0f) }
    Row(modifier.horizontalScroll(rememberScrollState(), enabled = dragKey == null), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { item ->
            val k = key(item)
            val dragging = dragKey == k
            Box(Modifier.onGloballyPositioned { widths[k] = it.size.width.toFloat() }
                .graphicsLayer { if (dragging) { translationX = dx; scaleX = 1.08f; scaleY = 1.08f; shadowElevation = 12f } }
                .pointerInput(k, items.size) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { dragKey = k; dx = 0f; hp.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onDragEnd = { dragKey = null; dx = 0f }, onDragCancel = { dragKey = null; dx = 0f },
                    ) { ch, d ->
                        ch.consume(); dx += d.x
                        val i = items.indexOfFirst { key(it) == k }
                        if (dx > 0 && i < items.size - 1) { val w = widths[key(items[i + 1])] ?: 0f; if (dx > w / 2) { onMove(i, i + 1); dx -= w; hp.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
                        else if (dx < 0 && i > 0) { val w = widths[key(items[i - 1])] ?: 0f; if (-dx > w / 2) { onMove(i, i - 1); dx += w; hp.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
                    }
                }) { content(item, dragging) }
        }
    }
}

/**
 * Swipe a row: to the right = ♥ Yêu Thích, to the left = [leftLabel] (Phát Kế Tiếp / Đã Nghe). Short swipes spring back.
 */
@Composable
fun SwipeRow(leftLabel: String, onRight: (() -> Unit)?, onLeft: (() -> Unit)?, content: @Composable () -> Unit) {
    if (!Prefs.rowSwipe.value || (onRight == null && onLeft == null)) { content(); return }
    val hp = LocalHapticFeedback.current
    var dx by remember { mutableFloatStateOf(0f) }
    val shown by animateFloatAsState(dx, label = "swipe")
    Box(Modifier.fillMaxWidth()) {
        if (shown > 4f && onRight != null) Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)).background(Color(0x55FF4D6D)), contentAlignment = Alignment.CenterStart) {
            Text("♥  " + t("Favourite", "Yêu Thích"), color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp)) }
        if (shown < -4f && onLeft != null) Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)).background(Color(0x5548B0C8)), contentAlignment = Alignment.CenterEnd) {
            Text("$leftLabel  ⏭", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 16.dp)) }
        Box(Modifier.graphicsLayer { translationX = shown }.pointerInput(onRight != null, onLeft != null) {
            detectHorizontalDragGestures(onDragEnd = {
                val lim = 90.dp.toPx()
                if (dx > lim) { onRight?.invoke(); hp.performHapticFeedback(HapticFeedbackType.LongPress) }
                else if (dx < -lim) { onLeft?.invoke(); hp.performHapticFeedback(HapticFeedbackType.LongPress) }
                dx = 0f }, onDragCancel = { dx = 0f }) { ch, d ->
                val nd = dx + d
                if ((nd > 0 && onRight != null) || (nd < 0 && onLeft != null)) { ch.consume(); dx = nd.coerceIn(-160.dp.toPx(), 160.dp.toPx()) }
            }
        }) { content() }
    }
}

/** A–Z bar on the right edge (Vietnamese letters too). Drag or tap a letter to jump. */
val AZ = listOf("#", "A", "Ă", "Â", "B", "C", "D", "Đ", "E", "Ê", "G", "H", "I", "K", "L", "M", "N", "O", "Ô", "Ơ", "P", "Q", "R", "S", "T", "U", "Ư", "V", "X", "Y", "Z")
private val AZ_SHORT = listOf("#", "A", "B", "C", "D", "Đ", "E", "G", "H", "I", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "X", "Y", "Z")

/** First letter used for the A–Z bar ("Ă/Â" → A unless the full bar is shown, "Đ" stays Đ). */
fun azKey(s: String): String {
    val c = s.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    if (c == 'Đ') return "Đ"
    val base = norm(c.toString()).uppercase()
    return if (base.isNotEmpty() && base[0] in 'A'..'Z') base.take(1) else "#"
}

@Composable
fun AzBar(th: JTheme, modifier: Modifier = Modifier, onLetter: (String) -> Unit) {
    var picked by remember { mutableStateOf("") }
    var h by remember { mutableFloatStateOf(1f) }
    val letters = AZ_SHORT
    Box(modifier) {
        Column(Modifier.fillMaxHeight().width(22.dp).onGloballyPositioned { h = it.size.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                fun at(y: Float) { val l = letters[((y / h) * letters.size).toInt().coerceIn(0, letters.size - 1)]; if (l != picked) { picked = l; onLetter(l) } }
                detectVerticalDragGestures(onDragStart = { at(it.y) }, onDragEnd = { picked = "" }, onDragCancel = { picked = "" }) { ch, _ -> ch.consume(); at(ch.position.y) }
            }
            .pointerInput(Unit) { detectTapGestures { o -> val l = letters[((o.y / h) * letters.size).toInt().coerceIn(0, letters.size - 1)]; onLetter(l) } },
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
            letters.forEach { Text(it, color = if (it == picked) th.accent else th.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
        if (picked.isNotBlank()) Box(Modifier.align(Alignment.CenterStart).padding(end = 30.dp).graphicsLayer { translationX = -70f }
            .clip(RoundedCornerShape(16.dp)).background(th.accent).padding(horizontal = 18.dp, vertical = 10.dp)) {
            Text(picked, color = Color(0xFF2A1A00), fontSize = 28.sp, fontWeight = FontWeight.Black)
        }
    }
}

/** "Lọc · N" button + the note when filters leave only a few results. */
@Composable
fun FilterButton(count: Int, th: JTheme, onClick: () -> Unit) {
    Box(Modifier.padding(end = 6.dp, bottom = 4.dp).clip(RoundedCornerShape(16.dp))
        .background(if (count > 0) th.accent.copy(alpha = 0.18f) else Color.Transparent)
        .then(Modifier.clickable { onClick() }).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(t("Filter", "Lọc") + if (count > 0) " · $count" else " ▾", color = th.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FilterNote(text: String, th: JTheme, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(th.accent.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = th.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(t("Clear Filters", "Bỏ Lọc"), color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onClear() }.padding(start = 10.dp))
    }
}

/** ☰ / ▦ – list or grid. */
@Composable
fun ViewToggle(grid: Boolean, th: JTheme, onChange: (Boolean) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x1FFFFFFF))) {
        Text("☰", color = if (!grid) Color(0xFF04202C) else th.text, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (!grid) SKY else Color.Transparent).clickable { onChange(false) }.padding(horizontal = 10.dp, vertical = 5.dp))
        Text("▦", color = if (grid) Color(0xFF04202C) else th.text, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (grid) SKY else Color.Transparent).clickable { onChange(true) }.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

/** Collapsing page header: the big title slides away while the list scrolls down (0.9.13). */
class Collapse { var hidden by mutableStateOf(false) }
fun collapseConnection(c: Collapse) = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
        if (available.y < -8f) c.hidden = true else if (available.y > 12f) c.hidden = false
        return androidx.compose.ui.geometry.Offset.Zero
    }
}

@Suppress("unused") private fun unusedAbs(x: Float) = abs(x)

/**
 * Fold opened: drag a song by its ⠿ handle onto Now Playing (beside the list) to put it in the queue;
 * dropped on a row of the open queue it goes right there, anywhere else on Now Playing it plays next.
 */
object DragQueue {
    val track = mutableStateOf<com.tomstechsolutions.jukebox.data.Track?>(null)
    val pos = mutableStateOf(androidx.compose.ui.geometry.Offset.Zero)
    var target: androidx.compose.ui.geometry.Rect? = null
    val rows = HashMap<Int, androidx.compose.ui.geometry.Rect>()
    val hover = mutableStateOf(-2)          // -2 = not over Now Playing, -1 = over it (play next), n = before queue row n
    fun update(p: androidx.compose.ui.geometry.Offset) {
        pos.value = p
        val t = target
        hover.value = if (t == null || !t.contains(p)) -2 else rows.entries.firstOrNull { it.value.contains(p) }?.key ?: -1
    }
    fun drop() {
        val tr = track.value ?: return
        when (val h = hover.value) {
            -2 -> {}
            -1 -> { com.tomstechsolutions.jukebox.playback.Core.addToQueue(listOf(tr), next = true); Toasts.show(t("Plays next: ", "Phát kế tiếp: ") + tr.title) }
            else -> { com.tomstechsolutions.jukebox.playback.Core.insertAt(tr, h); Toasts.show(t("Put in the queue at ", "Đã chèn vào hàng chờ ở vị trí ") + (h + 1)) }
        }
        track.value = null; hover.value = -2
    }
}

/** The ⠿ handle (only shown when Now Playing is beside the list). */
@Composable
fun DragHandle(tr: com.tomstechsolutions.jukebox.data.Track, th: JTheme) {
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Text("⠿", color = th.muted, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 6.dp)
        .onGloballyPositioned { c -> origin = c.localToRoot(androidx.compose.ui.geometry.Offset.Zero) }
        .pointerInput(tr.uri) {
            detectDragGestures(onDragStart = { o -> DragQueue.track.value = tr; DragQueue.update(origin + o) },
                onDragEnd = { DragQueue.drop() }, onDragCancel = { DragQueue.track.value = null }) { ch, _ -> ch.consume(); DragQueue.update(origin + ch.position) }
        })
}

/** The floating song while it is dragged (drawn over everything in AppRoot). */
@Composable
fun DragOverlay() {
    val tr = DragQueue.track.value ?: return
    val p = DragQueue.pos.value
    Box(Modifier.fillMaxSize()) {
        Text("♪ " + tr.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.graphicsLayer { translationX = p.x - 40f; translationY = p.y - 60f }
                .clip(RoundedCornerShape(14.dp)).background(if (DragQueue.hover.value > -2) Color(0xE6FBB040) else Color(0xCC1B2A33)).padding(horizontal = 14.dp, vertical = 8.dp))
    }
}
