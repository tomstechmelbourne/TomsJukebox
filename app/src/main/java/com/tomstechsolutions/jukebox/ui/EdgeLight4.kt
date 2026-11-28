package com.tomstechsolutions.jukebox.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Ánh Sáng Chạy Viền 56–65 (0.9.8), after Samsung Good Lock Edge Lighting+: Chất Lỏng, Bông Tuyết, Cánh Hoa, Giọt Mưa, Mây Trôi,
 * Ngôi Sao, Bỏng Ngô, Lóe Báo, Sóng Viền, Pháo Hoa Góc. The particle ones can fly the album cover, a note, the headphones
 * or Tom's own picture instead, with size / amount / motion settings like Samsung's.
 */
object EdgeShapes {
    val shapes = listOf("default" to ("Effect's Own" to "Hình Của Hiệu Ứng"), "cover" to ("Album Cover" to "Ảnh Bìa"),
        "note" to ("Music Note" to "Nốt Nhạc"), "phones" to ("Headphones" to "Tai Nghe"), "custom" to ("My Picture" to "Hình Của Tom"))
    val motions = listOf("default" to ("Effect's Own" to "Theo Hiệu Ứng"), "fall" to ("Fall" to "Rơi Xuống"), "rise" to ("Rise" to "Bay Lên"),
        "spin" to ("Circle The Edge" to "Xoay Vòng Theo Viền"), "bounce" to ("Bounce" to "Nảy"))
    val flowers = listOf("mai" to ("Apricot (Mai)" to "Hoa Mai"), "dao" to ("Peach (Đào)" to "Hoa Đào"), "hong" to ("Rose" to "Hoa Hồng"))
    val PARTICLES = 57..62
    val trySince = mutableFloatStateOf(-1f)   // "Xem Thử": run the chosen effect on the whole screen for a few seconds

    private var coverSrc: Bitmap? = null; private var cover: ImageBitmap? = null
    fun coverImage(): ImageBitmap? {
        val b = Core.art.value ?: return null
        if (b !== coverSrc) { coverSrc = b; cover = try { Bitmap.createScaledBitmap(b, 96, 96, true).asImageBitmap() } catch (_: Exception) { null } }
        return cover
    }
    private var customImg: ImageBitmap? = null; private var customStamp = -1L
    fun customFile(ctx: Context) = File(ctx.filesDir, "edge_shape.png")
    fun customImage(ctx: Context?): ImageBitmap? {
        ctx ?: return null
        val f = customFile(ctx); if (!f.exists()) return null
        if (f.lastModified() != customStamp) { customStamp = f.lastModified(); customImg = BitmapFactory.decodeFile(f.path)?.asImageBitmap() }
        return customImg
    }
    /** Copy Tom's picture in, shrunk to 128 px. */
    fun importPicture(ctx: Context, uri: Uri): Boolean = try {
        val src = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw IllegalStateException()
        val k = 128f / max(src.width, src.height)
        val bm = Bitmap.createScaledBitmap(src, max(1, (src.width * k).toInt()), max(1, (src.height * k).toInt()), true)
        customFile(ctx).outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }; true
    } catch (_: Exception) { false }
    var appCtx: Context? = null
}

internal fun DrawScope.drawEdge4(e: Int, t: Float, time: Float, path: Path, pm: PathMeasure, len: Float,
                                 cols0: List<Color>, th: Float, a: Float, change: Float) {
    val cols = if (cols0.isEmpty()) listOf(SKY, ORANGE) else cols0
    val W = size.width; val H = size.height
    val ctr = Offset(W / 2, H / 2)
    fun cl(x: Float) = x.coerceIn(0f, 1f)
    fun col(f: Float): Color { if (cols.size == 1) return cols[0]; val x = ((f % 1f + 1f) % 1f) * cols.size; val i = x.toInt() % cols.size; return lerp(cols[i], cols[(i + 1) % cols.size], x - x.toInt()) }
    fun pos(d: Float) = pm.getPosition(((d % len) + len) % len)
    fun whole(c: Color, alpha: Float = a, w: Float = th) {
        drawPath(path, c.copy(alpha = cl(alpha * 0.25f)), style = Stroke(w * 3.5f)); drawPath(path, c.copy(alpha = cl(alpha)), style = Stroke(w))
    }
    val lv = levelsAt(time); val av = lv.average().toFloat(); val bass = (lv[0] + lv[1] + lv[2]) / 3f
    val sizeK = Prefs.edgeSize.value; val amount = Prefs.edgeAmount.value
    val band = minOf(W, H) * 0.13f

    // ---------- glyphs ----------
    fun star(c: Offset, r: Float) = Path().apply {
        for (k in 0 until 10) { val rr = if (k % 2 == 0) r else r * 0.45f; val an = -PI / 2 + k * PI / 5
            val x = c.x + (rr * cos(an)).toFloat(); val y = c.y + (rr * sin(an)).toFloat(); if (k == 0) moveTo(x, y) else lineTo(x, y) }; close() }
    fun drop(c: Offset, r: Float) = Path().apply {
        moveTo(c.x, c.y - r * 1.6f); cubicTo(c.x + r * 0.2f, c.y - r * 0.7f, c.x + r, c.y - r * 0.1f, c.x + r, c.y + r * 0.35f)
        cubicTo(c.x + r, c.y + r * 0.95f, c.x - r, c.y + r * 0.95f, c.x - r, c.y + r * 0.35f)
        cubicTo(c.x - r, c.y - r * 0.1f, c.x - r * 0.2f, c.y - r * 0.7f, c.x, c.y - r * 1.6f); close() }
    val flowerCol = when (Prefs.edgeFlower.value) { "dao" -> Color(0xFFFF9EB5); "hong" -> Color(0xFFE53950); else -> Color(0xFFFFD54F) }
    val shape = Prefs.edgeShape.value
    val img = when (shape) { "cover" -> EdgeShapes.coverImage(); "custom" -> EdgeShapes.customImage(EdgeShapes.appCtx); else -> null }
    fun glyph(kind: Int, c: Offset, r: Float, alpha: Float, spin: Float, k: Int) {
        val al = cl(alpha)
        if (img != null) {
            val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r * 1.3f)) }
            clipPath(circle) { drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset((c.x - r * 1.3f).toInt(), (c.y - r * 1.3f).toInt()), IntSize((r * 2.6f).toInt(), (r * 2.6f).toInt()), alpha = al) }
            return
        }
        when (shape) {
            "note" -> { val cc = col(k * 0.13f).copy(alpha = al)
                drawOval(cc, Offset(c.x - r * 0.75f, c.y + r * 0.2f), Size(r * 1.1f, r * 0.8f))
                drawLine(cc, Offset(c.x + r * 0.3f, c.y + r * 0.55f), Offset(c.x + r * 0.3f, c.y - r * 1.2f), r * 0.22f, StrokeCap.Round)
                drawLine(cc, Offset(c.x + r * 0.3f, c.y - r * 1.2f), Offset(c.x + r * 0.95f, c.y - r * 0.7f), r * 0.22f, StrokeCap.Round); return }
            "phones" -> { drawPhones(c, r * 2.4f, floatArrayOf(0.4f, 0.8f, 1f, 0.8f, 0.4f).map { it * (0.5f + 0.5f * abs(sin(time * 5 + k + it))) }.toFloatArray(), ORANGE.copy(alpha = al)); return }
        }
        when (kind) {
            57 -> rotate(spin, c) { val cc = Color.White.copy(alpha = al)                                      // bông tuyết
                for (i in 0 until 3) { val an = i * PI.toFloat() / 3; val dx = cos(an) * r; val dy = sin(an) * r
                    drawLine(cc, Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), r * 0.16f, StrokeCap.Round) }
                drawCircle(Color(0xFFBFE9FF).copy(alpha = al * 0.5f), r * 0.25f, c) }
            58 -> rotate(spin, c) { drawOval(flowerCol.copy(alpha = al), Offset(c.x - r, c.y - r * 0.5f), Size(r * 2, r))   // cánh hoa
                drawOval(Color.White.copy(alpha = al * 0.35f), Offset(c.x - r * 0.6f, c.y - r * 0.25f), Size(r * 0.9f, r * 0.35f)) }
            59 -> { drawPath(drop(c, r * 0.7f), Color(0xFF7FD3FF).copy(alpha = al * 0.85f))                       // giọt mưa
                drawCircle(Color.White.copy(alpha = al * 0.6f), r * 0.18f, Offset(c.x - r * 0.25f, c.y + r * 0.1f)) }
            60 -> { val cc = Color.White.copy(alpha = al * 0.55f)                                                  // mây
                drawCircle(cc, r, c); drawCircle(cc, r * 0.75f, Offset(c.x - r * 0.95f, c.y + r * 0.25f)); drawCircle(cc, r * 0.8f, Offset(c.x + r * 0.95f, c.y + r * 0.2f)) }
            61 -> { val cc = lerp(Color(0xFFFFF3B0), col(k * 0.17f), 0.35f)                                       // ngôi sao
                drawCircle(cc.copy(alpha = al * 0.25f), r * 1.8f, c); rotate(spin, c) { drawPath(star(c, r), cc.copy(alpha = al)) } }
            else -> { val cc = Color(0xFFFFF4D6).copy(alpha = al)                                                  // bỏng ngô
                drawCircle(cc, r * 0.6f, Offset(c.x - r * 0.35f, c.y)); drawCircle(cc, r * 0.55f, Offset(c.x + r * 0.35f, c.y - r * 0.1f))
                drawCircle(cc, r * 0.5f, Offset(c.x, c.y - r * 0.45f)); drawCircle(Color(0xFFFFC64D).copy(alpha = al * 0.8f), r * 0.22f, Offset(c.x + r * 0.1f, c.y + r * 0.25f)) }
        }
    }

    // ---------- particles near the edge ----------
    fun particles(kind: Int, base: Int, defMotion: String, speedK: Float, sz: Float) {
        val motion = Prefs.edgeMotion.value.let { if (it == "default") defMotion else it }
        val n = (base * amount).toInt().coerceIn(3, 160)
        val r0 = th * sz * sizeK
        for (k in 0 until n) {
            val rnd = kotlin.random.Random(kind * 1000 + k)
            val ph = rnd.nextFloat(); val sp = (0.6f + rnd.nextFloat() * 0.8f) * speedK; val r = r0 * (0.7f + rnd.nextFloat() * 0.6f)
            val inward = rnd.nextFloat() * band
            var alpha = a; var spin = time * 60f * sp + k * 37f
            val p: Offset = when (motion) {
                "fall", "rise" -> {
                    val side = k % 4                                            // left, right, and a few along top/bottom
                    val prog = (time * 0.12f * sp + ph) % 1f; val y = if (motion == "fall") prog * (H + 2 * r) - r else H + r - prog * (H + 2 * r)
                    val sway = sin(time * 1.5f * sp + k) * r * 1.2f
                    when (side) { 0, 2 -> Offset(inward + sway + r, y); else -> Offset(W - inward + sway - r, y) }.also { alpha = a * (if (kind == 60) 0.9f else 1f) }
                }
                "bounce" -> {
                    val x = (ph * W); val jump = abs(sin(time * 2.2f * sp + k)) * (band * 1.4f + bass * band)
                    Offset(x, H - r - jump)
                }
                "twinkle" -> { alpha = a * max(0f, sin(time * (1.5f + rnd.nextFloat() * 3f) + k * 2.1f)); val q = pos(ph * len); val v = Offset(ctr.x - q.x, ctr.y - q.y); val l = max(1f, hypot(v.x, v.y))
                    Offset(q.x + v.x / l * inward * 0.6f, q.y + v.y / l * inward * 0.6f) }
                "pop" -> {                                                  // popcorn: bursts out from the edge and falls back
                    val cyc = (time * 0.7f * sp + ph) % 1f; val q = pos(ph * len); val v = Offset(ctr.x - q.x, ctr.y - q.y); val l = max(1f, hypot(v.x, v.y))
                    val h = 4f * cyc * (1 - cyc) * band * (1.2f + bass * 1.5f); alpha = a * cl(1.4f - cyc)
                    Offset(q.x + v.x / l * h, q.y + v.y / l * h)
                }
                else -> {                                                   // spin: drift around the edge
                    val q = pos(ph * len + time * len * 0.03f * sp); val v = Offset(ctr.x - q.x, ctr.y - q.y); val l = max(1f, hypot(v.x, v.y))
                    Offset(q.x + v.x / l * (r + inward * 0.5f), q.y + v.y / l * (r + inward * 0.5f) + sin(time * sp + k) * r * 0.3f)
                }
            }
            glyph(kind, p, r, alpha, spin, k)
        }
    }

    when (e) {
        56 -> {                                                                         // Chất Lỏng (Fluid)
            whole(col(0f), a * 0.12f)
            val head = t * len * 0.14f; val L = len * 0.35f * Prefs.edgeLen.value
            for (k in 0 until 60) {
                val f = k / 60f; val d0 = head - L * f; val q0 = pos(d0); val q1 = pos(d0 - L / 60f)
                val bulge = 1f + 0.9f * sin(f * 9f - time * 4f).let { it * it } + bass * 1.4f
                drawLine(col(f * 0.6f + t * 0.05f).copy(alpha = cl(a * (1 - f) * 0.35f)), q0, q1, th * 3.2f * bulge, StrokeCap.Round)
                drawLine(col(f * 0.6f + t * 0.05f).copy(alpha = cl(a * (1 - f * 0.8f))), q0, q1, th * 1.1f * bulge, StrokeCap.Round)
            }
        }
        57 -> { whole(Color(0xFFBFE9FF), a * 0.15f); particles(57, 46, "fall", 0.8f, 1.5f) }
        58 -> { whole(flowerCol, a * 0.15f); particles(58, 36, "fall", 0.7f, 1.4f) }
        59 -> { whole(Color(0xFF7FD3FF), a * 0.12f); particles(59, 56, "fall", 2.2f, 1.1f) }
        60 -> { whole(Color.White, a * 0.08f); particles(60, 14, "spin", 0.5f, 3.2f) }
        61 -> { whole(col(0f), a * 0.1f); particles(61, 40, "twinkle", 1f, 1.3f) }
        62 -> { whole(Color(0xFFFFC64D), a * 0.12f); particles(62, 30, "pop", 1f, 1.4f) }
        63 -> {                                                                         // Lóe Báo: one flash on song change (else every 4 s)
            val since = if (change >= 0f) change else (time % 4f)
            val k = exp(-since * 3.2f); val c = col(0f)
            drawPath(path, c.copy(alpha = cl(a * k * 0.35f)), style = Stroke(th * (6f + 10f * k)))
            drawPath(path, Color.White.copy(alpha = cl(a * k)), style = Stroke(th * 1.4f))
            whole(c, a * (0.15f + 0.6f * k))
        }
        64 -> {                                                                         // Sóng Viền
            for (layer in 0 until 2) {
                val pth = Path()
                for (k in 0..220) { val d = len * k / 220; val q = pos(d); val v = Offset(ctr.x - q.x, ctr.y - q.y); val l = max(1f, hypot(v.x, v.y))
                    val amp = th * (1.2f + av * 4f) * (if (layer == 0) 1f else 0.6f)
                    val off = (sin(d * 0.045f - t * 6f + layer * 1.3f) * 0.5f + 0.5f) * amp
                    val x = q.x + v.x / l * off; val y = q.y + v.y / l * off; if (k == 0) pth.moveTo(x, y) else pth.lineTo(x, y) }
                pth.close()
                val c = col(layer * 0.5f + t * 0.03f)
                drawPath(pth, c.copy(alpha = cl(a * 0.3f)), style = Stroke(th * 2.6f)); drawPath(pth, c.copy(alpha = cl(a * (if (layer == 0) 1f else 0.6f))), style = Stroke(th * 0.8f))
            }
        }
        65 -> {                                                                         // Pháo Hoa Góc
            whole(col(0f), a * 0.1f)
            val corners = listOf(Offset(0f, 0f), Offset(W, 0f), Offset(W, H), Offset(0f, H))
            corners.forEachIndexed { i, o ->
                val cyc = (time * 0.55f + i * 0.27f) % 1f; val reach = (band * 1.6f + bass * band) * cyc
                val dirBase = atan2f(ctr.y - o.y, ctr.x - o.x)
                for (k in 0 until 14) { val an = dirBase + (k - 6.5f) / 14f * 1.6f
                    val p = Offset(o.x + cos(an) * reach, o.y + sin(an) * reach); val tail = Offset(o.x + cos(an) * reach * 0.75f, o.y + sin(an) * reach * 0.75f)
                    val c = col(k / 14f + i * 0.25f)
                    drawLine(c.copy(alpha = cl(a * (1 - cyc))), tail, p, th * 0.6f, StrokeCap.Round)
                    drawCircle(Color.White.copy(alpha = cl(a * (1 - cyc))), th * 0.45f, p) }
            }
        }
        else -> whole(col(0f))
    }
}

private fun atan2f(y: Float, x: Float) = kotlin.math.atan2(y, x)

/** Settings for the particle effects (Samsung Edge Lighting+ style) and the "Xem Thử" button. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@androidx.compose.runtime.Composable
private fun EdgeParticleSettingsBody(th: JTheme) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && EdgeShapes.importPicture(ctx, uri)) Prefs.edgeShape.value = "custom"
    }
    androidx.compose.material3.Text(com.tomstechsolutions.jukebox.t("Flying Shapes (Bông Tuyết, Cánh Hoa, Giọt Mưa, Mây, Ngôi Sao, Bỏng Ngô)", "Hình Bay Quanh Viền (Bông Tuyết, Cánh Hoa, Giọt Mưa, Mây, Ngôi Sao, Bỏng Ngô)"), color = th.text)
    androidx.compose.foundation.layout.FlowRow {
        EdgeShapes.shapes.forEach { (k, n) -> Chip(com.tomstechsolutions.jukebox.t(n.first, n.second), Prefs.edgeShape.value == k, th) {
            if (k == "custom" && !EdgeShapes.customFile(ctx).exists()) pick.launch(arrayOf("image/*")) else Prefs.edgeShape.value = k } }
    }
    if (Prefs.edgeShape.value == "custom") androidx.compose.foundation.layout.Row { Btn(com.tomstechsolutions.jukebox.t("Choose Another Picture…", "Chọn Hình Khác…"), th) { pick.launch(arrayOf("image/*")) } }
    androidx.compose.material3.Text(com.tomstechsolutions.jukebox.t("Petal Flower", "Loại Hoa (Cánh Hoa)"), color = th.text)
    androidx.compose.foundation.layout.FlowRow { EdgeShapes.flowers.forEach { (k, n) -> Chip(com.tomstechsolutions.jukebox.t(n.first, n.second), Prefs.edgeFlower.value == k, th) { Prefs.edgeFlower.value = k } } }
    androidx.compose.material3.Text(com.tomstechsolutions.jukebox.t("Motion", "Kiểu Chuyển Động"), color = th.text)
    androidx.compose.foundation.layout.FlowRow { EdgeShapes.motions.forEach { (k, n) -> Chip(com.tomstechsolutions.jukebox.t(n.first, n.second), Prefs.edgeMotion.value == k, th) { Prefs.edgeMotion.value = k } } }
    SliderRow(com.tomstechsolutions.jukebox.t("Shape Size", "Kích Thước Hình"), th, Prefs.edgeSize.value, 0.5f..2.5f, label = "${(Prefs.edgeSize.value * 100).toInt()}%") { Prefs.edgeSize.value = it }
    SliderRow(com.tomstechsolutions.jukebox.t("Amount", "Số Lượng"), th, Prefs.edgeAmount.value, 0.3f..2.5f, label = "${(Prefs.edgeAmount.value * 100).toInt()}%") { Prefs.edgeAmount.value = it }
    androidx.compose.foundation.layout.Row { Btn(com.tomstechsolutions.jukebox.t("Preview On The Whole Screen", "Xem Thử Trên Cả Màn Hình"), th, primary = true) { EdgeShapes.trySince.floatValue = System.nanoTime() / 1e9f } }
}

@androidx.compose.runtime.Composable
fun EdgeParticleSettings(th: JTheme) = EdgeParticleSettingsBody(th)

/** Runs the chosen effect over the whole screen for 6 seconds, even with no music. */
@androidx.compose.runtime.Composable
fun EdgeTryOverlay() {
    val st = EdgeShapes.trySince.floatValue
    if (st < 0f) return
    androidx.compose.runtime.LaunchedEffect(st) { kotlinx.coroutines.delay(6000); if (EdgeShapes.trySince.floatValue == st) EdgeShapes.trySince.floatValue = -1f }
    EdgeLight(androidx.compose.ui.Modifier.fillMaxSize(), screenCorner(), force = true)
}

