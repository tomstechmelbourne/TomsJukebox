package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** 0.9.15 – the 3 3D visualisations of tab K: Thành Phố Âm Thanh, Sóng Địa Hình, Quả Cầu Nhịp. */
private val SPHERE: List<FloatArray> by lazy {
    val n = 420
    (0 until n).map { i -> val y = 1f - (i + 0.5f) / n * 2f; val r = sqrt(1f - y * y); val th = i * 2.399963f; floatArrayOf(cos(th) * r, y, sin(th) * r, i.toFloat()) }
}

fun DrawScope.drawViz3D(k: Int, time: Float, lv: FloatArray, cols: List<Color>) {
    val w = size.width; val h = size.height; val n = lv.size
    fun lvl(i: Int) = lv[i.coerceIn(0, n - 1)]
    val bass = (lvl(0) + lvl(1) + lvl(2)) / 3f
    when (k) {
        0 -> {   // Thành Phố Âm Thanh: isometric boxes, bass in the middle
            val g = 8; val u = min(w, h * 1.6f) / (g * 2.2f); val cw = u; val ch = u * 0.57f
            val ox = w / 2; val oy = h * 0.5f - g * ch * 0.5f
            for (s in 0..2 * (g - 1)) for (i in 0 until g) { val j = s - i; if (j < 0 || j >= g) continue
                val d = hypot(i - (g - 1) / 2f, j - (g - 1) / 2f) / ((g - 1) / 1.41f)
                val v = lvl((d * (n - 1) * 0.9f).toInt()); val bh = (0.06f + v * 0.9f) * h * 0.42f
                val x = ox + (i - j) * cw; val y = oy + (i + j) * ch
                val hue = (30f - v * 60f + 360f) % 360f
                fun face(c: Color, p: List<Offset>) { drawPath(Path().apply { moveTo(p[0].x, p[0].y); for (q in 1 until p.size) lineTo(p[q].x, p[q].y); close() }, c) }
                face(Color.hsv(hue, 0.85f, (0.75f + v * 0.25f).coerceAtMost(1f)), listOf(Offset(x, y - bh), Offset(x + cw, y - bh + ch), Offset(x, y - bh + 2 * ch), Offset(x - cw, y - bh + ch)))
                face(Color.hsv(hue, 0.8f, 0.45f + v * 0.15f), listOf(Offset(x - cw, y - bh + ch), Offset(x, y - bh + 2 * ch), Offset(x, y + 2 * ch), Offset(x - cw, y + ch)))
                face(Color.hsv(hue, 0.8f, 0.3f + v * 0.1f), listOf(Offset(x + cw, y - bh + ch), Offset(x, y - bh + 2 * ch), Offset(x, y + 2 * ch), Offset(x + cw, y + ch)))
                if (v > 0.7f) drawCircle(Color(0xFFFFF0C8).copy(alpha = ((v - 0.7f) * 2.5f).coerceAtMost(1f)), u * 0.12f, Offset(x, y - bh + ch))
            }
        }
        1 -> {   // Sóng Địa Hình: ridges running towards you, a sun on the horizon
            drawRect(Brush.verticalGradient(listOf(Color(0xFF120A24), Color(0xFF2A0F3A), Color(0xFF05030A))))
            val hz = h * 0.3f
            drawArc(cols.firstOrNull() ?: ORANGE, 180f, 180f, true, Offset(w / 2 - h * 0.11f * (1 + bass * 0.08f), hz - h * 0.11f), androidx.compose.ui.geometry.Size(h * 0.22f * (1 + bass * 0.08f), h * 0.22f), alpha = 0.9f)
            val rows = 26; val sp = (time * 1.6f) % 1f; val step = floor(time * 1.6f)
            for (r in rows downTo 0) { val z = 1.25f + (r - sp) * 0.45f; if (z < 1.1f) continue
                val sy = hz + h * 0.95f / z * 0.55f; val sc = 1f / z
                val pts = (0..40).map { kk -> val fx = kk / 40f - 0.5f; val band = (abs(fx) * 2 * (n - 1)).toInt()
                    val amp = lvl(n - 1 - band) * (1f - abs(fx) * 0.9f) * h * 0.22f * sc * (0.6f + 0.4f * sin(r * 0.9f + (step + r) * 0.9f + kk * 0.5f))
                    Offset(w / 2 + fx * w * 1.6f * sc, sy - max(0f, amp)) }
                val fill = Path().apply { moveTo(pts[0].x, h); pts.forEach { lineTo(it.x, it.y) }; lineTo(pts.last().x, h); close() }
                drawPath(fill, Color(0xFF07040D))
                val line = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(line, Color.hsv((300f - r * 6f + 360f) % 360f, 0.9f, 1f, (1.3f - r / rows.toFloat()).coerceIn(0f, 1f)), style = Stroke(max(1f, 2.6f * sc * h / 600f)))
            }
        }
        else -> {  // Quả Cầu Nhịp: a sphere of dots that turns and swells with the bass
            val cx = w / 2; val cy = h / 2; val r0 = min(w, h) * 0.32f * (1 + bass * 0.22f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7A5CFF).copy(alpha = 0.25f + bass * 0.3f), Color.Transparent), Offset(cx, cy), r0 * 1.8f), r0 * 1.8f, Offset(cx, cy))
            val ay = time * 0.5f; val ax = 0.45f + sin(time * 0.3f) * 0.2f
            val pr = SPHERE.map { p -> val b = p[3].toInt() % n; val d = 1 + lvl(b) * 0.22f
                val x = p[0] * cos(ay) + p[2] * sin(ay); var z = -p[0] * sin(ay) + p[2] * cos(ay); val y = p[1] * cos(ax) - z * sin(ax); z = p[1] * sin(ax) + z * cos(ax)
                floatArrayOf(x * d, y * d, z, b.toFloat()) }.sortedBy { it[2] }
            for (p in pr) { val b = p[3].toInt(); val v = lvl(b); val z = p[2]
                drawCircle(Color.hsv((200f + b * 4f + v * 60f) % 360f, 0.85f, (0.6f + z * 0.25f + v * 0.15f).coerceIn(0f, 1f), (0.35f + (z + 1) * 0.32f).coerceIn(0f, 1f)),
                    max(0.8f, (2.2f + z * 1.2f) * min(w, h) / 330f), Offset(cx + p[0] * r0, cy + p[1] * r0)) }
        }
    }
}
