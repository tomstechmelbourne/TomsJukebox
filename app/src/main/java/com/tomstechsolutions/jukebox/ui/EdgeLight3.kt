package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.tomstechsolutions.jukebox.Prefs
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Ánh Sáng Chạy Viền 28–55 (0.9.7): Samsung-style (Cơ Bản, Đa Sắc, Tỏa Sáng, Kim Tuyến, Bong Bóng, Trái Tim, Đèn Rọi, Tiếng Vọng,
 *  Nhật Thực, Chấm Bi, Boomerang, Ăn Mừng, Thiên Hà, Vòng Lặp, Hố Đen) and our own (Sóng Biển … Hai Màu Ảnh Bìa Nhịp Thở).
 *  Same as the Windows app (art/edge2.py). */
internal fun DrawScope.drawEdge3(e: Int, t: Float, time: Float, path: Path, pm: PathMeasure, len: Float, radiusPx: Float,
                                 cols0: List<Color>, th: Float, a: Float, change: Float) {
    val cols = if (cols0.isEmpty()) listOf(SKY, ORANGE) else cols0
    val L = Prefs.edgeLen.value
    val W = size.width; val H = size.height
    val inset = th / 2 + 1
    val rad = max(radiusPx, th * 3)
    fun col(f: Float, list: List<Color> = cols): Color {
        if (list.size == 1) return list[0]
        val x = ((f % 1f + 1f) % 1f) * list.size; val i = x.toInt() % list.size
        return lerp(list[i], list[(i + 1) % list.size], x - x.toInt())
    }
    fun seg(from: Float, segLen: Float, c: Color, w: Float = th, alpha: Float = a) {
        val dst = Path(); val s = ((from % len) + len) % len; val e2 = s + segLen.coerceAtMost(len)
        if (e2 <= len) pm.getSegment(s, e2, dst, true) else { pm.getSegment(s, len, dst, true); pm.getSegment(0f, e2 - len, dst, true) }
        drawPath(dst, c.copy(alpha = (alpha * 0.28f).coerceIn(0f, 1f)), style = Stroke(w * 3.2f, cap = StrokeCap.Round))
        drawPath(dst, c.copy(alpha = alpha.coerceIn(0f, 1f)), style = Stroke(w, cap = StrokeCap.Round))
    }
    fun whole(c: Color, alpha: Float = a, w: Float = th) {
        drawPath(path, c.copy(alpha = (alpha * 0.25f).coerceIn(0f, 1f)), style = Stroke(w * 3.5f))
        drawPath(path, c.copy(alpha = alpha.coerceIn(0f, 1f)), style = Stroke(w))
    }
    fun pos(d: Float) = pm.getPosition(((d % len) + len) % len)
    fun cl(x: Float) = x.coerceIn(0f, 1f)
    val lv = levelsAt(time); val av = lv.average().toFloat(); val bass = (lv[0] + lv[1] + lv[2]) / 3f
    val ctr = Offset(W / 2, H / 2)
    fun heart(cx: Float, cy: Float, s: Float) = Path().apply {
        moveTo(cx, cy + s * 0.35f)
        cubicTo(cx - s * 1.1f, cy - s * 0.35f, cx - s * 0.45f, cy - s * 1.05f, cx, cy - s * 0.45f)
        cubicTo(cx + s * 0.45f, cy - s * 1.05f, cx + s * 1.1f, cy - s * 0.35f, cx, cy + s * 0.35f)
    }
    fun wavy(n: Int, jit: (Float) -> Float, shiftX: Float = 1f): Path {
        val p = Path()
        for (k in 0..n) { val d = len * k / n; val q = pos(d); val j = jit(d); if (k == 0) p.moveTo(q.x + j * shiftX, q.y + j) else p.lineTo(q.x + j * shiftX, q.y + j) }
        return p
    }
    when (e) {
        28 -> seg(t * len * 0.2f, len * 0.18f * L, col(0f), th * 0.7f)
        29 -> { val c2 = cols + listOf(Color(0xFFFF5E7E), Color(0xFF7EE3C1)); for (k in 0 until 6) seg(t * len * 0.12f + k * len / 6f, len / 6f * 0.92f, col(k / 6f, c2)) }
        30 -> { val k = 1f - (t * 0.45f) % 1f; val c = col(t * 0.07f); for (i in 0 until 5) drawPath(path, c.copy(alpha = cl(a * k * (0.5f - i * 0.09f))), style = Stroke(th * (1 + i * 2.2f))) }
        31 -> { val r = kotlin.random.Random(31); whole(col(0f), a * 0.12f)
            repeat(110) { k -> val d = r.nextFloat() * len; val tw = max(0f, sin(time * (3 + r.nextFloat() * 5) + k))
                val c = if (k % 3 == 0) Color(0xFFFFE9A8) else col(r.nextFloat()); drawCircle(c.copy(alpha = cl(a * tw)), 0.5f + th * 0.35f * tw, pos(d)) } }
        32 -> { whole(col(0f), a * 0.2f); val r = kotlin.random.Random(32)
            repeat(26) { k -> val d = r.nextFloat() * len; val life = (time * (0.25f + r.nextFloat() * 0.3f) + r.nextFloat()) % 1f; val p = pos(d)
                val q = Offset(p.x + (ctr.x - p.x) * life * 0.12f, p.y + (ctr.y - p.y) * life * 0.12f); val rr = th * (0.8f + life * 2.4f)
                drawCircle(col(k / 26f).copy(alpha = cl(a * (1 - life) * 0.8f)), rr, q, style = Stroke(1.2f))
                drawCircle(Color.White.copy(alpha = cl(a * (1 - life) * 0.6f)), rr * 0.25f, Offset(q.x - rr * 0.35f, q.y - rr * 0.35f)) } }
        33 -> { whole(Color(0xFFFF6F91), a * 0.25f)
            listOf(Offset(rad, rad), Offset(W - rad, rad), Offset(W - rad, H - rad), Offset(rad, H - rad)).forEachIndexed { i, o ->
                for (k in 0 until 3) { val life = (time * 0.4f + k / 3f + i * 0.11f) % 1f; val s = th * (1.2f + life * 1.6f)
                    drawPath(heart(o.x + sin(life * 6 + k) * th * 2, o.y - life * minOf(H, 120f * density) * 0.35f, s), Color(0xFFFF4D6D).copy(alpha = cl(a * (1 - life)))) } } }
        34 -> { val p = pos(t * len * 0.1f); whole(col(0f), a * 0.1f)
            drawCircle(Brush.radialGradient(listOf(col(0f).copy(alpha = cl(a * 0.7f)), Color.Transparent), p, th * 14), th * 14, p)
            seg(t * len * 0.1f - len * 0.04f * L, len * 0.08f * L, Color.White, th) }
        35 -> for (i in 0 until 4) { val ph = (time * 0.6f + i / 4f) % 1f; val ins = ph * minOf(W, H) * 0.12f
            val pth = Path().apply { addRoundRect(RoundRect(inset + ins, inset + ins, W - inset - ins, H - inset - ins, CornerRadius(max(0f, radiusPx - ins)))) }
            drawPath(pth, col(i / 4f).copy(alpha = cl(a * (1 - ph) * (0.6f + av))), style = Stroke(th * (1 - ph * 0.6f))) }
        36 -> { val o = Offset(rad + th * 4, rad + th * 4); val rr = minOf(W, H) * 0.12f + av * th * 3
            rotate(t * 120f, o) { drawCircle(Brush.sweepGradient(listOf(col(0f), Color.Transparent, col(0.5f), Color.Transparent, col(0f)), o), rr, o, alpha = a, style = Stroke(th)) }
            drawCircle(Color.White.copy(alpha = cl(a * 0.7f)), rr, o, style = Stroke(th * 0.3f)); whole(col(0f), a * 0.35f) }
        37 -> for (k in 0 until 40) { val ph = (k / 40f + t * 0.1f) % 1f; drawCircle(col(k / 40f).copy(alpha = cl(a * (0.4f + 0.6f * ph))), th * (0.4f + 0.6f * ph), pos(ph * len)) }
        38 -> { val p = (t * 0.35f) % 2f; var f = if (p < 1f) p else 2f - p; f = f * f * (3 - 2 * f)
            seg(f * len * 0.75f, len * 0.16f * L, col(f)); seg(f * len * 0.75f + len / 2, len * 0.16f * L, col(1 - f)) }
        39 -> { val r = kotlin.random.Random(39); val conf = listOf(Color(0xFFFF5E7E), Color(0xFFFBB040), Color(0xFF48B0C8), Color(0xFF7EE3C1), Color(0xFFB45CFF))
            repeat(70) { k -> val life = if (change < 0f) (time * (0.3f + r.nextFloat() * 0.4f) + r.nextFloat()) % 1f else cl(change * (0.6f + r.nextFloat() * 0.6f))
                val x = r.nextFloat() * W; var y = life * H * 0.25f + r.nextFloat() * th * 4; if (k % 2 == 1) y = H - y; val w = th * (0.6f + r.nextFloat())
                rotate(life * 720f * (if (k % 2 == 1) 1 else -1), Offset(x, y)) { drawRect(conf[k % 5].copy(alpha = cl(a * (1 - life))), Offset(x - w / 2, y - w / 4), Size(w, w / 2)) } }
            whole(col(0f), a * 0.2f) }
        40 -> { whole(Color(0xFF6B4BFF), a * 0.2f); val star = listOf(Color(0xFFE8D9FF), Color(0xFF8C7BFF), Color(0xFF48B0C8))
            for (arm in 0 until 2) for (k in 0 until 30) { val f = k / 30f; val p = pos(t * len * 0.07f + arm * len / 2 - f * len * 0.3f * L); val j = sin(f * 14 + time * 2) * th * 1.5f
                drawCircle(star[k % 3].copy(alpha = cl(a * (1 - f))), th * 0.25f + (1 - f) * th * 0.5f, Offset(p.x + j, p.y - j)) } }
        41 -> for (sd in 0 until 2) { val pth = wavy(160, { d -> sin(d * 0.06f - t * 5 + sd * PI.toFloat()) * th * 1.4f })
            drawPath(pth, col(sd * 0.5f).copy(alpha = cl(a * 0.3f)), style = Stroke(th * 2.4f)); drawPath(pth, col(sd * 0.5f).copy(alpha = a), style = Stroke(th * 0.7f)) }
        42 -> { val ph = (time * 0.35f) % 1f; val hole = Offset(W - rad, H - rad)
            for (k in 0 until 48) { val p = pos(len * k / 48); val f = if (ph < 0.8f) ph * ph else 1 - (ph - 0.8f) / 0.2f
                drawCircle(col(k / 48f).copy(alpha = cl(a * (1 - f * 0.5f))), th * (0.6f - f * 0.3f), Offset(p.x + (hole.x - p.x) * f, p.y + (hole.y - p.y) * f)) }
            drawCircle(Color.Black.copy(alpha = cl(0.8f * a)), th * (1.5f + 3 * ph), hole); drawCircle(Color(0xFFFF9A3C).copy(alpha = cl(a * 0.6f)), th * (1.5f + 3 * ph), hole, style = Stroke(1.5f)) }
        43 -> { whole(Color(0xFF0A84FF), a * 0.2f)
            val pth = wavy(180, { d -> (sin(d * 0.045f - t * 3) * 0.6f + sin(d * 0.11f + t * 2) * 0.4f) * th * (1.2f + bass * 2) }, 0.3f)
            drawPath(pth, Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF0072FF), Color(0xFF7EE3C1)), Offset.Zero, Offset(W, H)), alpha = a, style = Stroke(th))
            drawPath(pth, Color.White.copy(alpha = cl(a * 0.5f)), style = Stroke(th * 0.25f)) }
        44 -> for (k in 0 until 3) { val pth = wavy(140, { d -> sin(d * 0.02f + t * (1.5f + k * 0.4f) + k) * th * (1 + k * 0.5f) })
            drawPath(pth, col(k / 3f + t * 0.05f).copy(alpha = cl(a * (0.55f - k * 0.12f))), style = Stroke(th * (1.6f - k * 0.3f))) }
        45 -> for (k in 0 until 64) { val v = lv[(k * 24 / 64) % lv.size]; val lit = v > ((k % 8) / 8f) * 0.9f
            val c = when { k % 8 < 5 -> Color(0xFF34C759); k % 8 < 7 -> Color(0xFFFFCC00); else -> Color(0xFFFF3B30) }; val p = pos(len * k / 64)
            drawRoundRect(c.copy(alpha = if (lit) a else a * 0.12f), Offset(p.x - th * 0.6f, p.y - th * 0.6f), Size(th * 1.2f, th * 1.2f), CornerRadius(th * 0.3f)) }
        46 -> { whole(Color(0xFFCFE3FF), a * 0.22f); val p = pos(t * len * 0.04f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFF5F8FF).copy(alpha = a), Color(0xFFBFD3FF).copy(alpha = cl(a * 0.3f)), Color.Transparent), p, th * 6), th * 6, p)
            seg(t * len * 0.04f - len * 0.12f * L, len * 0.12f * L, Color(0xFFE6EEFF), th * 0.6f, a * 0.7f) }
        47 -> { val r = kotlin.random.Random(47); repeat(36) { k -> val p = pos(r.nextFloat() * len + sin(time * 0.5f + k) * 30); val off = sin(time * 1.3f + k * 2) * th * 3
                val glow = max(0f, sin(time * (1.5f + r.nextFloat() * 2) + k * 3)); val q = Offset(p.x + off * 0.5f, p.y + off)
                drawCircle(Color(0xFFDDFF55).copy(alpha = cl(a * glow * 0.35f)), th * 1.8f, q); drawCircle(Color(0xFFF4FFB0).copy(alpha = cl(a * glow)), th * 0.45f, q) } }
        48 -> { val neon = listOf(Color(0xFFFF2D9A), Color(0xFF00E5FF), Color(0xFFB45CFF)); whole(neon[time.toInt() % 3], a * 0.15f)
            for (k in 0 until 40) { val x = ((k * 0.618f) % 1f) * W; val y = ((time * (0.5f + (k % 5) * 0.12f) + k * 0.13f) % 1f) * H
                if (y < th * 8 || y > H - th * 8 || x < th * 6 || x > W - th * 6 || k % 4 == 0) drawLine(neon[k % 3].copy(alpha = a), Offset(x, y), Offset(x, y - th * 5), th * 0.5f) } }
        49 -> { whole(Color(0xFF34C759), a * 0.12f); val head = (t * len * 0.18f) % len; val pth = Path()
            for (k in 0..90) { val p = pos(head - len * 0.3f * L * (1 - k / 90f)); val ph = (k / 90f * 6) % 1f
                val spike = (if (ph > 0.42f && ph < 0.47f) 3f else if (ph >= 0.47f && ph < 0.52f) -1.2f else if (ph >= 0.52f && ph < 0.56f) 1f else 0f) * th * (1 + bass)
                val vx = ctr.x - p.x; val vy = ctr.y - p.y; val vl = max(1e-3f, hypot(vx, vy)); val qx = p.x + vx / vl * spike; val qy = p.y + vy / vl * spike
                if (k == 0) pth.moveTo(qx, qy) else pth.lineTo(qx, qy) }
            drawPath(pth, Color(0xFF34C759).copy(alpha = cl(a * 0.3f)), style = Stroke(th * 2.5f)); drawPath(pth, Color(0xFFB8FFB0).copy(alpha = a), style = Stroke(th * 0.6f)) }
        50 -> { drawPath(path, Color.White.copy(alpha = cl(a * 0.18f)), style = Stroke(th * 3))
            drawPath(path, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.05f)), Offset.Zero, Offset(W, H)), alpha = a, style = Stroke(th * 0.6f))
            seg(t * len * 0.06f, len * 0.2f * L, col(0f), th * 1.3f, a * 0.45f) }
        51 -> { whole(Color(0xFFFFB7C5), a * 0.2f); val r = kotlin.random.Random(51)
            repeat(30) { k -> val x = r.nextFloat() * W + sin(time + k) * th * 3; val y = ((time * (0.12f + r.nextFloat() * 0.1f) + r.nextFloat()) % 1f) * H
                if (x < W * 0.15f || x > W * 0.85f || y < H * 0.15f || y > H * 0.85f) { val s = th * (0.8f + r.nextFloat() * 0.6f)
                    rotate(time * 60 + k * 40, Offset(x, y)) { drawOval(Color(0xFFFFC0D0).copy(alpha = cl(a * 0.9f)), Offset(x - s, y - s / 2), Size(s * 2, s)) } } } }
        52 -> { val pl = listOf(Color(0xFF00E5FF), Color(0xFF2979FF), Color(0xFFB388FF))
            for (k in 0 until 3) { val pth = wavy(150, { d -> (sin(d * 0.08f + t * (6 + k)) + sin(d * 0.19f - t * 9)) * th * 0.5f * (1 + av) }, -1f)
                drawPath(pth, pl[k].copy(alpha = cl(a * 0.45f)), style = Stroke(th * (1.5f - k * 0.3f))) }
            drawPath(path, Color.White.copy(alpha = cl(a * 0.5f)), style = Stroke(th * 0.2f)) }
        53 -> { val r = kotlin.random.Random((time * 6).toInt()); val chars = "01アカサタナ"
            val paint = android.graphics.Paint().apply { isAntiAlias = true; textSize = max(18f, th * 2.4f); typeface = android.graphics.Typeface.MONOSPACE; textAlign = android.graphics.Paint.Align.CENTER }
            for (k in 0 until 48) { val p = pos(((k / 48f + t * 0.05f) % 1f) * len); val bright = (k + (time * 8).toInt()) % 6 == 0
                paint.color = Color(0xFF3DFF7A).copy(alpha = cl(a * (if (bright) 1f else 0.35f))).toArgb()
                drawContext.canvas.nativeCanvas.drawText(chars[(r.nextFloat() * 7).toInt().coerceIn(0, 6)].toString(), p.x, p.y + th, paint) } }
        54 -> { val lan = listOf(Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFFFF9500), Color(0xFF34C759), Color(0xFFAF52DE))
            drawPath(path, Color(0xFF6B3E1E).copy(alpha = cl(a * 0.7f)), style = Stroke(th * 0.35f))
            for (k in 0 until 16) { val p = pos(len * k / 16 + sin(time + k) * 3); val s = th * 1.4f
                rotate(sin(time * 1.4f + k) * 6f, p) { val c = lan[k % 5]
                    drawCircle(c.copy(alpha = cl(a * 0.25f)), s * 2.2f, p); drawOval(c.copy(alpha = a), Offset(p.x - s, p.y - s * 1.2f), Size(s * 2, s * 2.4f))
                    drawLine(Color(0xFFFFE08A).copy(alpha = a), Offset(p.x, p.y + s * 1.2f), Offset(p.x, p.y + s * 1.9f), 1.2f) } } }
        55 -> { val s = sin(time * 1.3f); whole(lerp(col(0f), col(0.5f), s * s), a * (0.3f + 0.7f * (0.5f + 0.5f * sin(time * 2.6f))), th * (1 + av)) }
        else -> whole(col(0f))
    }
}
