package com.tomstechsolutions.jukebox.ui

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 0.9.11 – Ánh Sáng Chạy Viền 78–95, from the Muviz-style demo Tom approved on 4–5/12/2026:
 * 9 music waves along the edge, 9 lasers (Tia Laser Quét + 8 new ones) and Dây Đèn Hang Đá (Đêm Thánh Bê-lem).
 * Drawn on the native canvas; glow = a wider see-through stroke under the line. Laser flashes are limited to
 * about 3 a second, and everything is dimmed at night (22:00–6:00).
 */
object EdgeFx6 {
    const val FIRST = 78
    val names = listOf(
        "Mirrored Edge Wave" to "Sóng Viền Phản Chiếu", "Bars On 4 Sides" to "Cột Phổ 4 Cạnh", "Bouncing Dots" to "Chấm Bi Nhảy",
        "4 Glowing Corners" to "4 Góc Bừng Sáng", "Corner Ripples" to "Sóng Tròn Ở Góc", "8-bit Pixel Steps" to "Bậc Thang Pixel 8-bit",
        "Drum Sparks" to "Hạt Bắn Theo Trống", "Beat Rainbow" to "Cầu Vồng Chạy Theo Nhịp", "Laser Sweep" to "Tia Laser Quét",
        "Chasing Lasers" to "Laser Đôi Đuổi Nhau", "Laser Grid" to "Laser Lưới", "Corner Laser Fans" to "Laser Quạt Góc",
        "Green Stage Laser" to "Laser Xanh Sân Khấu", "Crossing Lasers" to "Laser Cắt Chéo", "Shrinking Laser Frames" to "Laser Đồng Tâm",
        "Seven-Colour Laser" to "Laser Bảy Màu", "Vertical Laser Sweep" to "Laser Quét Dọc", "Nativity Fairy Lights" to "Dây Đèn Hang Đá",
    )
    val LAST get() = FIRST + names.size - 1
    fun isLaser(e: Int) = e in 86..94

    val params: Map<Int, List<CoverFx.Param>> = buildMap {
        for (e in 78..85) put(e, listOf(
            CoverFx.Param("bars", "Bars", "Số Cột", 6f, 40f, 16f, 34),
            CoverFx.Param("hgt", "Max Height", "Độ Cao Tối Đa", 0.2f, 2f, 1f),
            CoverFx.Param("mir", "Mirror", "Phản Chiếu", 0f, 1f, 1f, 0)))
        for (e in 86..94) put(e, listOf(
            CoverFx.Param("glow", "Glow", "Toả Sáng", 0f, 1.5f, 0.7f),
            CoverFx.Param("night", "Softer At Night", "Ban Đêm Dịu", 0f, 1f, 1f, 0)))
        put(95, listOf(CoverFx.Param("bulbs", "Bulbs", "Số Bóng Đèn", 12f, 60f, 34f, 48)))
    }
    private fun p(e: Int, k: String) = CoverFx.param(e, k)

    // ---- the rounded edge, walked by distance (same maths as the demo) ----
    private class Edge(W: Float, H: Float, r0: Float, ins: Float) {
        val x0 = ins; val y0 = ins; val x1 = W - ins; val y1 = H - ins; val r = max(2f, r0 - ins)
        private val l1 = x1 - x0 - 2 * r; private val l2 = y1 - y0 - 2 * r; private val a = (PI * r / 2).toFloat()
        val total = 2 * l1 + 2 * l2 + 4 * a
        /** x, y, inward normal x, y */
        fun at(d0: Float, out: FloatArray = FloatArray(4)): FloatArray {
            var d = ((d0 % total) + total) % total
            fun line(x: Float, y: Float, nx: Float, ny: Float): FloatArray { out[0] = x; out[1] = y; out[2] = nx; out[3] = ny; return out }
            fun arc(cx: Float, cy: Float, a0: Double): FloatArray { val g = a0 + d / r; out[0] = cx + cos(g).toFloat() * r; out[1] = cy + sin(g).toFloat() * r; out[2] = -cos(g).toFloat(); out[3] = -sin(g).toFloat(); return out }
            if (d <= l1) return line(x0 + r + d, y0, 0f, 1f); d -= l1
            if (d <= a) return arc(x1 - r, y0 + r, -PI / 2); d -= a
            if (d <= l2) return line(x1, y0 + r + d, -1f, 0f); d -= l2
            if (d <= a) return arc(x1 - r, y1 - r, 0.0); d -= a
            if (d <= l1) return line(x1 - r - d, y1, 0f, -1f); d -= l1
            if (d <= a) return arc(x0 + r, y1 - r, PI / 2); d -= a
            if (d <= l2) return line(x0, y1 - r - d, 1f, 0f); d -= l2
            return arc(x0 + r, y0 + r, PI)
        }
    }

    // ---- state between frames ----
    private var beatCount = 0; private var lastBeatAt = 0L; private var lastFlash = 0L
    private var rainbowPos = 0f; private var crossRot = 0f; private var crossHit = false
    private data class Spark(var x: Float, var y: Float, val vx: Float, val vy: Float, var life: Float, val c: Int)
    private val sparks = ArrayList<Spark>(); private var sparkFired = false
    private val fog = Array(7) { floatArrayOf(Math.random().toFloat(), Math.random().toFloat(), 0.2f + Math.random().toFloat() * 0.35f, Math.random().toFloat() * 6f) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun argb(c: Color, a: Float) = c.copy(alpha = (c.alpha * a).coerceIn(0f, 1f)).toArgb()
    private fun hsl(h: Float, a: Float = 1f): Int { val c = android.graphics.Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, 0.85f, 1f)); return android.graphics.Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), android.graphics.Color.red(c), android.graphics.Color.green(c), android.graphics.Color.blue(c)) }

    fun DrawScope.draw(e: Int, time: Float, speed: Float, radiusPx: Float, cols0: List<Color>, thick: Float, a0: Float) = drawIntoCanvas { cv ->
        val c = cv.nativeCanvas
        val W = size.width; val H = size.height; val sc = W / 220f   // size scale from the screen width
        val cols = cols0.ifEmpty { listOf(SKY, ORANGE) }
        fun col(f: Float): Color { if (cols.size == 1) return cols[0]; val x = ((f % 1f + 1f) % 1f) * cols.size; val i = x.toInt() % cols.size; return lerp(cols[i], cols[(i + 1) % cols.size], x - x.toInt()) }
        val lv = levelsAt(time); val n24 = lv.size
        val bass = (lv[0] + lv[1] + lv[2]) / 3f; val avg = lv.average().toFloat()
        val now = System.currentTimeMillis(); val bAt = Core.beat.longValue
        if (bAt != lastBeatAt) { lastBeatAt = bAt; beatCount++ }
        var beat = exp(-(now - bAt) / 180f).coerceIn(0f, 1f)
        if (!Core.realLevels) { val ph = (time * 2f) % 1f; beat = exp(-ph * 7f); val bc = (time * 2f).toInt(); if (bc != beatCount && ph < 0.05f) beatCount = bc }
        val t = time * speed
        var a = a0
        if (isLaser(e)) {
            if (p(e, "night") >= 0.5f && Charging.night()) a *= 0.5f
            // flash limit: a beat may light the flash only ~3 times a second
            if (beat > 0.6f) { if (now - lastFlash < 330 && now - lastFlash > 60) beat *= 0.35f else if (now - lastFlash >= 330) lastFlash = now }
        }
        val ed = Edge(W, H, radiusPx, 3f * sc)
        val th = thick
        val tmp = FloatArray(4); val tmp2 = FloatArray(4)
        paint.reset(); paint.isAntiAlias = true; paint.strokeCap = Paint.Cap.ROUND
        fun stroke(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, w: Float) { paint.style = Paint.Style.STROKE; paint.shader = null; paint.color = color; paint.strokeWidth = w; c.drawLine(x1, y1, x2, y2, paint) }
        fun glowLine(x1: Float, y1: Float, x2: Float, y2: Float, cc: Color, w: Float, al: Float, glow: Float = 0.7f) {
            if (al <= 0.01f) return
            if (glow > 0f) { stroke(x1, y1, x2, y2, argb(cc, al * 0.22f * glow), w * (2.2f + 2f * glow)) }
            stroke(x1, y1, x2, y2, argb(cc, al), w)
        }
        fun beam(x1: Float, y1: Float, x2: Float, y2: Float, cc: Color, w: Float, al: Float) {
            val g = p(e, "glow"); val aa = (al * a).coerceIn(0f, 1f); if (aa <= 0.01f) return
            if (g > 0f) { stroke(x1, y1, x2, y2, argb(cc, aa * 0.18f), w * (2.4f + 3f * g)); stroke(x1, y1, x2, y2, argb(cc, aa * 0.35f), w * 2.2f) }
            stroke(x1, y1, x2, y2, argb(cc, aa), w)
            stroke(x1, y1, x2, y2, android.graphics.Color.argb((aa * 0.85f * 255).toInt(), 255, 255, 255), max(0.8f, w * 0.3f))
        }
        fun trail(head: Float, len: Float, n: Int, cf: (Float) -> Color, w: Float, al: Float) {
            for (k in 0 until n) { val p1 = ed.at(head - k * len / n, tmp); val p2 = ed.at(head - (k + 1) * len / n, tmp2)
                beam(p1[0], p1[1], p2[0], p2[1], cf(k.toFloat() / n), w * (1 - k.toFloat() / n * 0.6f), al * (1 - k.toFloat() / n)) }
        }
        fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Int, sw: Float) { paint.style = Paint.Style.STROKE; paint.shader = null; paint.color = color; paint.strokeWidth = sw; c.drawRoundRect(RectF(x, y, x + w, y + h), r, r, paint) }
        fun radial(x: Float, y: Float, r: Float, c0: Int, c1: Int) { if (r <= 1f) return; paint.style = Paint.Style.FILL; paint.shader = RadialGradient(x, y, r, c0, c1, Shader.TileMode.CLAMP); c.drawCircle(x, y, r, paint); paint.shader = null }
        val band = { i: Float -> lv[((i.toInt() % n24) + n24) % n24] }
        val bars = p(e, "bars").roundToInt().coerceAtLeast(4)
        val hmax = p(e, "hgt") * 34f * sc
        val mirror = p(e, "mir") >= 0.5f

        when (e) {
            78 -> {   // Sóng Viền Phản Chiếu
                val n = bars * 5; val base = 3 * sc
                for (echo in if (mirror) listOf(false, true) else listOf(false)) {
                    val path = android.graphics.Path()
                    for (i in 0..n) { val q = ed.at(ed.total * i / n, tmp)
                        val v = abs(band(i.toFloat() / n * n24 * 2) * hmax * sin(i * 0.55f + t * 5))
                        val off = if (echo) base + hmax * 1.15f - v * 0.55f else base + v
                        val px = q[0] + q[2] * off; val py = q[1] + q[3] * off
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py) }
                    path.close()
                    paint.style = Paint.Style.STROKE; paint.strokeJoin = Paint.Join.ROUND
                    val al = a * if (echo) 0.45f else 1f
                    paint.shader = LinearGradient(0f, 0f, W, H, intArrayOf(argb(col(t * .05f), al), argb(col(t * .05f + .33f), al), argb(col(t * .05f + .66f), al)), null, Shader.TileMode.CLAMP)
                    paint.strokeWidth = th * (if (echo) 0.6f else 1f) * 3f; paint.alpha = (al * 60).toInt(); c.drawPath(path, paint)
                    paint.strokeWidth = th * if (echo) 0.6f else 1f; paint.alpha = (al * 255).toInt(); c.drawPath(path, paint); paint.shader = null
                }
            }
            79 -> {   // Cột Phổ 4 Cạnh
                val n = bars * 2; paint.strokeCap = Paint.Cap.BUTT
                for (i in 0 until n) { val q = ed.at(ed.total * (i + .5f) / n, tmp)
                    val v = band((i * n24 / n.toFloat() * 2) % n24) * hmax + 2 * sc; val w = max(2f, ed.total / n * .55f)
                    stroke(q[0], q[1], q[0] + q[2] * v, q[1] + q[3] * v, argb(col(i.toFloat() / n), a), w)
                    if (mirror) stroke(q[0] + q[2] * v, q[1] + q[3] * v, q[0] + q[2] * v * 1.35f, q[1] + q[3] * v * 1.35f, argb(col(i.toFloat() / n), a * .35f), w) }
                paint.strokeCap = Paint.Cap.ROUND
            }
            80 -> {   // Chấm Bi Nhảy
                val n = bars * 2; paint.style = Paint.Style.FILL
                for (i in 0 until n) { val q = ed.at(ed.total * i / n + t * 15 * sc, tmp); val v = band(i.toFloat()); val off = v * hmax * .7f; val cc = col(i.toFloat() / n)
                    paint.color = argb(cc, a * .25f); c.drawCircle(q[0] + q[2] * off, q[1] + q[3] * off, (1.4f + v * 3.2f) * sc * 2.2f, paint)
                    paint.color = argb(cc, a); c.drawCircle(q[0] + q[2] * off, q[1] + q[3] * off, (1.4f + v * 3.2f) * sc, paint)
                    if (mirror) { paint.color = argb(cc, a * .3f); c.drawCircle(q[0] + q[2] * off * 1.8f, q[1] + q[3] * off * 1.8f, (0.8f + v * 2f) * sc, paint) } }
            }
            81 -> {   // 4 Góc Bừng Sáng
                val cs = listOf(ed.x0 to ed.y0, ed.x1 to ed.y0, ed.x1 to ed.y1, ed.x0 to ed.y1)
                val vals = floatArrayOf(bass, (lv[8] + lv[9]) / 2, (lv[15] + lv[16]) / 2, (lv[21] + lv[22]) / 2)
                cs.forEachIndexed { k, (x, y) -> val v = vals[k]; val rad = (40 + v * 90) * sc * (hmax / (34 * sc))
                    radial(x, y, rad, argb(col(k / 4f), a * (.85f * v + .1f)), argb(col(k / 4f), 0f)) }
                rrect(ed.x0, ed.y0, ed.x1 - ed.x0, ed.y1 - ed.y0, ed.r, argb(col(t * .05f), a * .5f), th * .5f)
            }
            82 -> {   // Sóng Tròn Ở Góc
                val cs = listOf(ed.x0 to ed.y0, ed.x1 to ed.y0, ed.x1 to ed.y1, ed.x0 to ed.y1); val bt = t * 2
                paint.style = Paint.Style.STROKE
                for (k in 0 until 4) for (j in 0 until 3) { val life = (bt + j / 3f + k * .25f) % 1f; val rad = life * (H * .35f) * (hmax / (34 * sc) * .6f + .4f)
                    paint.color = argb(col(k / 4f + j * .1f), a * (1 - life) * (.4f + bass * .6f)); paint.strokeWidth = th * (1 - life) * 1.4f + .5f
                    c.drawCircle(cs[k].first, cs[k].second, rad, paint) }
            }
            83 -> {   // Bậc Thang Pixel 8-bit
                val n = (bars * 1.1f).roundToInt(); val blk = max(4 * sc, ed.total / n * .8f); paint.style = Paint.Style.FILL
                for (i in 0 until n) { val q = ed.at(ed.total * (i + .5f) / n, tmp); val steps = (band(i.toFloat()) * hmax / blk * 1.2f).roundToInt() + 1
                    for (s in 0 until steps) { paint.color = if (s >= steps - 1 && steps > 2) argb(Color.White, a) else argb(col(s / 6f + i.toFloat() / n * .3f), a)
                        val cx = q[0] + q[2] * s * blk * 1.1f; val cy = q[1] + q[3] * s * blk * 1.1f
                        c.drawRect((cx - blk / 2).roundToInt().toFloat(), (cy - blk / 2).roundToInt().toFloat(), (cx - blk / 2).roundToInt() + (blk * .86f).roundToInt().toFloat(), (cy - blk / 2).roundToInt() + (blk * .86f).roundToInt().toFloat(), paint) } }
            }
            84 -> {   // Hạt Bắn Theo Trống
                if (beat > .9f && !sparkFired) { sparkFired = true
                    repeat(bars) { val q = ed.at((Math.random() * ed.total).toFloat(), tmp); val sp = (1 + Math.random().toFloat() * 2) * sc * (hmax / (34 * sc) + .3f) * 1.6f
                        sparks += Spark(q[0], q[1], q[2] * sp + (Math.random().toFloat() - .5f) * sc, q[3] * sp + (Math.random().toFloat() - .5f) * sc, 1f, argb(col(Math.random().toFloat()), 1f)) } }
                if (beat < .5f) sparkFired = false
                sparks.removeAll { it.life <= 0f }; if (sparks.size > 300) sparks.subList(0, sparks.size - 300).clear()
                paint.style = Paint.Style.FILL
                for (s in sparks) { s.x += s.vx; s.y += s.vy; s.life -= .018f; paint.color = s.c; paint.alpha = (max(0f, s.life) * a * 255).toInt(); c.drawCircle(s.x, s.y, 2 * sc, paint) }
                rrect(ed.x0, ed.y0, ed.x1 - ed.x0, ed.y1 - ed.y0, ed.r, argb(col(t * .05f), a * (.25f + beat * .6f)), th * (.6f + beat))
            }
            85 -> {   // Cầu Vồng Chạy Theo Nhịp
                rainbowPos += 0.002f + avg * avg * .03f; val n = 160; paint.strokeCap = Paint.Cap.BUTT
                for (i in 0 until n) { val p1 = ed.at(ed.total * i / n, tmp); val p2 = ed.at(ed.total * (i + 1) / n, tmp2)
                    stroke(p1[0], p1[1], p2[0], p2[1], hsl((i.toFloat() / n + rainbowPos) * 360f, a), th * (1 + avg * 1.6f)) }
                paint.strokeCap = Paint.Cap.ROUND
            }
            86 -> {   // Tia Laser Quét
                val head = (t * .35f % 1f) * ed.total; trail(head, 70 * sc, 18, { col(0f) }, th * 1.3f, 1f)
                if (beat > .25f) { val yy = ((beatCount % 4) / 4f + .12f) * H; beam(ed.x0, yy, ed.x1, yy, col(0f), th * .6f, beat) }
            }
            87 -> {   // Laser Đôi Đuổi Nhau
                val pp = t * .22f % 1f; val h1 = pp * ed.total; val h2 = (1 - pp) * ed.total
                val cA = col(0f); val cB = if (cols.size > 1) col(.5f) else Color(0xFF2BFF6A)
                trail(h1, 80 * sc, 20, { cA }, th * 1.2f, 1f); trail(h2, -80 * sc, 20, { cB }, th * 1.2f, 1f)
                val d = min(abs(pp - .5f), min(pp, 1 - pp))
                if (d < .03f || beat > .85f) { val q = ed.at(h1, tmp); radial(q[0], q[1], (10 + beat * 16) * sc, android.graphics.Color.argb((242 * a).toInt(), 255, 255, 255), 0) }
            }
            88 -> {   // Laser Lưới
                val horiz = beatCount % 2 == 0; val n = 7; val ph = (t * .6f) % 1f
                for ((hz, al) in listOf(horiz to beat * .9f + .1f, !horiz to (1 - beat) * .25f)) for (k in 0 until n) {
                    val f = (((k + .5f + ph * (if (hz) 1 else -1)) / n) % 1f + 1f) % 1f
                    if (hz) { val y = ed.y0 + f * (ed.y1 - ed.y0); beam(ed.x0, y, ed.x1, y, col(k.toFloat() / n), th * .6f, al) }
                    else { val x = ed.x0 + f * (ed.x1 - ed.x0); beam(x, ed.y0, x, ed.y1, col(k.toFloat() / n + .3f), th * .6f, al) } }
            }
            89 -> {   // Laser Quạt Góc
                val cs = listOf(Triple(ed.x0, ed.y0, .25f), Triple(ed.x1, ed.y0, .75f), Triple(ed.x1, ed.y1, 1.25f), Triple(ed.x0, ed.y1, 1.75f))
                val L = hypot(W, H) * .7f; val spread = (.25f + bass * .9f) * PI.toFloat() / 4
                cs.forEachIndexed { k, (x, y, base) -> val mid = base * PI.toFloat() + sin(t * 1.3f + k) * .25f
                    for (b in 0 until 5) { val ang = mid + (b - 2) / 2f * spread; beam(x, y, x + cos(ang) * L, y + sin(ang) * L, col(k / 4f + b * .05f), th * .55f, .55f + beat * .45f) } }
            }
            90 -> {   // Laser Xanh Sân Khấu
                for (f in fog) { val x = (((f[0] + t * .015f * (1 + f[3] % 1)) % 1.4f) - .2f) * W; val y = (.35f + f[1] * .6f) * H; val r = f[2] * W
                    radial(x, y, r, android.graphics.Color.argb((26 * a).toInt(), 160, 255, 190), 0) }
                val sx = W / 2; val sy = ed.y1; val green = if (Prefs.edgeColour.value == "cover") Color(0xFF2BFF6A) else col(0f)
                for (b in 0 until 6) { val ang = -PI.toFloat() / 2 + (b - 2.5f) * .16f + sin(t * .9f + b) * .12f; val L = H * 1.1f
                    val x2 = sx + cos(ang) * L; val y2 = sy + sin(ang) * L
                    paint.style = Paint.Style.FILL; paint.shader = LinearGradient(sx, sy, x2, y2, argb(green, a * (.12f + bass * .12f)), 0, Shader.TileMode.CLAMP)
                    c.drawPath(android.graphics.Path().apply { moveTo(sx, sy); lineTo(x2 - 10 * sc, y2); lineTo(x2 + 10 * sc, y2); close() }, paint); paint.shader = null
                    beam(sx, sy, x2, y2, green, th * .45f, .6f + beat * .4f) }
            }
            91 -> {   // Laser Cắt Chéo
                if (beat > .9f && !crossHit) crossRot += .18f; crossHit = beat > .9f
                val R = hypot(W, H) / 2; val sweep = sin(t * 1.1f) * .25f; val cx = W / 2; val cy = H / 2
                for (k in 0..1) { val ang = (if (k == 1) 1 else -1) * atan2(H, W) + crossRot + sweep * (if (k == 1) 1 else -1)
                    beam(cx - cos(ang) * R, cy - sin(ang) * R, cx + cos(ang) * R, cy + sin(ang) * R, col(k * .5f), th * .8f, .7f + beat * .3f) }
                radial(cx, cy, 20 * sc, android.graphics.Color.argb(((.3f + beat * .5f) * a * 255).toInt(), 255, 255, 255), 0)
            }
            92 -> {   // Laser Đồng Tâm
                val cx = W / 2; val cy = H / 2
                for (k in 0 until 4) { val f = (t * .5f + k / 4f) % 1f; val s = 1 - f * .85f
                    val w = (ed.x1 - ed.x0) * s; val h = (ed.y1 - ed.y0) * s; val al = a * (1 - f) * (.6f + bass * .4f); val cc = col(k / 4f + f * .2f)
                    val g = p(e, "glow"); if (g > 0f) rrect(cx - w / 2, cy - h / 2, w, h, max(2f, ed.r * s), argb(cc, al * .25f), th * (1 - f * .5f) * (2f + 2f * g))
                    rrect(cx - w / 2, cy - h / 2, w, h, max(2f, ed.r * s), argb(cc, al), th * (1 - f * .5f)) }
            }
            93 -> {   // Laser Bảy Màu
                val head = (t * .3f % 1f) * ed.total; val base = beatCount * .13f
                trail(head, 160 * sc, 30, { f -> Color(hsl(((base + f * .9f) % 1f) * 360f)) }, th * 1.3f, 1f)
            }
            94 -> {   // Laser Quét Dọc
                for (k in 5 downTo 0) { val xx = ed.x0 + (.5f + .5f * sin(t * 1.6f - k * .06f)) * (ed.x1 - ed.x0)
                    beam(xx, ed.y0, xx, ed.y1, col(0f), th * (if (k > 0) .5f else .9f), if (k > 0) .15f * (6 - k) / 6 else .7f + beat * .3f) }
            }
            95 -> {   // Dây Đèn Hang Đá: warm bulbs along the edge, lit by the music, a star at the top centre
                val n = p(95, "bulbs").roundToInt(); val head = time * 40 * sc
                paint.style = Paint.Style.STROKE; paint.color = android.graphics.Color.argb((217 * a).toInt(), 70, 48, 26); paint.strokeWidth = 1 * sc
                c.drawRoundRect(RectF(ed.x0, ed.y0, ed.x1, ed.y1), ed.r, ed.r, paint)
                paint.style = Paint.Style.FILL
                for (k in 0 until n) { val q = ed.at(k.toFloat() / n * ed.total + head, tmp); val v = lv[k % n24]; val al = .3f + v * .7f
                    val bx = q[0] + q[2] * 3 * sc; val by = q[1] + q[3] * 3 * sc
                    radial(bx, by, 9 * sc, android.graphics.Color.argb((166 * al * a).toInt(), 255, 210, 110), 0)
                    paint.style = Paint.Style.FILL; paint.color = android.graphics.Color.argb(((.5f + al * .5f) * a * 255).toInt(), 255, (228 + v * 27).toInt().coerceAtMost(255), (160 + v * 80).toInt().coerceAtMost(255))
                    c.drawCircle(bx, by, 2 * sc, paint) }
                star(c, W / 2, 7 * sc, 9 * sc, (.75f + bass * .5f) * a)
            }
        }
    }

    /** The 8-pointed Bethlehem star with a soft halo. */
    fun star(c: android.graphics.Canvas, x: Float, y: Float, r: Float, a: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(x, y, r * 3, intArrayOf(android.graphics.Color.argb((191 * a.coerceIn(0f, 1f)).toInt(), 255, 240, 190), android.graphics.Color.argb((71 * a.coerceIn(0f, 1f)).toInt(), 255, 214, 120), 0), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r * 3, p); p.shader = null
        p.color = android.graphics.Color.argb((min(1f, a + .2f) * 255).toInt(), 255, 250, 225)
        c.save(); c.translate(x, y)
        for (k in 0 until 8) { val L = if (k % 2 == 1) r * .55f else if (k == 4) r * 1.9f else r
            c.rotate(45f); c.drawPath(android.graphics.Path().apply { moveTo(0f, -L); lineTo(r * .09f, 0f); lineTo(-r * .09f, 0f); close() }, p) }
        c.restore()
    }
}
