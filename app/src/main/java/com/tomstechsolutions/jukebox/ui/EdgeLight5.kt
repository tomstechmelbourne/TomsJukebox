package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Ánh Sáng Chạy Viền 66–77 (0.9.10), made for the Galaxy Z Fold8 cover screen (5.5", 10:16, camera hole at the top centre)
 * but they run on any screen: Tiến Độ Bài, Sóng Từ Camera, Cột EQ Hai Bên, Vòng Tai Nghe, Mưa Nốt Nhạc, Đèn Hậu Xe,
 * Nhịp Đôi, Đĩa Than Viền, Sóng Âm Thanh Mỏng, Báo Bài Mới, Đèn LED Ampli Dọc, Hơi Thở Ảnh Bìa.
 */
object CoverFx {
    val FIRST = 66
    val names = listOf(
        "Song Progress" to "Tiến Độ Bài", "Camera Ripples" to "Sóng Từ Camera", "EQ Bars Both Sides" to "Cột EQ Hai Bên",
        "Headphone Arc" to "Vòng Tai Nghe", "Falling Notes" to "Mưa Nốt Nhạc", "Tail Lights" to "Đèn Hậu Xe",
        "Double Pulse" to "Nhịp Đôi", "Vinyl Rim" to "Đĩa Than Viền", "Thin Sound Wave" to "Sóng Âm Thanh Mỏng",
        "New Song Alert" to "Báo Bài Mới", "Vertical Amp LEDs" to "Đèn LED Ampli Dọc", "Breathing Cover" to "Hơi Thở Ảnh Bìa",
    )

    /** One setting that only one effect has. */
    data class Param(val key: String, val en: String, val vi: String, val min: Float, val max: Float, val def: Float, val steps: Int = 0)
    val params: Map<Int, List<Param>> = mapOf(
        66 to listOf(Param("dir", "Direction (0 = clockwise, 1 = both sides)", "Chiều Chạy (0 = theo chiều kim, 1 = hai bên)", 0f, 1f, 1f, 0),
                     Param("dot", "Head Dot", "Chấm Đầu", 0f, 1f, 1f, 0)),
        67 to listOf(Param("rings", "Ripples", "Số Vòng Sóng", 1f, 6f, 3f, 4), Param("cam", "Camera Height", "Độ Cao Camera", 0f, 0.1f, 0.035f)),
        68 to listOf(Param("bars", "Bars Per Side", "Số Cột Mỗi Bên", 6f, 32f, 16f, 25), Param("len", "Bar Length", "Độ Dài Cột", 0.3f, 2f, 1f)),
        69 to listOf(Param("arc", "Arc Height", "Độ Cao Vòng", 0.05f, 0.3f, 0.12f), Param("cups", "Ear Cup Size", "Cỡ Tai Nghe", 0.5f, 2f, 1f)),
        70 to listOf(Param("notes", "Notes", "Số Nốt", 4f, 30f, 12f, 25), Param("size", "Note Size", "Cỡ Nốt", 0.5f, 2.5f, 1f)),
        71 to listOf(Param("segs", "Light Segments", "Số Đèn", 3f, 12f, 6f, 8), Param("red", "Red (0) / Amber (1)", "Đỏ (0) / Vàng Cam (1)", 0f, 1f, 0f, 0)),
        72 to listOf(Param("gap", "Pulse Length", "Độ Dài Nhịp", 0.05f, 0.4f, 0.15f)),
        73 to listOf(Param("grooves", "Grooves", "Số Rãnh", 8f, 60f, 30f), Param("disc", "Show The Record", "Hiện Đĩa Than", 0f, 1f, 1f, 0)),
        74 to listOf(Param("amp", "Wave Height", "Độ Cao Sóng", 0.3f, 3f, 1f), Param("points", "Detail", "Độ Chi Tiết", 40f, 240f, 120f)),
        75 to listOf(Param("hold", "Seconds To Show", "Số Giây Hiện", 1f, 8f, 3f, 6), Param("idle", "Glow Between Songs", "Sáng Nhẹ Giữa Bài", 0f, 1f, 1f, 0)),
        76 to listOf(Param("leds", "LEDs Per Side", "Số Đèn LED Mỗi Bên", 8f, 40f, 20f, 31), Param("peak", "Peak Hold", "Giữ Đỉnh", 0f, 1f, 1f, 0)),
        77 to listOf(Param("slow", "Breathing Speed", "Tốc Độ Thở", 0.2f, 2f, 0.6f)),
    )

    fun param(effect: Int, key: String): Float {
        val p = params[effect]?.firstOrNull { it.key == key } ?: return 0f
        val raw = Prefs.coverEdgeParams.value.split(';').firstOrNull { it.startsWith("$effect.$key=") }?.substringAfter('=')?.toFloatOrNull()
        return (raw ?: p.def).coerceIn(p.min, p.max)
    }
    fun setParam(effect: Int, key: String, v: Float) {
        val k = "$effect.$key="
        Prefs.coverEdgeParams.value = (Prefs.coverEdgeParams.value.split(';').filter { it.isNotBlank() && !it.startsWith(k) } + "$k$v").joinToString(";")
    }
    fun resetParams(effect: Int) { Prefs.coverEdgeParams.value = Prefs.coverEdgeParams.value.split(';').filter { it.isNotBlank() && !it.startsWith("$effect.") }.joinToString(";") }

    // peak-hold memory for the LED meters
    private val peaks = FloatArray(24); private var peakT = 0f
    private var lastSong = ""; private var songAt = -99f

    private fun col(cols: List<Color>, f: Float): Color {
        if (cols.size == 1) return cols[0]
        val x = ((f % 1f + 1f) % 1f) * cols.size; val i = x.toInt() % cols.size
        return lerp(cols[i], cols[(i + 1) % cols.size], x - x.toInt())
    }

    internal fun DrawScope.draw(e: Int, t: Float, time: Float, path: Path, pm: PathMeasure, len: Float, radiusPx: Float, cols0: List<Color>, th: Float, a: Float, change: Float) {
        val cols = cols0.ifEmpty { listOf(SKY, ORANGE) }
        val W = size.width; val H = size.height
        val sens = Prefs.coverEdgeSens.value
        val lv = levelsAt(time).let { l -> FloatArray(l.size) { (l[it] * sens).coerceIn(0f, 1.2f) } }
        val avg = lv.average().toFloat(); val bass = (lv[0] + lv[1] + lv[2]) / 3f
        fun pos(d: Float) = pm.getPosition(((d % len) + len) % len)
        fun seg(from: Float, segLen: Float, c: Color, w: Float = th, alpha: Float = a) {
            if (segLen <= 0f) return
            val dst = Path(); val s = ((from % len) + len) % len; val e2 = s + segLen.coerceAtMost(len)
            if (e2 <= len) pm.getSegment(s, e2, dst, true) else { pm.getSegment(s, len, dst, true); pm.getSegment(0f, e2 - len, dst, true) }
            drawPath(dst, c.copy(alpha = (alpha * 0.28f).coerceIn(0f, 1f)), style = Stroke(w * 3.2f, cap = StrokeCap.Round))
            drawPath(dst, c.copy(alpha = alpha.coerceIn(0f, 1f)), style = Stroke(w, cap = StrokeCap.Round))
        }
        fun whole(c: Color, alpha: Float = a, w: Float = th) {
            drawPath(path, c.copy(alpha = (alpha * 0.25f).coerceIn(0f, 1f)), style = Stroke(w * 3.5f))
            drawPath(path, c.copy(alpha = alpha.coerceIn(0f, 1f)), style = Stroke(w))
        }
        // the path starts at the top-left corner going clockwise; top centre is about len * (W/2) / perimeter
        val topMid = (W / 2 - radiusPx).coerceAtLeast(0f)
        when (e) {
            66 -> {                                                                                   // Tiến Độ Bài
                val dur = Core.duration.longValue; val p = if (dur > 0) (Core.position.longValue.toFloat() / dur).coerceIn(0f, 1f) else 0f
                whole(col(cols, 0.5f), a * 0.12f)
                if (param(66, "dir") >= 0.5f) {
                    seg(topMid, len * p / 2, col(cols, 0f)); seg(topMid - len * p / 2, len * p / 2, col(cols, 0.5f))
                    if (param(66, "dot") >= 0.5f) { drawCircle(Color.White.copy(alpha = a), th * 1.2f, pos(topMid + len * p / 2)); drawCircle(Color.White.copy(alpha = a), th * 1.2f, pos(topMid - len * p / 2)) }
                } else {
                    seg(topMid, len * p, col(cols, 0f))
                    if (param(66, "dot") >= 0.5f) drawCircle(Color.White.copy(alpha = a), th * 1.2f, pos(topMid + len * p))
                }
            }
            67 -> {                                                                                   // Sóng Từ Camera
                val cam = Offset(W / 2, H * param(67, "cam") + th)
                val rings = param(67, "rings").toInt().coerceAtLeast(1); val maxR = hypot(W, H)
                drawCircle(col(cols, 0f).copy(alpha = a), th * (1.4f + bass * 1.5f), cam, style = Stroke(th * 0.6f))
                val n = 220
                for (k in 0 until rings) {
                    val r = ((t * 0.18f + k.toFloat() / rings) % 1f) * maxR * 0.9f
                    val fade = (1f - r / (maxR * 0.9f)).coerceIn(0f, 1f)
                    if (r < maxR * 0.25f) drawCircle(col(cols, k.toFloat() / rings).copy(alpha = a * fade * 0.35f), r, cam, style = Stroke(th * 0.4f))
                    for (i in 0 until n) { val q = pos(len * i / n); val d = abs(hypot(q.x - cam.x, q.y - cam.y) - r)
                        if (d < th * 6) drawCircle(col(cols, k.toFloat() / rings).copy(alpha = a * fade * (1f - d / (th * 6))), th * (0.7f + avg), q) }
                }
            }
            68 -> {                                                                                   // Cột EQ Hai Bên
                val n = param(68, "bars").toInt(); val gap = (H - 2 * radiusPx) / n; val L = param(68, "len") * W * 0.18f
                for (i in 0 until n) { val y = radiusPx + gap * (i + 0.5f); val v = lv[(i * lv.size / n) % lv.size] * L
                    val c = col(cols, i.toFloat() / n)
                    drawLine(c.copy(alpha = a), Offset(th, y), Offset(th + v, y), gap * 0.55f, StrokeCap.Round)
                    drawLine(c.copy(alpha = a), Offset(W - th, y), Offset(W - th - v, y), gap * 0.55f, StrokeCap.Round) }
                whole(col(cols, 0f), a * 0.15f, th * 0.5f)
            }
            69 -> {                                                                                   // Vòng Tai Nghe
                val ah = H * param(69, "arc"); val cup = param(69, "cups"); val p = Path()
                p.moveTo(th, H * 0.45f); p.lineTo(th, ah + radiusPx); p.cubicTo(th, -ah * 0.2f, W - th, -ah * 0.2f, W - th, ah + radiusPx); p.lineTo(W - th, H * 0.45f)
                val c0 = col(cols, t * 0.05f)
                drawPath(p, c0.copy(alpha = a * 0.3f), style = Stroke(th * 3.5f, cap = StrokeCap.Round)); drawPath(p, c0.copy(alpha = a), style = Stroke(th, cap = StrokeCap.Round))
                val ch = H * 0.16f * cup; val cw = W * 0.05f * cup * (1f + bass * 0.6f)
                for (side in 0..1) { val x = if (side == 0) 0f else W - cw
                    drawRoundRect(col(cols, 0.5f).copy(alpha = a * (0.5f + bass * 0.5f)), Offset(x, H * 0.45f), Size(cw, ch), CornerRadius(cw / 2))
                    drawRoundRect(Color.White.copy(alpha = a * 0.5f), Offset(x, H * 0.45f), Size(cw, ch), CornerRadius(cw / 2), style = Stroke(th * 0.4f)) }
            }
            70 -> {                                                                                   // Mưa Nốt Nhạc
                val n = param(70, "notes").toInt(); val sz = th * 2.2f * param(70, "size")
                whole(col(cols, 0f), a * 0.12f, th * 0.5f)
                val r = kotlin.random.Random(70)
                for (k in 0 until n) {
                    val left = k % 2 == 0; val x = if (left) th * 2 + r.nextFloat() * W * 0.06f else W - th * 2 - r.nextFloat() * W * 0.06f
                    val sp = 0.08f + r.nextFloat() * 0.1f; val y = ((t * sp + r.nextFloat()) % 1f) * (H + sz * 4) - sz * 2
                    val c = col(cols, k.toFloat() / n).copy(alpha = a * (0.6f + avg * 0.6f).coerceAtMost(1f))
                    drawCircle(c, sz * 0.5f, Offset(x, y)); drawLine(c, Offset(x + sz * 0.45f, y), Offset(x + sz * 0.45f, y - sz * 1.8f), sz * 0.16f)
                    drawLine(c, Offset(x + sz * 0.45f, y - sz * 1.8f), Offset(x + sz * 1.1f, y - sz * 1.3f), sz * 0.16f)
                }
            }
            71 -> {                                                                                   // Đèn Hậu Xe
                val segs = param(71, "segs").toInt(); val base = if (param(71, "red") >= 0.5f) Color(0xFFFF9F0A) else Color(0xFFFF2A1A)
                val sweep = ((t * 0.5f) % 1.4f); val bw = W * 0.4f / segs; val y = H - th * 2.2f
                for (i in 0 until segs) { val on = i.toFloat() / segs < sweep; val glow = (if (on) 1f else 0.18f) * (0.6f + bass * 0.6f)
                    val xl = th + i * bw * 1.1f; val xr = W - th - (i + 1) * bw * 1.1f + bw * 0.1f
                    drawRoundRect(base.copy(alpha = (a * glow).coerceIn(0f, 1f)), Offset(xl, y - th), Size(bw, th * 2.2f), CornerRadius(th))
                    drawRoundRect(base.copy(alpha = (a * glow).coerceIn(0f, 1f)), Offset(xr, y - th), Size(bw, th * 2.2f), CornerRadius(th)) }
                drawRoundRect(base.copy(alpha = a * 0.25f), Offset(radiusPx, H - th * 5), Size(W - 2 * radiusPx, th * 0.5f), CornerRadius(th))
                whole(base, a * (0.1f + bass * 0.3f), th * 0.6f)
            }
            72 -> {                                                                                   // Nhịp Đôi
                val p = (t * 0.35f) % 1f; val sl = len * param(72, "gap")
                seg(topMid + p * len / 2 - sl, sl, col(cols, 0f), th * (1f + bass)); seg(topMid - p * len / 2, sl, col(cols, 0.5f), th * (1f + bass))
                if (p > 0.93f) whole(col(cols, 0.25f), a * (1f - (1f - p) / 0.07f) * 0.8f)
            }
            73 -> {                                                                                   // Đĩa Than Viền
                val g = param(73, "grooves").toInt(); val gl = len / g
                for (i in 0 until g) seg(i * gl + t * len * 0.04f, gl * 0.55f, if (i % 5 == 0) col(cols, 0f) else Color(0xFF3A3A3A), th * 0.9f, a * if (i % 5 == 0) 1f else 0.8f)
                if (param(73, "disc") >= 0.5f) { val r = min(W, H) * 0.09f; val c = Offset(W - r - th * 3, H - r - th * 3)
                    drawCircle(Color(0xFF111111).copy(alpha = a), r, c); for (k in 1..4) drawCircle(Color(0xFF333333).copy(alpha = a), r * (0.45f + k * 0.12f), c, style = Stroke(1f))
                    drawCircle(col(cols, 0f).copy(alpha = a), r * 0.32f, c)
                    rotate(t * 120f, c) { drawLine(Color.White.copy(alpha = a * 0.6f), Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y - r * 0.4f), 1.5f) }
                    drawCircle(Color.White.copy(alpha = a), r * 0.05f, c) }
            }
            74 -> {                                                                                   // Sóng Âm Thanh Mỏng
                val n = param(74, "points").toInt(); val amp = param(74, "amp"); val p = Path()
                for (i in 0..n) { val d = len * i / n; val q = pos(d); val q2 = pos(d + 1f)
                    var nx = -(q2.y - q.y); var ny = q2.x - q.x; val l = hypot(nx, ny).coerceAtLeast(0.001f); nx /= l; ny /= l
                    val v = lv[i % lv.size] * th * 3f * amp * sin(i * 0.9f + t * 6f)
                    if (i == 0) p.moveTo(q.x + nx * v, q.y + ny * v) else p.lineTo(q.x + nx * v, q.y + ny * v) }
                drawPath(p, col(cols, t * 0.05f).copy(alpha = a * 0.3f), style = Stroke(th * 1.6f)); drawPath(p, col(cols, t * 0.05f).copy(alpha = a), style = Stroke(max(1.2f, th * 0.35f)))
            }
            75 -> {                                                                                   // Báo Bài Mới
                val song = Core.uri.value; if (song != lastSong) { lastSong = song; songAt = time }
                val since = if (change >= 0f) change else time - songAt; val hold = param(75, "hold")
                if (since < hold + 1f) {
                    val fill = (since / 0.8f).coerceIn(0f, 1f); val fade = if (since > hold) (1f - (since - hold)).coerceIn(0f, 1f) else 1f
                    seg(topMid, len * fill / 2, col(cols, 0f), th * 1.3f, a * fade); seg(topMid - len * fill / 2, len * fill / 2, col(cols, 0.5f), th * 1.3f, a * fade)
                    if (fill >= 1f) whole(col(cols, 0.25f), a * fade * 0.5f * (0.6f + 0.4f * sin(time * 8f)))
                } else if (param(75, "idle") >= 0.5f) whole(col(cols, 0f), a * 0.12f, th * 0.5f)
            }
            76 -> {                                                                                   // Đèn LED Ampli Dọc
                val n = param(76, "leds").toInt(); val gap = (H - 2 * radiusPx) / n; val w = W * 0.022f + th
                if (time - peakT > 0.05f) { peakT = time; for (i in peaks.indices) peaks[i] = max(lv[i % lv.size], peaks[i] - 0.02f) }
                for (side in 0..1) { val lvl = if (side == 0) (lv[0] + lv[2] + lv[4]) / 3f else (lv[1] + lv[3] + lv[5]) / 3f
                    val on = (lvl * n).toInt(); val pk = ((if (side == 0) peaks[0] else peaks[1]) * n).toInt().coerceAtMost(n - 1)
                    val x = if (side == 0) th else W - th - w
                    for (i in 0 until n) { val y = H - radiusPx - gap * (i + 1); val f = i.toFloat() / n
                        val c = if (f > 0.85f) Color(0xFFFF3B30) else if (f > 0.65f) Color(0xFFFFCC00) else Color(0xFF34C759)
                        val lit = i < on || (param(76, "peak") >= 0.5f && i == pk)
                        drawRoundRect(c.copy(alpha = if (lit) a else a * 0.12f), Offset(x, y + gap * 0.15f), Size(w, gap * 0.7f), CornerRadius(gap * 0.2f)) } }
            }
            else -> {                                                                                 // 77 Hơi Thở Ảnh Bìa
                val b = 0.5f + 0.5f * sin(time * param(77, "slow") * 2f)
                val pal = Core.palette.value.map { Color(it) }.ifEmpty { cols }
                val c = col(pal, time * 0.03f)
                drawPath(path, c.copy(alpha = a * 0.15f * b), style = Stroke(th * 6f))
                whole(c, a * (0.25f + 0.75f * b), th * (0.8f + 0.5f * b))
            }
        }
    }
}

/** Everything about the cover-screen edge (its own effect, colours and look), with 3 "Kiểu Của Tom" slots. */
object CoverEdge {
    val keys = listOf(Prefs.coverEdgeEffect, Prefs.coverEdgeColour, Prefs.coverEdgeC1, Prefs.coverEdgeC2, Prefs.coverEdgeC3, Prefs.coverEdgeThick,
        Prefs.coverEdgeBright, Prefs.coverEdgeAlpha, Prefs.coverEdgeGlow, Prefs.coverEdgeSpeed, Prefs.coverEdgeSens, Prefs.coverEdgeSides,
        Prefs.coverEdgeWhen, Prefs.coverEdgeSaver, Prefs.coverEdgeParams)

    fun colours(): List<Color> = when (Prefs.coverEdgeColour.value) {
        "skin" -> skinStyle(SkinArt2.effective(Prefs.skin.value)).let { listOf(it.border.copy(alpha = 1f), it.btn.copy(alpha = 1f)) }
        "rainbow" -> BarColours.gradients["rainbow"]!!
        "custom" -> listOf(Color(Prefs.coverEdgeC1.value), Color(Prefs.coverEdgeC2.value), Color(Prefs.coverEdgeC3.value))
        else -> Core.palette.value.map { Color(it) }
    }

    /** All the settings as one line, for slots, undo and Chuyển Máy. */
    fun save(): String = keys.joinToString("\u0001") { "${it.key}=${it.value}" }
    @Suppress("UNCHECKED_CAST")
    fun load(s: String) {
        if (s.isBlank()) return
        val m = s.split('\u0001').associate { it.substringBefore('=') to it.substringAfter('=') }
        keys.forEach { p -> val v = m[p.key] ?: return@forEach
            try { when (p.default) {
                is Int -> (p as com.tomstechsolutions.jukebox.Pref<Int>).value = v.toInt()
                is Float -> (p as com.tomstechsolutions.jukebox.Pref<Float>).value = v.toFloat()
                is Boolean -> (p as com.tomstechsolutions.jukebox.Pref<Boolean>).value = v.toBoolean()
                else -> (p as com.tomstechsolutions.jukebox.Pref<String>).value = v
            } } catch (_: Exception) { } }
    }
    @Suppress("UNCHECKED_CAST")
    fun resetAll() { keys.forEach { p -> (p as com.tomstechsolutions.jukebox.Pref<Any?>).value = p.default } }

    fun slot(i: Int) = when (i) { 0 -> Prefs.coverEdgeSlot1; 1 -> Prefs.coverEdgeSlot2; else -> Prefs.coverEdgeSlot3 }

    /** "Chép Sang Màn Hình Trong": the inside screen gets the same effect and look. */
    fun copyInside() {
        Prefs.edgeEffect.value = Prefs.coverEdgeEffect.value; Prefs.edgeOn.value = true
        Prefs.edgeColour.value = when (Prefs.coverEdgeColour.value) { "custom" -> "custom"; "skin" -> "skin"; "rainbow" -> "rainbow"; else -> "cover" }
        Prefs.edgeCustom.value = Prefs.coverEdgeC1.value
        Prefs.edgeThick.value = Prefs.coverEdgeThick.value; Prefs.edgeBright.value = Prefs.coverEdgeBright.value
        Prefs.edgeAlpha.value = Prefs.coverEdgeAlpha.value; Prefs.edgeSpeed.value = Prefs.coverEdgeSpeed.value; Prefs.edgeWhen.value = Prefs.coverEdgeWhen.value
        Prefs.edgeAuto.value = false; Prefs.edgeRandom.value = false
    }

    /** Masks the edge to the chosen sides. */
    fun DrawScope.sides(radiusPx: Float, th: Float, block: DrawScope.() -> Unit) {
        val band = max(th * 8f, size.minDimension * 0.12f)
        when (Prefs.coverEdgeSides.value) {
            "sides" -> { androidx.compose.ui.graphics.drawscope.clipRect(0f, 0f, band, size.height) { block() }
                androidx.compose.ui.graphics.drawscope.clipRect(size.width - band, 0f, size.width, size.height) { block() } }
            "topbottom" -> { androidx.compose.ui.graphics.drawscope.clipRect(0f, 0f, size.width, band) { block() }
                androidx.compose.ui.graphics.drawscope.clipRect(0f, size.height - band, size.width, size.height) { block() } }
            else -> block()
        }
    }
}
