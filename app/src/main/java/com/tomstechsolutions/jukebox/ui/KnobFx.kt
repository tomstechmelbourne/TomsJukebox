package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * 0.9.13 – Hiệu Ứng Chấm Thời Gian: 12 looks for the round knob on the time bar (Tom chose all 12, demo tab H).
 * All drawing is stateless (from the clock and the last beat), so it costs nothing when the bar is not on screen.
 */
object KnobFx {
    val names = listOf(
        "Glow With The Beat" to "Phát Sáng Theo Nhịp", "Ripples" to "Vòng Sóng Lan", "Sparkle Trail" to "Vệt Sao Lấp Lánh",
        "Spinning Record" to "Đĩa Than Xoay", "Follow The Look" to "Theo Giao Diện", "Light Blade" to "Kiếm Ánh Sáng",
        "Double Light Blade" to "Kiếm Ánh Sáng Hai Lưỡi", "Rainbow Laser" to "Laser Bảy Màu", "Laser Shot On The Beat" to "Tia Laser Bắn Theo Nhịp",
        "Plasma" to "Điện Plasma", "Shooting Star" to "Sao Băng", "Stage Lasers" to "Đèn Laser Sân Khấu",
    )
    const val RANDOM = 99
    private var randomPick = -1

    /** The style in use (Random picks one per app start). */
    fun style(): Int {
        val s = Prefs.knobFx.value
        if (s != RANDOM) return s.coerceIn(0, names.size - 1)
        if (randomPick < 0) randomPick = names.indices.random()
        return randomPick
    }
    fun name(i: Int) = if (i == RANDOM) t("Random", "Ngẫu Nhiên") else names.getOrNull(i)?.let { t(it.first, it.second) } ?: ""

    private fun hash(i: Int, k: Int): Float { val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f; return x - floor(x) }

    /** 1 right on a beat, falling to 0 over ~400 ms; without beat detection, follows the bass level. */
    fun beat(clock: Float): Float {
        if (!Core.playing.value) return 0f
        val since = System.currentTimeMillis() - Core.beat.longValue
        if (since in 0..2000) return ((1f - since / 420f).coerceIn(0f, 1f)).let { it * it * it }
        return (levelsAt(clock).take(3).average().toFloat() * 1.4f - 0.2f).coerceIn(0f, 1f)
    }

    private fun lookKind(): String = Prefs.look.value.let { if (it.startsWith("lk:x_")) "xmas" else if (it.startsWith("lk:t_")) "tet" else "toms" }

    /**
     * Draw the knob at [x],[y]. [left] is where the played part starts (blades are drawn over it), [kr] the normal knob radius,
     * [col] the colour from the album cover, [clock] seconds, [dragging] while the user moves it.
     */
    fun DrawScope.drawKnob(style: Int, x: Float, y: Float, left: Float, right: Float, kr: Float, col: Color, clock: Float, dragging: Boolean, barTh: Float) {
        val playing = Core.playing.value
        val b = beat(clock)
        val base = kr * (if (dragging) 1.35f else 1f)
        val dim = if (playing) 1f else 0.55f
        fun halo(r: Float, c: Color, a: Float) = drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
        fun dot(fill: Color = Color.White, ring: Color? = col) { drawCircle(fill, base, Offset(x, y)); ring?.let { drawCircle(it, base, Offset(x, y), style = Stroke(base * 0.3f)) } }
        when (style) {
            1 -> {                                                        // Vòng Sóng Lan
                val since = (System.currentTimeMillis() - Core.beat.longValue).toFloat()
                val ph = if (since in 0f..1100f) since / 1100f else if (playing) (clock * 0.9f) % 1f else -1f
                if (ph >= 0f) for (k in 0..1) { val p = (ph + k * 0.5f) % 1f
                    drawCircle(col.copy(alpha = (1 - p) * 0.9f * dim), base + p * 34.dp.toPx(), Offset(x, y), style = Stroke(2.5.dp.toPx() * (1 - p) + 0.5f)) }
                dot()
            }
            2 -> {                                                        // Vệt Sao Lấp Lánh
                if (playing) for (i in 0 until 22) { val ph = (clock * 1.3f + i / 22f) % 1f; val gen = floor(clock * 1.3f + i / 22f).toInt()
                    val px = x - ph * 64.dp.toPx() * (0.6f + hash(i, gen)); if (px < left) continue
                    val py = y + (hash(gen, i) - 0.5f) * 14.dp.toPx() * ph
                    val tw = if (sin(clock * 20f + i) > 0.7f) 1.6f else 1f
                    drawCircle((if (i % 2 == 0) col else Color.White).copy(alpha = (1 - ph)), (1.2f + hash(i, 3) * 2f).dp.toPx() * (1 - ph * 0.5f) * tw, Offset(px, py)) }
                halo(base * 2.3f, col, 0.55f * dim); dot(ring = null)
            }
            3 -> {                                                        // Đĩa Than Xoay
                val r = base * 1.9f
                rotate(if (playing) clock * 200f else 0f, Offset(x, y)) {
                    drawCircle(Color(0xFF111111), r, Offset(x, y))
                    for (i in 1..3) drawCircle(Color(0x1FFFFFFF), r * (0.45f + i * 0.15f), Offset(x, y), style = Stroke(1f))
                    drawCircle(col, r * 0.38f, Offset(x, y))
                    drawLine(Color(0xB3FFFFFF), Offset(x - r * 0.2f, y - r * 0.05f), Offset(x + r * 0.2f, y - r * 0.05f), 1.5f)
                    drawCircle(Color.White, r * 0.07f, Offset(x, y))
                    drawArc(Color(0x59FFFFFF), -52f, 24f, false, Offset(x - r, y - r), Size(r * 2, r * 2), style = Stroke(2f))
                }
            }
            4 -> when (lookKind()) {                                      // Theo Giao Diện
                "xmas" -> { halo(base * (2.6f + b * 1.6f), Color(0xFFFFDC78), 0.8f * dim)
                    for (i in 0 until 4) { val a = i * PI.toFloat() / 2 + if (playing) sin(clock) * 0.08f else 0f; val l = base * (2.4f + b)
                        drawLine(Color(0xFFFFECAA).copy(alpha = 0.55f * dim), Offset(x, y), Offset(x + cos(a) * l, y + sin(a) * l), 1.5.dp.toPx()) }
                    star(x, y, base * 1.35f * (1 + b * 0.12f), Color(0xFFFFE9A8)) }
                "tet" -> { halo(base * 2.6f, Color(0xFFFFD23F), 0.5f * dim); flower(x, y, base * 1.5f * (1 + b * 0.1f), if (playing) clock * 0.8f else 0f) }
                else -> { halo(base * (2.2f + b * 1.8f), ORANGE, 0.7f * dim); drawCircle(ORANGE, base, Offset(x, y)); drawCircle(Color.White, base, Offset(x, y), style = Stroke(base * 0.28f)) }
            }
            5, 6, 7 -> {                                                  // Kiếm Ánh Sáng / Hai Lưỡi / Laser Bảy Màu
                val hum = if (playing) 0.9f + sin(clock * 47f) * 0.05f + sin(clock * 13f) * 0.05f + b * 0.25f else 0.7f
                val span = (right - left) * 0.28f
                val segs = if (style == 6) listOf((x - span).coerceAtLeast(left) to x, x to (x + span).coerceAtMost(right)) else listOf(left to x)
                val hue = (clock * 120f) % 360f
                val c = if (style == 7) Color.hsv(hue, 0.9f, 1f) else col
                segs.forEach { (a, e) -> if (e - a < 2f) return@forEach
                    // Laser Bảy Màu: seven solid colour pieces (no gradient shader made every frame)
                    for ((wd, al) in listOf(26f to 0.18f, 14f to 0.38f, 7f to 0.85f)) {
                        val sw = wd.dp.toPx() / 3f * (1 + b * 0.25f)
                        if (style == 7) { val n = 7; val step = (e - a) / n
                            for (k in 0 until n) drawLine(Color.hsv((k * 51f + clock * 120f) % 360f, 0.9f, 1f).copy(alpha = al * hum),
                                Offset(a + step * k, y), Offset(a + step * (k + 1), y), sw, if (k == 0 || k == n - 1) StrokeCap.Round else StrokeCap.Butt) }
                        else drawLine(c.copy(alpha = al * hum), Offset(a, y), Offset(e, y), sw, StrokeCap.Round)
                    }
                    drawLine(Color.White.copy(alpha = 0.95f), Offset(a, y), Offset(e, y), 1.6.dp.toPx(), StrokeCap.Round) }
                val hw = 5.dp.toPx(); val hh = 7.dp.toPx()                // the hilt
                drawRoundRect(Color(0xFF9AA3AD), Offset(x - hw, y - hh), Size(hw * 2, hh * 2), CornerRadius(2f))
                for (i in 0..2) drawRect(Color(0xFF4A525B), Offset(x - hw, y - hh + 2.dp.toPx() + i * 4.dp.toPx()), Size(hw * 2, 1.5.dp.toPx()))
                drawRect(c, Offset(x - 2.dp.toPx(), y - hh - 2.5.dp.toPx()), Size(4.dp.toPx(), 2.5.dp.toPx()))
            }
            8 -> {                                                        // Tia Laser Bắn Theo Nhịp
                val since = (System.currentTimeMillis() - Core.beat.longValue).toFloat()
                val p = if (since in 0f..450f) since / 450f else if (playing && since > 2000f) (clock * 2f) % 1f else -1f
                if (p >= 0f && x - left > 4f) { val hx = left + (x - left) * p; val tl = 60.dp.toPx()
                    drawLine(Brush.horizontalGradient(listOf(col.copy(alpha = 0f), Color.White), hx - tl, hx), Offset((hx - tl).coerceAtLeast(left), y), Offset(hx, y), 4.dp.toPx(), StrokeCap.Round) }
                halo(base * (2f + b * 1.5f), col, 0.8f * dim); dot(ring = null)
            }
            9 -> {                                                        // Điện Plasma
                if (x - left > 2f) { drawLine(col.copy(alpha = 0.55f), Offset(left, y), Offset(x, y), 6.dp.toPx(), StrokeCap.Round); drawLine(Color.White, Offset(left, y), Offset(x, y), 2.dp.toPx(), StrokeCap.Round) }
                if (playing && x - left > 20f) { val q = floor(clock * 18f).toInt(); val n = 2 + (b * 4).toInt()
                    for (j in 0 until n) { if (hash(q, j) < 0.35f) continue
                        val sx = left + hash(j, q) * (x - left); val len = (20 + hash(q + 1, j) * 60).dp.toPx()
                        val path = Path().apply { moveTo(sx, y); var px = sx
                            for (s in 1..6) { px += len / 6; lineTo(px.coerceAtMost(x), y + (hash(q + s, j * 7) - 0.5f) * 22.dp.toPx() * (if (s < 6) 1f else 0f)) } }
                        drawPath(path, (if (j % 2 == 0) Color.White else col).copy(alpha = 0.9f), style = Stroke(1.3.dp.toPx())) } }
                halo(base * 2.5f, col, 0.8f * dim); drawCircle(Color.White, base * 0.9f, Offset(x, y))
            }
            10 -> {                                                       // Sao Băng
                val tl = minOf(x - left, 150.dp.toPx()) * (if (playing) 0.85f + b * 0.3f else 0.5f)
                if (tl > 4f) { val path = Path().apply { moveTo(x - tl, y); quadraticBezierTo(x - tl * 0.4f, y - 6.dp.toPx(), x, y - base * 0.8f); lineTo(x, y + base * 0.8f); quadraticBezierTo(x - tl * 0.4f, y + 6.dp.toPx(), x - tl, y); close() }
                    drawPath(path, Brush.horizontalGradient(listOf(col.copy(alpha = 0f), col.copy(alpha = 0.55f), Color.White), x - tl, x))
                    val q = floor(clock * 10f).toInt()
                    for (i in 0 until 6) drawCircle(Color(0xCCFFFFFF), hash(q, i) * 1.6.dp.toPx(), Offset(x - hash(i, q) * tl * 0.8f, y + (hash(q + 3, i) - 0.5f) * 12.dp.toPx())) }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * dim), col.copy(alpha = 0.6f * dim), Color.Transparent), Offset(x, y), base * 2.6f), base * 2.6f, Offset(x, y))
            }
            11 -> {                                                       // Đèn Laser Sân Khấu
                val n = 7; val spread = PI.toFloat() * 0.75f; val swing = if (playing) sin(clock * 1.6f) * 0.35f else 0f
                for (i in 0 until n) { val a = -PI.toFloat() / 2 - spread / 2 + spread * i / (n - 1) + swing; val len = (40 + b * 30).dp.toPx()
                    val end = Offset(x + cos(a) * len, y + sin(a) * len)
                    drawLine(Brush.linearGradient(listOf(col.copy(alpha = 0.9f * dim), Color.Transparent), Offset(x, y), end), Offset(x, y), end, 2.dp.toPx(), blendMode = BlendMode.Screen) }
                drawCircle(Color.White, base * (1 + b * 0.15f), Offset(x, y)); drawCircle(col, base * (1 + b * 0.15f), Offset(x, y), style = Stroke(base * 0.3f))
            }
            else -> {                                                     // 0 Phát Sáng Theo Nhịp
                halo(base * (2.2f + b * 2.2f), col, 0.75f * dim)
                drawCircle(Color.White, base * (1 + b * 0.15f), Offset(x, y)); drawCircle(col, base * (1 + b * 0.15f), Offset(x, y), style = Stroke(base * 0.3f))
            }
        }
    }

    private fun DrawScope.star(x: Float, y: Float, r: Float, c: Color) {
        val p = Path(); for (i in 0 until 10) { val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5; val rr = if (i % 2 == 1) r * 0.42f else r
            if (i == 0) p.moveTo(x + cos(a) * rr, y + sin(a) * rr) else p.lineTo(x + cos(a) * rr, y + sin(a) * rr) }
        p.close(); drawPath(p, c)
    }
    private fun DrawScope.flower(x: Float, y: Float, r: Float, rot: Float) {
        for (i in 0 until 5) { val a = rot + i * 2 * PI.toFloat() / 5
            rotate(a * 180f / PI.toFloat(), Offset(x + cos(a) * r * 0.55f, y + sin(a) * r * 0.55f)) {
                drawOval(Color(0xFFFFD23F), Offset(x + cos(a) * r * 0.55f - r * 0.5f, y + sin(a) * r * 0.55f - r * 0.34f), Size(r, r * 0.68f)) } }
        drawCircle(Color(0xFFE85D04), r * 0.28f, Offset(x, y))
    }

    @Suppress("unused") private fun soft(v: Float) = exp(-v * v)
}

/** Settings › Giao Diện › Chấm Thời Gian: a live preview of each knob, tap to choose. */
@androidx.compose.runtime.Composable
fun KnobPicker(th: JTheme) {
    val clock by rememberClock()
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        items(listOf(KnobFx.RANDOM) + KnobFx.names.indices.toList()) { i ->
            val on = Prefs.knobFx.value == i
            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.width(128.dp)
                .then(androidx.compose.ui.Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)))
                .background(if (on) th.accent.copy(alpha = 0.25f) else Color(0x22FFFFFF))
                .border(if (on) 2.dp else 0.dp, if (on) th.accent else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                .clickable { Prefs.knobFx.value = i }.padding(8.dp)) {
                androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxWidth().height(46.dp)) {
                    val kr = 7.dp.toPx(); val left = 14.dp.toPx(); val right = size.width - 14.dp.toPx(); val y = size.height * 0.6f
                    val x = left + (right - left) * (0.55f + 0.1f * sin(clock * 0.4f))
                    drawLine(Color(0x55FFFFFF), Offset(left, y), Offset(right, y), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(Color.White, Offset(left, y), Offset(x, y), 3.dp.toPx(), StrokeCap.Round)
                    val st = if (i == KnobFx.RANDOM) ((clock / 1.5f).toInt() % KnobFx.names.size) else i
                    with(KnobFx) { drawKnob(st, x, y, left, right, kr, Color(0xFFFF4FA3), clock, false, 3.dp.toPx()) }
                }
                androidx.compose.material3.Text(KnobFx.name(i), color = th.text, fontSize = 12.sp, maxLines = 2, lineHeight = 14.sp)
            }
        }
    }
}
