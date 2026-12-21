package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.basicMarquee
import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Track
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * 0.9.15 – the 3D looks Tom chose from tab K of the demo: 3D album covers (tilt with the phone, vinyl, CD, cassette),
 * the "Lật Bìa" album shelf and the 3D page change between tabs. Battery Saver turns the tilt off and slows the spin.
 */
object Ui3D {
    // 0.9.16 (như Tom's Car #445): chỉ còn Phẳng, Đĩa Than 3D, CD 3D
    val coverStyles = listOf("flat" to ("Flat" to "Phẳng"), "vinyl" to ("3D Vinyl" to "Đĩa Than 3D"), "cd" to ("3D CD" to "CD 3D"))
    val pageFx = listOf("fade" to ("Fade" to "Mờ Dần"), "flip" to ("Card Flip" to "Lật Thẻ"), "cube" to ("Turning Box" to "Xoay Hộp"))
    fun name(l: List<Pair<String, Pair<String, String>>>, k: String) = l.firstOrNull { it.first == k }?.second?.let { t(it.first, it.second) } ?: k
    fun saver(ctx: Context) = try { (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode } catch (_: Exception) { false }
}

/** Tilt of the phone in degrees (x = forward/back, y = left/right), smoothed; zero in Battery Saver. Only listens while shown. */
@Composable
fun rememberTilt3D(enabled: Boolean = true): State2 {
    val ctx = LocalContext.current
    val st = remember { State2() }
    DisposableEffect(enabled) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!enabled || sm == null || sensor == null || Ui3D.saver(ctx)) { st.x = 0f; st.y = 0f; onDispose { } }
        else {
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    val ax = e.values[0]; val ay = e.values[1]; val az = e.values[2]
                    val pitch = Math.toDegrees(kotlin.math.atan2(ay.toDouble(), az.toDouble())).toFloat()   // ~45° when held normally
                    val roll = Math.toDegrees(kotlin.math.atan2(-ax.toDouble(), az.toDouble())).toFloat()
                    val tx = ((pitch - 40f) * 0.5f).coerceIn(-16f, 16f); val ty = (-roll * 0.6f).coerceIn(-18f, 18f)
                    st.x += (tx - st.x) * 0.15f; st.y += (ty - st.y) * 0.15f
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(l) }
        }
    }
    return st
}

class State2 { var x by mutableFloatStateOf(0f); var y by mutableFloatStateOf(0f) }

/** Seconds since shown, ticking every frame (for spinning discs and reels). */
@Composable
private fun rememberSpin(speed: Float): Float {
    var a by remember { mutableFloatStateOf(0f) }
    val playing = Core.playing.value
    LaunchedEffect(playing, speed) {
        var last = 0L
        while (playing) withFrameNanos { n -> if (last != 0L) a += (n - last) / 1e9f * speed; last = n }
    }
    return a
}

/** The Now Playing cover in the chosen 3D style; returns false for "Phẳng" so the old flat cover is drawn. */
@Composable
fun Cover3D(side: androidx.compose.ui.unit.Dp, art: Bitmap?, hasSong: Boolean): Boolean {
    val style = Prefs.coverStyle.value
    if (style != "vinyl" && style != "cd") return false
    val ctx = LocalContext.current
    val saver = remember { Ui3D.saver(ctx) }
    val tilt = rememberTilt3D(style == "tilt")
    val img: ImageBitmap? = remember(art) { art?.asImageBitmap() }
    when (style) {
        "tilt" -> Box(Modifier.size(side).graphicsLayer {
            rotationX = tilt.x; rotationY = tilt.y; cameraDistance = 14f * density }
            .shadow(18.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1C2A33)), contentAlignment = Alignment.Center) {
            if (img != null && hasSong) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else G(Gl.note, Color(0x66FFFFFF), side * 0.4f)
            Canvas(Modifier.fillMaxSize()) {   // light that runs across the cover like glass
                val gx = size.width * (0.5f - tilt.y / 36f); val gy = size.height * (0.5f + tilt.x / 30f)
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.05f), Color.Transparent), Offset(gx, gy), size.minDimension * 0.75f))
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                    Offset(size.width * (0.2f + tilt.y / 60f), 0f), Offset(size.width * (0.8f + tilt.y / 60f), size.height)))
            }
        }
        "vinyl" -> { val a = rememberSpin(if (saver) 1.2f else 3.49f); Canvas(Modifier.size(side)) { vinyl(a, img) } }
        "cd" -> { val a = rememberSpin(if (saver) 1f else 2.2f); Canvas(Modifier.size(side)) { cd(a, img) } }
        "cassette" -> { val a = rememberSpin(if (saver) 1.2f else 3f); val p = if (Core.duration.longValue > 0) (Core.position.longValue.toFloat() / Core.duration.longValue).coerceIn(0f, 1f) else 0f
            Canvas(Modifier.size(side)) { cassette(a, p, img) } }
        else -> return false
    }
    return true
}

private fun DrawScope.disc(r: Float, sq: Float, edge: Color, top: Color, thick: Float) {
    scale(1f, sq, Offset(size.width / 2, size.height / 2)) {
        val c = Offset(size.width / 2, size.height / 2)
        for (k in 6 downTo 1) drawCircle(edge, r, c + Offset(0f, k * thick / sq))
        drawCircle(top, r, c)
    }
}

private fun DrawScope.vinyl(ang: Float, img: ImageBitmap?) {
    val w = size.width; val R = w * 0.42f; val c = Offset(w / 2, size.height * 0.52f); val sq = 0.62f
    translate(0f, size.height * 0.02f) {
        scale(1f, sq, c) {
            for (k in 8 downTo 1) drawCircle(if (k > 4) Color(0xFF3A3F45) else Color(0xFF15171A), R * 1.06f, c + Offset(0f, k * 2.2f / sq))
            drawCircle(Color(0xFF2B2F34), R * 1.06f, c)
            drawCircle(Color(0xFF0A0A0B), R, c)
            var rr = R * 0.38f; var k = 0
            while (rr < R * 0.97f) { drawCircle(Color.White.copy(alpha = 0.025f + 0.02f * sin(k * 1.7f)), rr, c, style = Stroke(1f)); rr += w * 0.008f; k++ }
            // fixed light wedges
            drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.1f), Color.Transparent, Color.Transparent), c), R * 0.97f, c)
            rotate(Math.toDegrees(ang.toDouble()).toFloat(), c) {
                val lr = R * 0.34f
                clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(c - Offset(lr, lr), Size(lr * 2, lr * 2))) }) {
                    if (img != null) drawImage(img, srcSize = IntSize(img.width, img.height), dstOffset = androidx.compose.ui.unit.IntOffset((c.x - lr).roundToInt(), (c.y - lr).roundToInt()),
                        dstSize = IntSize((lr * 2).roundToInt(), (lr * 2).roundToInt()))
                    else { drawCircle(ORANGE, lr, c); drawCircle(Color(0xFFD0601A), lr * 0.6f, c, style = Stroke(lr * 0.08f)) }
                }
            }
            drawCircle(Color(0xFFDDDDDD), w * 0.012f, c)
        }
        // tone arm: down on the record while playing, lifted when paused
        val play = if (Core.playing.value) 1f else 0f
        val px = c.x + R * 0.95f; val py = c.y - R * 0.75f
        val a = 8f + 15f * play
        rotate(a, Offset(px, py)) {
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(px + 6f, py + 10f), Offset(px + 6f, py + R * 1.2f + 10f), w * 0.025f)
            drawLine(Brush.horizontalGradient(listOf(Color(0xFF7B828A), Color(0xFFF4F6F8), Color(0xFF6A7178)), px - 4f, px + 4f), Offset(px, py - (1 - play) * 10f), Offset(px, py + R * 1.15f - (1 - play) * 10f), w * 0.022f)
            drawRoundRect(Color(0xFF222222), Offset(px - w * 0.03f, py + R * 1.1f - (1 - play) * 10f), Size(w * 0.06f, w * 0.09f), CornerRadius(4f))
            drawRect(ORANGE, Offset(px - w * 0.03f, py + R * 1.1f - (1 - play) * 10f), Size(w * 0.06f, w * 0.012f))
        }
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFF6D737A)), Offset(px - 4f, py - 4f), w * 0.06f), w * 0.055f, Offset(px, py - (1 - play) * 10f))
    }
}

private fun DrawScope.cd(ang: Float, img: ImageBitmap?) {
    val w = size.width; val R = w * 0.43f; val c = Offset(w / 2, size.height * 0.5f); val sq = 0.64f
    scale(1f, sq, c) {
        drawCircle(Color.Black.copy(alpha = 0.5f), R, c + Offset(0f, w * 0.06f / sq))
        for (k in 4 downTo 1) drawCircle(Color(0xFF8D949B), R, c + Offset(0f, k * 1.4f / sq))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFE9EDF1), Color(0xFFAAB3BC)), c, R), R, c)
        rotate(Math.toDegrees(ang * 0.15).toFloat(), c) {
            val cols = (0..12).map { Color.hsv((it * 60f) % 360f, 0.9f, 1f).copy(alpha = if (it % 2 == 1) 0.5f else 0.12f) }
            drawCircle(Brush.sweepGradient(cols, c), R, c)
        }
        drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent, Color.Transparent), c), R, c)
        rotate(Math.toDegrees(ang.toDouble()).toFloat(), c) {
            val lr = R * 0.33f
            if (img != null) clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(c - Offset(lr, lr), Size(lr * 2, lr * 2))) }) {
                drawImage(img, srcSize = IntSize(img.width, img.height), dstOffset = androidx.compose.ui.unit.IntOffset((c.x - lr).roundToInt(), (c.y - lr).roundToInt()), dstSize = IntSize((lr * 2).roundToInt(), (lr * 2).roundToInt()), alpha = 0.85f)
            }
        }
        drawCircle(Color.White.copy(alpha = 0.6f), R * 0.34f, c, style = Stroke(2f))
        drawCircle(Color(0xFF05090D), R * 0.15f, c); drawCircle(Color.White.copy(alpha = 0.4f), R * 0.15f, c, style = Stroke(1.5f))
    }
}

private fun DrawScope.cassette(ang: Float, p: Float, img: ImageBitmap?) {
    val w = size.width; val bw = w * 0.92f; val bh = bw * 0.63f; val x0 = (w - bw) / 2; val y0 = (size.height - bh) / 2
    val r = bw * 0.045f
    drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(x0 + 6f, y0 + 12f), Size(bw, bh), CornerRadius(r))
    drawRoundRect(Color(0xFF1A1A1A), Offset(x0 + 3f, y0 + 7f), Size(bw, bh), CornerRadius(r))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE9E3D4), Color(0xFFBFB6A2)), y0, y0 + bh), Offset(x0, y0), Size(bw, bh), CornerRadius(r))
    // label: the cover as a strip
    val lx = x0 + bw * 0.05f; val ly = y0 + bh * 0.07f; val lw = bw * 0.9f; val lh = bh * 0.2f
    drawRect(Color(0xFFD8402F), Offset(lx, ly), Size(lw, lh))
    if (img != null) clipPath(Path().apply { addRect(androidx.compose.ui.geometry.Rect(Offset(lx, ly), Size(lw, lh))) }) {
        drawImage(img, srcOffset = androidx.compose.ui.unit.IntOffset(0, (img.height * 0.35f).roundToInt()), srcSize = IntSize(img.width, (img.height * 0.3f).roundToInt()),
            dstOffset = androidx.compose.ui.unit.IntOffset(lx.roundToInt(), ly.roundToInt()), dstSize = IntSize(lw.roundToInt(), lh.roundToInt()), alpha = 0.55f) }
    val wx = x0 + bw * 0.17f; val wy = y0 + bh * 0.33f; val ww = bw * 0.66f; val wh = bh * 0.36f
    drawRoundRect(Color(0xFF2B2B2B), Offset(wx, wy), Size(ww, wh), CornerRadius(wh / 2))
    val r1 = Offset(wx + ww * 0.25f, wy + wh / 2); val r2 = Offset(wx + ww * 0.75f, wy + wh / 2); val rmin = wh * 0.2f; val rmax = wh * 0.62f
    clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(wx, wy, wx + ww, wy + wh, CornerRadius(wh / 2))) }) {
        drawCircle(Color(0xFF4A2C1B), rmin + (rmax - rmin) * (1 - p), r1); drawCircle(Color(0xFF4A2C1B), rmin + (rmax - rmin) * p, r2)
    }
    for (rc in listOf(r1, r2)) rotate(Math.toDegrees(ang.toDouble()).toFloat(), rc) {
        drawCircle(Color(0xFFF3F3F3), wh * 0.17f, rc)
        for (k in 0 until 6) rotate(k * 60f, rc) { drawRect(Color(0xFF2B2B2B), Offset(rc.x - 1.5f, rc.y + wh * 0.06f), Size(3f, wh * 0.08f)) }
    }
    drawRoundRect(Color.White.copy(alpha = 0.13f), Offset(wx, wy), Size(ww, wh * 0.45f), CornerRadius(wh / 2))
    val tp = Path().apply { moveTo(x0 + bw * 0.2f, y0 + bh); lineTo(x0 + bw * 0.26f, y0 + bh * 0.82f); lineTo(x0 + bw * 0.74f, y0 + bh * 0.82f); lineTo(x0 + bw * 0.8f, y0 + bh); close() }
    drawPath(tp, Color(0xFF9E9583))
    for (hx in listOf(0.35f, 0.5f, 0.65f)) drawCircle(Color(0xFF5A5244), bw * 0.018f, Offset(x0 + bw * hx, y0 + bh * 0.91f))
}

/** Thư Viện › Album as a shelf of tilted covers ("Lật Bìa"). Swipe sideways; tap the middle cover to open it. */
@Composable
fun CoverFlow(groups: List<Pair<String, List<Track>>>, th: JTheme, onOpen: (String) -> Unit) {
    if (groups.isEmpty()) return
    val scope = rememberCoroutineScope()
    val pos = remember { Animatable(0f) }
    var dragAcc by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(groups.size) { if (pos.value > groups.size - 1) pos.snapTo((groups.size - 1).toFloat()) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(330.dp).pointerInput(groups.size) {
        detectHorizontalDragGestures(onDragEnd = { scope.launch { pos.animateTo(pos.value.roundToInt().coerceIn(0, groups.size - 1).toFloat(), tween(300)) } }) { _, dx ->
            scope.launch { pos.snapTo((pos.value - dx / 140f).coerceIn(-0.4f, groups.size - 0.6f)) } }
    }) {
        val cw = 170.dp
        val cur = pos.value.roundToInt().coerceIn(0, groups.size - 1)
        val from = (cur - 6).coerceAtLeast(0); val to = (cur + 6).coerceAtMost(groups.size - 1)
        val order = (from..to).sortedByDescending { abs(it - pos.value) }
        for (i in order) {
            val d = i - pos.value; val s = sign(d); val a = min(abs(d), 6f)
            val (name, l) = groups[i]
            key(name) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(cw).graphicsLayer {
                    val off = if (a < 1f) d * 110.dp.toPx() else s * (110.dp.toPx() + (a - 1f) * 40.dp.toPx())
                    translationX = off; rotationY = -s * min(1f, a) * 62f; cameraDistance = 10f * density
                    val sc = 1f + (1f - min(1f, a)) * 0.12f; scaleX = sc; scaleY = sc
                    alpha = (1.15f - a * 0.12f).coerceIn(0.25f, 1f)
                }.shadow(12.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))
                    .clickable { if (i == cur) onOpen(name) else scope.launch { pos.animateTo(i.toFloat(), tween(350)) } }) {
                    Cover(l.first().uri, l.first().albumId, cw, th, 12.dp)
                }
            }
        }
        val (name, l) = groups[cur]
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.basicMarquee(), textAlign = TextAlign.Center)
            Text("${l.first().artist} · ${l.size} " + t("songs", "bài"), color = th.muted, fontSize = 12.sp, maxLines = 1, modifier = Modifier.basicMarquee())
            Text("${cur + 1} / ${groups.size}", color = th.muted, fontSize = 11.sp)
        }
    }
}

/** The tab pages with the chosen change: Mờ Dần, Lật Thẻ or Xoay Hộp (0.9.15). */
@Composable
fun PageSwitch(tab: Int, content: @Composable (Int) -> Unit) {
    var shown by remember { mutableIntStateOf(tab) }
    var prev by remember { mutableIntStateOf(-1) }
    var dir by remember { mutableIntStateOf(1) }
    val p = remember { Animatable(1f) }
    val ctx = LocalContext.current
    LaunchedEffect(tab) {
        if (tab != shown) {
            dir = if (tab > shown) 1 else -1; prev = shown; shown = tab
            p.snapTo(0f); p.animateTo(1f, tween(if (Ui3D.saver(ctx)) 200 else 320, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            prev = -1
        }
    }
    val mode = "oneui"   // 0.9.18: One UI fade-through for every look (the 3D page effects went with Giao Diện 3D)
    val dens = LocalDensity.current.density
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wpx = constraints.maxWidth.toFloat()
        fun Modifier.fx(out: Boolean): Modifier = graphicsLayer {
            val q = p.value
            when (mode) {
                "flip" -> { val ang = if (out) -dir * 180f * q else dir * 180f * (1 - q); rotationY = ang; cameraDistance = 14f * dens; alpha = if (abs(ang) > 90f) 0f else 1f }
                "cube" -> if (out) { transformOrigin = TransformOrigin(if (dir > 0) 1f else 0f, 0.5f); rotationY = -dir * 90f * q; translationX = -dir * wpx * q; cameraDistance = 14f * dens }
                    else { transformOrigin = TransformOrigin(if (dir > 0) 0f else 1f, 0.5f); rotationY = dir * 90f * (1 - q); translationX = dir * wpx * (1 - q); cameraDistance = 14f * dens }
                "oneui" -> if (out) { alpha = (1f - q * 2.2f).coerceIn(0f, 1f) } else { val a = ((q - 0.3f) / 0.7f).coerceIn(0f, 1f); alpha = a; scaleX = 0.96f + 0.04f * a; scaleY = scaleX }
                else -> alpha = if (out) 1f - q else q
            }
        }
        if (prev >= 0) key(prev) { Box(Modifier.fillMaxSize().fx(true)) { content(prev) } }
        key(shown) { Box(Modifier.fillMaxSize().fx(false)) { content(shown) } }
    }
}

@Suppress("unused") private val keepImports = listOf(PI, cos(0.0), max(1, 2), StrokeCap.Round)
