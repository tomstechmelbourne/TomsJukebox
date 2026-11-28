package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.playback.Core
import kotlin.math.abs
import kotlin.math.sin

/** Icon D (tai nghe nét lướt) drawn live, so the 5 bars between the ear cups can move. */
val ICON_NAVY = Color(0xFF071521)
val ICON_NAVY2 = Color(0xFF0E2A3D)
val ICON_SKY = Color(0xFF4CB8D4)
val BarlowSC = FontFamily(Font(R.font.barlow_sc_bold, FontWeight.Bold))

/** Bar heights 0..1 at time [t]: real music levels when playing, otherwise a gentle made-up dance when [always]. */
fun logoBars(t: Float, always: Boolean): FloatArray {
    val base = floatArrayOf(0.31f, 0.69f, 1f, 0.69f, 0.31f)
    val lv = Core.levels.value
    val live = Core.playing.value
    val real = live && lv.any { it > 0.02f }
    return FloatArray(5) { i ->
        when {
            real -> { val b = lv.getOrElse(i * 4 + 1) { 0f }; (0.25f + 0.85f * b.coerceIn(0f, 1f)) }
            live || always -> {
                val k = 0.45f + 0.55f * abs(sin(t * 6.283f * (0.9f + 0.37f * i) + i * 1.3f)) * (0.7f + 0.3f * sin(t * 18.85f + i))
                (base[i] * k * 1.35f).coerceIn(0.16f, 1.2f)
            }
            else -> base[i]
        }
    }
}

/** Headphones + bars inside a box of side [s] centred on [c] (same geometry as the icon). */
fun DrawScope.drawPhones(c: Offset, s: Float, bars: FloatArray, col: Color = ORANGE, wake: Float = 1f) {
    val w = s * 0.065f
    // headband: swoosh drawn from left to right while waking up
    val r = s * 0.40f; val ry = s * 0.44f; val cy = c.y + s * 0.08f
    val n = 48; val upto = (n * wake.coerceIn(0f, 1f)).toInt()
    for (i in 0 until upto) {
        val a0 = Math.toRadians(175.0 - 170.0 * i / n); val a1 = Math.toRadians(175.0 - 170.0 * (i + 1) / n)
        val tt = i / n.toFloat(); val k = when { tt < 0.08f -> tt / 0.08f; tt > 0.92f -> (1 - tt) / 0.08f; else -> 1f }.coerceAtLeast(0.06f)
        drawLine(col, Offset(c.x + r * kotlin.math.cos(a0).toFloat(), cy - ry * kotlin.math.sin(a0).toFloat()),
            Offset(c.x + r * kotlin.math.cos(a1).toFloat(), cy - ry * kotlin.math.sin(a1).toFloat()), w * Math.pow(k.toDouble(), 0.7).toFloat(), StrokeCap.Round)
    }
    val cups = ((wake - 0.55f) / 0.25f).coerceIn(0f, 1f)
    if (cups > 0f) for (sx in listOf(-1f, 1f)) {
        val h = s * 0.30f * cups
        drawRoundRect(col, Offset(c.x + sx * s * 0.40f - s * 0.075f, c.y + s * 0.02f + (s * 0.30f - h) / 2), Size(s * 0.15f, h), CornerRadius(s * 0.06f))
    }
    val barsOn = ((wake - 0.7f) / 0.3f).coerceIn(0f, 1f)
    if (barsOn > 0f) for (i in 0 until 5) {
        val h = s * 0.32f * bars[i] * barsOn
        val x = c.x + (i - 2) * s * 0.095f
        drawLine(col, Offset(x, c.y + s * 0.17f - h / 2), Offset(x, c.y + s * 0.17f + h / 2), w * 0.55f, StrokeCap.Round)
    }
}

/**
 * The round app icon. [withText] adds TOM'S / JUKEBOX inside the circle; [always] keeps the bars dancing even with no music
 * (splash, About); otherwise they move only while music plays. [wake] 0..1 draws the "Tai Nghe Đánh Thức" build-up.
 */
@Composable
fun JukeLogo(size: Dp, modifier: Modifier = Modifier, withText: Boolean = true, always: Boolean = false, circle: Boolean = true, wake: () -> Float = { 1f }, textIn: () -> Float = { 1f }) {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val st = System.nanoTime(); while (true) withFrameNanos { t.floatValue = (it - st) / 1e9f } }
    val tm = rememberTextMeasurer()
    Canvas(modifier.size(size)) {
        val R = this.size.minDimension / 2; val c = center
        if (circle) drawCircle(Brush.radialGradient(listOf(ICON_NAVY2, ICON_NAVY), Offset(c.x, c.y - R * 0.25f), R * 1.2f), R, c)
        val bars = logoBars(t.floatValue, always)
        if (withText) {
            drawPhones(Offset(c.x, c.y - R * 0.34f), R * 0.78f, bars, wake = wake())
            val a = textIn().coerceIn(0f, 1f)
            if (a > 0f) {
                val px = R / (density * fontScale)
                val l1 = tm.measure("TOM'S", TextStyle(color = ICON_SKY.copy(alpha = a), fontSize = (px * 0.26f).sp, fontFamily = BarlowSC, fontWeight = FontWeight.Bold))
                val l2 = tm.measure("JUKEBOX", TextStyle(color = ORANGE.copy(alpha = ((a - 0.4f) / 0.6f).coerceIn(0f, 1f)), fontSize = (px * 0.30f).sp, fontFamily = BarlowSC, fontWeight = FontWeight.Bold))
                drawText(l1, topLeft = Offset(c.x - l1.size.width / 2, c.y + R * 0.30f - l1.firstBaseline))
                drawText(l2, topLeft = Offset(c.x - l2.size.width / 2, c.y + R * 0.60f - l2.firstBaseline))
            }
        } else drawPhones(Offset(c.x, c.y - R * 0.12f), R * 1.15f, bars, wake = wake())
    }
}

/** Small header / card logo: icon without text, bars move with the music. */
@Composable
fun JukeMark(size: Dp, modifier: Modifier = Modifier) = JukeLogo(size, modifier, withText = false)

