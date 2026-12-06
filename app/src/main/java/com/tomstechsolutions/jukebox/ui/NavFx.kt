package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The 8 tap effects for the bottom navigation bar. */
object NavFx {
    val list = listOf(
        "glow" to ("Light Up" to "Sáng Lên"), "slide" to ("Sliding Pill" to "Viên Thuốc Trượt"), "bounce" to ("Bounce" to "Nảy Nhẹ"),
        "ripple" to ("Ripple" to "Gợn Sóng"), "streak" to ("Running Light" to "Vệt Sáng Chạy"), "icon" to ("Icon Change" to "Đổi Icon"),
        "dot" to ("Light Dot" to "Chấm Sáng Dưới"), "label" to ("Name Slides Out" to "Tên Hiện Ra"),
    )
    fun on(k: String) = k in Prefs.navFx.value.split(',')
    fun toggle(k: String) {
        val s = Prefs.navFx.value.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (k in s) s.remove(k) else s.add(k)
        Prefs.navFx.value = s.joinToString(",")
    }
    fun ms(base: Int) = (base / Prefs.fxSpeed.value.coerceIn(0.4f, 2.5f)).toInt()
}

@Composable
fun BottomNav(act: MainActivity, th: JTheme) {
    val items = listOf(Gl.list to t("Library", "Thư Viện"), Gl.radio to "Radio", Gl.podcast to "Podcast", Gl.eq to t("Sound", "Chỉnh Âm"), Gl.more to t("More", "Thêm"))
    val clock by rememberClock()
    val sel = act.tab.intValue
    // 0.9.13: Tom can hold a tab and drag it to a new place; Thêm always stays last
    val order = orderOf(Prefs.navOrder.value, listOf(0, 1, 2, 3)) + 4
    var dragTab by remember { mutableStateOf(-1) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var barW by remember { mutableFloatStateOf(1f) }
    val pos by animateFloatAsState(order.indexOf(sel).coerceAtLeast(0).toFloat(), if (NavFx.on("slide") || NavFx.on("dot")) spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow) else tween(0), label = "navpos")
    val glowCol = Color(Core.palette.value[0]).let { if (it.lum() < 0.15f) th.accent else it }
    val hpf = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().background(th.nav)) {
        // little music wave along the top edge of the bar
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            if (!Core.playing.value || Anim.lowPower.value || !Prefs.vizOn.value || !Prefs.vizNav.value) return@Canvas
            val lv = levelsAt(clock); val cols = Core.palette.value
            val p = Path().apply { moveTo(0f, 0f) }
            for (k in 0..48) {
                val fx = k / 48f
                var y = 0f
                for (b in 0 until 5) y += lv[(b * 4) % 24] * exp(-((fx - (b * 0.22f + 0.05f + clock * 0.02f) % 1.1f) / 0.07f).let { it * it })
                p.lineTo(fx * size.width, min(1f, y) * size.height)
            }
            p.lineTo(size.width, 0f); p.close()
            drawPath(p, Brush.horizontalGradient(cols.map { Color(it).copy(alpha = 0.55f) }))
        }
        // sliding pill and dot under the chosen page
        Canvas(Modifier.matchParentSize()) {
            val iw = size.width / items.size; val cx = (pos + 0.5f) * iw
            if (NavFx.on("slide")) drawRoundRect(th.accent.copy(alpha = 0.2f), Offset(cx - iw * 0.4f, 8.dp.toPx()), Size(iw * 0.8f, size.height - 16.dp.toPx()), CornerRadius(20.dp.toPx()))
            if (NavFx.on("dot")) {
                drawCircle(glowCol.copy(alpha = 0.35f), 7.dp.toPx(), Offset(cx, size.height - 6.dp.toPx()))
                drawCircle(glowCol, 3.dp.toPx(), Offset(cx, size.height - 6.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).onGloballyPositioned { barW = it.size.width.toFloat().coerceAtLeast(1f) }) {
            order.forEach { i -> val (ic, label) = items[i]
                val on = sel == i
                val scale = remember { Animatable(1f) }
                val spin = remember { Animatable(0f) }
                val ring = remember { Animatable(1f) }
                LaunchedEffect(on) {
                    if (!on) return@LaunchedEffect
                    if (NavFx.on("ripple")) { ring.snapTo(0f); ring.animateTo(1f, tween(NavFx.ms(650), easing = LinearEasing)) }
                }
                LaunchedEffect(on) {
                    if (on && NavFx.on("bounce")) { scale.animateTo(1.3f, tween(NavFx.ms(110))); scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium)) }
                }
                LaunchedEffect(on) {
                    if (on && NavFx.on("icon")) { spin.snapTo(0f); spin.animateTo(1f, tween(NavFx.ms(700))) }
                }
                Column(Modifier.weight(1f)
                    .graphicsLayer { if (dragTab == i) { translationX = dragX; scaleX = 1.1f; scaleY = 1.1f } }
                    .pointerInput(i, order) {
                        if (i == 4) return@pointerInput
                        detectDragGesturesAfterLongPress(onDragStart = { dragTab = i; dragX = 0f; hpf.performHapticFeedback(HapticFeedbackType.LongPress) },
                            onDragEnd = { dragTab = -1; dragX = 0f }, onDragCancel = { dragTab = -1; dragX = 0f }) { ch, d ->
                            ch.consume(); dragX += d.x
                            val slot = barW / order.size; val cur = order.indexOf(i)
                            if (dragX > slot / 2 && cur < order.size - 2) { Prefs.navOrder.value = moved(order.dropLast(1), cur, cur + 1).joinToString(","); dragX -= slot; hpf.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            else if (dragX < -slot / 2 && cur > 0) { Prefs.navOrder.value = moved(order.dropLast(1), cur, cur - 1).joinToString(","); dragX += slot; hpf.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                    }
                    .clip(RoundedCornerShape(16.dp)).clickable(remember { MutableInteractionSource() }, null) {
                    if (Prefs.navHaptic.value && Prefs.haptics.value) hpf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    act.tab.intValue = i
                }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val iconFx = on && NavFx.on("icon")
                    val p = spin.value
                    Box(Modifier
                        .drawBehind {
                            if (on && NavFx.on("glow")) drawCircle(Brush.radialGradient(listOf(glowCol.copy(alpha = 0.55f), Color.Transparent), center, size.maxDimension * 0.75f), size.maxDimension * 0.75f)
                            if (on && !NavFx.on("slide")) drawRoundRect(th.accent.copy(alpha = if (iconFx) 0.32f else 0.18f), cornerRadius = CornerRadius(15.dp.toPx()))
                            if (on && NavFx.on("ripple") && ring.value < 1f) drawCircle(glowCol.copy(alpha = (1 - ring.value) * 0.7f), size.maxDimension * (0.3f + ring.value * 0.9f), style = Stroke(3.dp.toPx()))
                            if (on && NavFx.on("streak")) drawEdge(0, clock, 15.dp.toPx(), listOf(glowCol, th.accent), 2.dp.toPx(), 1f, 1.4f * Prefs.fxSpeed.value)
                            if (iconFx && i == 1 && p < 1f) for (k in 0..2) { val f = ((p * 1.5f + k * 0.25f) % 1f)   // Radio: sóng phát ra
                                drawArc(glowCol.copy(alpha = 1 - f), -60f, 120f, false, Offset(center.x - size.height * (0.4f + f), center.y - size.height * (0.4f + f)), Size(size.height * (0.8f + 2 * f), size.height * (0.8f + 2 * f)), style = Stroke(2.dp.toPx())) }
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .graphicsLayer {
                            scaleX = scale.value; scaleY = scale.value
                            if (iconFx) when (i) {
                                0 -> rotationZ = p * 360f                                       // Thư Viện: đĩa xoay một vòng
                                2 -> rotationZ = sin(p * PI.toFloat() * 6) * 14f * (1 - p)       // Podcast: micro rung nhẹ
                                3 -> { val k = 1f + sin(p * PI.toFloat()) * 0.18f; scaleY = scale.value * k }   // Chỉnh Âm: nhún
                                4 -> rotationZ = p * 180f
                            }
                        }) { G(ic, if (on) th.accent else th.muted, 22.dp) }
                    val showLabel = !NavFx.on("label") || on
                    AnimatedVisibility(showLabel, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Text(label, color = if (on) th.accent else th.muted, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Màn hình mở app: 5 kiểu + Ngẫu Nhiên, theo phong cách Pixel mới (icon động, nở ra thành app). */
object SplashFx {
    val names = listOf("Icon Blooms Open" to "Icon Nở Ra", "Disc Spins In" to "Đĩa Quay Vào", "Music Wave Wake-Up" to "Sóng Nhạc Đánh Thức",
        "Morphing Shape" to "Hình Khối Biến Hình", "Album Cover Colour" to "Theo Màu Ảnh Bìa", "Random" to "Ngẫu Nhiên", "Headphones Wake-Up" to "Tai Nghe Đánh Thức",
        // 0.9.12
        "Neon Sign Lights Up" to "Đèn Neon Bật Sáng", "Cassette Reels" to "Băng Cassette Kéo Băng", "VU Needles Jump" to "Kim VU Bật Lên",
        "Stage Curtain" to "Màn Nhung Sân Khấu", "Laser Draws The Logo" to "Laser Quét Logo", "8-bit Pixels" to "Pixel 8-bit Ghép Hình",
        "Falling Snow (Christmas)" to "Tuyết Rơi (Giáng Sinh)", "Fireworks (Tết)" to "Pháo Hoa (Tết)")
    const val RANDOM = 5
    /** Order shown in Settings: Random (the default from 0.9.12) first. */
    val order = listOf(5, 6, 0, 1, 2, 3, 4, 7, 8, 9, 10, 11, 12, 13, 14)
    /** What "Random" picks from: snow only in the Christmas season, fireworks only around Tết. */
    fun randomStyle(): Int {
        val s = try { Looks.season() } catch (_: Exception) { null }
        val l = mutableListOf(0, 1, 2, 3, 4, 6, 7, 8, 9, 10, 11, 12)
        if (s == "xmas") l += 13; if (s == "tet") l += 14
        return l.random()
    }
    var slowK = 1   // emulator test only: play the opening slowly so screenshots can catch each step
    val sounds = listOf("Off" to "Tắt", "Warm Chord" to "Hợp Âm Ấm", "Needle On Vinyl" to "Kim Đặt Đĩa Than", "Soft Drums" to "Nhịp Trống Nhẹ", "Christmas Bells" to "Chuông Giáng Sinh", "Lion Dance Drum" to "Trống Múa Lân",
        // 0.9.12 (made in tools/make_splash_sounds.py)
        "Cassette Play Key" to "Bấm Nút Play Cassette", "Tuning The Radio" to "Dò Đài Radio", "One Đàn Tranh Note" to "Đàn Tranh Một Nốt",
        "Guitar Strum" to "Quẹt Hợp Âm Guitar", "Tube Amp Warming Up" to "Bật Ampli Đèn", "Random" to "Ngẫu Nhiên")
    const val SOUND_RANDOM = 11
    /** Order shown in Settings: Random first, Off last. */
    val soundOrder = listOf(11, 1, 2, 3, 6, 7, 8, 9, 10, 4, 5, 0)
    /** Christmas bells only in the Christmas season, the lion-dance drum only around Tết. */
    fun randomSound(): Int {
        val s = try { Looks.season() } catch (_: Exception) { null }
        val l = mutableListOf(1, 2, 3, 6, 7, 8, 9, 10)
        if (s == "xmas") l += 4; if (s == "tet") l += 5
        return l.random()
    }
    fun soundName(i: Int) = sounds.getOrNull(i)?.let { t(it.first, it.second) } ?: ""
    private var player: android.media.MediaPlayer? = null
    /** The short opening sound: not in silent / vibrate mode and not over music that is already playing. */
    fun playSound(ctx: android.content.Context, kindIn: Int = Prefs.splashSound.value, preview: Boolean = false) {
        if (kindIn <= 0) return
        val kind = if (kindIn == SOUND_RANDOM) randomSound() else kindIn
        try {
            val am = ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
            // 0.9.13: follow the phone – silent / vibrate / Do Not Disturb = no sound; loudness follows the notification volume
            val nm = ctx.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val dnd = android.os.Build.VERSION.SDK_INT >= 23 && nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL &&
                nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            if (!preview && (am.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL || dnd || Core.playing.value || am.isMusicActive ||
                    am.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION) == 0)) return
            val res = when (kind) { 2 -> com.tomstechsolutions.jukebox.R.raw.splash_vinyl; 3 -> com.tomstechsolutions.jukebox.R.raw.splash_drum; 4 -> com.tomstechsolutions.jukebox.R.raw.splash_bells; 5 -> com.tomstechsolutions.jukebox.R.raw.splash_lion
                6 -> com.tomstechsolutions.jukebox.R.raw.splash_cassette; 7 -> com.tomstechsolutions.jukebox.R.raw.splash_tune; 8 -> com.tomstechsolutions.jukebox.R.raw.splash_dantranh
                9 -> com.tomstechsolutions.jukebox.R.raw.splash_guitar; 10 -> com.tomstechsolutions.jukebox.R.raw.splash_amp; else -> com.tomstechsolutions.jukebox.R.raw.splash_warm }
            player?.release()
            val attrs = android.media.AudioAttributes.Builder().setUsage(if (preview) android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION else android.media.AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            player = android.media.MediaPlayer.create(ctx, res, attrs, am.generateAudioSessionId())?.apply {
                val v = Prefs.splashVol.value.coerceIn(0f, 1f); setVolume(v, v)
                setOnCompletionListener { it.release(); if (player === it) player = null }
                start()
            }
        } catch (_: Exception) { }
    }
    fun name(i: Int) = names.getOrNull(i)?.let { t(it.first, it.second) } ?: ""
}

@Composable
fun AnimatedSplash(styleIn: Int, onDone: () -> Unit) {
    val style = remember { if (styleIn == SplashFx.RANDOM) SplashFx.randomStyle() else if (styleIn in 0..14) styleIn else 6 }
    val total = if (style == 6) (if (Prefs.splashFast.value) 1000 else 1500) else if (Prefs.splashFast.value) 950 else 1600
    val ctx = androidx.compose.ui.platform.LocalContext.current
    if (style == 6) { WakeSplash(total * SplashFx.slowK, onDone); return }
    val p = remember { Animatable(0f) }
    val hpf = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        SplashFx.playSound(ctx)
        p.animateTo(0.42f, tween((total * 0.42f * SplashFx.slowK).toInt()))
        if (Prefs.splashHaptic.value && Prefs.haptics.value) hpf.performHapticFeedback(HapticFeedbackType.LongPress)
        p.animateTo(1f, tween((total * 0.58f * SplashFx.slowK).toInt(), easing = LinearEasing))
        onDone()
    }
    val v = p.value
    val bg = if (style == 4) Core.palette.value.map { Color(it) }.let { pc -> listOf(pc[0].darken(0.7f), pc.getOrElse(1) { pc[0] }.darken(0.35f)) } else listOf(NAVY, NAVY_D)
    val corner = screenCorner()
    // phase 1 (0..0.42): the icon appears with a springy bounce; phase 2: it opens into the app
    val pop = if (v < 0.42f) { val f = v / 0.42f; 0.4f + 0.75f * f - 0.15f * sin(f * PI.toFloat()) * (1 - f) + sin(f * PI.toFloat() * 2.5f) * 0.12f * (1 - f) } else 1f
    val open = ((v - 0.42f) / 0.58f).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = if (style == 1) 1f - open else 1f }) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(bg))
            val c = center; val maxR = kotlin.math.hypot(size.width, size.height) / 2
            when (style) {
                2 -> {                                                  // rings, then light around the screen
                    for (k in 0..2) { val f = ((v * 2.2f - k * 0.18f).coerceIn(0f, 1f)); if (f > 0f && f < 1f) drawCircle(ORANGE.copy(alpha = 1 - f), 60.dp.toPx() + f * size.minDimension * 0.6f, c, style = Stroke(3.dp.toPx())) }
                    if (v > 0.3f) drawEdge(0, v * 6f, corner.toPx(), listOf(SKY, ORANGE), 4.dp.toPx(), (1 - open).coerceIn(0f, 1f), 1.6f)
                }
                3 -> {                                                  // morphing shape behind the icon
                    val k = listOf(0f, 8f, 5f, 4f)[((v * 8).toInt()) % 4]; val r0 = 78.dp.toPx() * pop
                    val path = Path(); for (a in 0..120) { val th0 = a / 120f * 2 * PI.toFloat(); val rr = r0 * (1 + 0.09f * cos(k * th0 + v * 6)); val pt = Offset(c.x + cos(th0) * rr, c.y + sin(th0) * rr); if (a == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                    path.close(); drawPath(path, SKY.copy(alpha = 0.3f))
                }
                1 -> for (k in 0 until 6) {                             // music notes rising
                    val f = ((v * 1.6f + k * 0.17f) % 1f); val x = c.x + (k - 2.5f) * 26.dp.toPx(); val y = c.y + 40.dp.toPx() - f * 160.dp.toPx()
                    drawCircle(ORANGE.copy(alpha = 1 - f), 5.dp.toPx(), Offset(x, y)); drawLine(ORANGE.copy(alpha = 1 - f), Offset(x + 5.dp.toPx(), y), Offset(x + 5.dp.toPx(), y - 16.dp.toPx()), 2.dp.toPx())
                }
                7 -> {                                                  // neon sign: flickers, then a steady glow
                    val a = flick(v)
                    val w0 = 140.dp.toPx(); val h0 = 30.dp.toPx(); val ty = c.y + 62.dp.toPx()
                    for (k in 3 downTo 0) drawRoundRect(NEON_PINK.copy(alpha = a * (0.10f + 0.22f * (3 - k) / 3f)), Offset(c.x - w0 - k * 6, ty - h0 - k * 6),
                        androidx.compose.ui.geometry.Size((w0 + k * 6) * 2, (h0 + k * 6) * 2), androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()), style = Stroke(3.dp.toPx() + k * 3))
                    drawCircle(Brush.radialGradient(listOf(NEON_PINK.copy(alpha = 0.25f * a), Color.Transparent), c, 140.dp.toPx()), 140.dp.toPx(), c)
                }
                8 -> {                                                  // cassette: body and two turning reels
                    val bw = 150.dp.toPx(); val bh = 92.dp.toPx(); val by = c.y + 30.dp.toPx()
                    drawRoundRect(Color(0xFF26343E), Offset(c.x - bw, by - bh), androidx.compose.ui.geometry.Size(bw * 2, bh * 2), androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()))
                    drawRoundRect(Color(0xFF3B4C58), Offset(c.x - bw * 0.7f, by - bh * 0.35f), androidx.compose.ui.geometry.Size(bw * 1.4f, bh * 0.7f), androidx.compose.ui.geometry.CornerRadius(30.dp.toPx()))
                    for (side in listOf(-1f, 1f)) { val rc = Offset(c.x + side * bw * 0.46f, by); val r = 24.dp.toPx()
                        drawCircle(Color(0xFF6B4A2E), r * (if (side < 0) 1.25f - v * 0.4f else 0.85f + v * 0.4f), rc)
                        drawCircle(Color.White, r * 0.55f, rc)
                        for (k in 0 until 6) { val an = v * 12f * side + k * PI.toFloat() / 3; drawLine(Color(0xFF26343E), rc, Offset(rc.x + cos(an) * r * 0.5f, rc.y + sin(an) * r * 0.5f), 3.dp.toPx()) } }
                }
                9 -> {                                                  // two VU meters, needles jump with the start
                    val mw = 120.dp.toPx(); val mh = 70.dp.toPx(); val my = c.y + 196.dp.toPx()
                    for ((n, side) in listOf(0 to -1f, 1 to 1f)) { val mc = Offset(c.x + side * (mw * 0.55f), my)
                        drawRoundRect(Color(0xFFF3E7C6), Offset(mc.x - mw / 2, mc.y - mh), androidx.compose.ui.geometry.Size(mw, mh * 1.2f), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                        drawArc(Color(0xFFB0472E), 200f, 140f, false, Offset(mc.x - mw * 0.4f, mc.y - mh * 0.8f), androidx.compose.ui.geometry.Size(mw * 0.8f, mh * 1.4f), style = Stroke(2.dp.toPx()))
                        val swing = (sin(v * 22f + n * 1.7f) * 0.5f + 0.5f) * (1 - open) * min(1f, v * 4f)
                        val an = (-140f + 100f * swing) * PI.toFloat() / 180f
                        drawLine(Color(0xFF1A1A1A), mc, Offset(mc.x + cos(an) * mh * 0.9f, mc.y + sin(an) * mh * 0.9f), 2.dp.toPx()) }
                }
                10 -> {                                                 // red velvet curtain; opens instead of the bloom
                    val half = size.width / 2
                    val cover = if (open > 0f) half * (1 - open) * 0.62f else half * 0.62f
                    for (side in listOf(0, 1)) { val x0 = if (side == 0) 0f else size.width - cover
                        drawRect(Brush.horizontalGradient(listOf(Color(0xFF7A0E14), Color(0xFFB71C25), Color(0xFF7A0E14)), x0, x0 + cover.coerceAtLeast(1f), androidx.compose.ui.graphics.TileMode.Repeated),
                            Offset(x0, 0f), androidx.compose.ui.geometry.Size(cover, size.height))
                        for (k in 0 until 6) { val fx = x0 + cover * k / 6f; drawLine(Color(0x55000000), Offset(fx, 0f), Offset(fx, size.height), 2.dp.toPx()) } }
                    drawRect(Color(0xFF8E1219), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 26.dp.toPx() * (1 - open)))
                }
                11 -> {                                                 // lasers from the corners draw a ring around the logo
                    val r0 = 84.dp.toPx(); val sweep = min(1f, v / 0.42f) * 360f
                    val an = (sweep - 90f) * PI.toFloat() / 180f; val tip = Offset(c.x + cos(an) * r0, c.y + sin(an) * r0)
                    val la = (1 - open).coerceIn(0f, 1f)
                    for ((cx, cy) in listOf(0f to 0f, size.width to 0f, 0f to size.height, size.width to size.height))
                        drawLine(LASER.copy(alpha = 0.55f * la), Offset(cx, cy), tip, 2.dp.toPx())
                    drawArc(LASER.copy(alpha = la), -90f, sweep, false, Offset(c.x - r0, c.y - r0), androidx.compose.ui.geometry.Size(r0 * 2, r0 * 2), style = Stroke(4.dp.toPx()))
                    drawCircle(Color.White.copy(alpha = la), 5.dp.toPx(), tip)
                }
                12 -> {                                                 // 8-bit pixels fly in and build a frame around the logo
                    val cell = 12.dp.toPx(); val n = 13; val f = min(1f, v / 0.42f)
                    for (i in 0 until n) for (j in 0 until n) { if (i in 1 until n - 1 && j in 1 until n - 1) continue
                        val tx = c.x + (i - n / 2f) * cell; val ty = c.y + (j - n / 2f) * cell
                        val sx = hash(i, j) * size.width; val sy = hash(j, i + 7) * size.height
                        val k = ((f - hash(i + 3, j) * 0.5f) / 0.5f).coerceIn(0f, 1f)
                        drawRect((if ((i + j) % 2 == 0) ORANGE else SKY).copy(alpha = 1 - open), Offset(sx + (tx - sx) * k, sy + (ty - sy) * k), androidx.compose.ui.geometry.Size(cell * 0.9f, cell * 0.9f)) }
                }
                13 -> for (k in 0 until 70) {                           // snow
                    val x = hash(k, 1) * size.width + sin(v * 6f + k) * 12.dp.toPx(); val y = ((hash(k, 2) + v * (0.5f + hash(k, 3))) % 1f) * size.height
                    drawCircle(Color.White.copy(alpha = 0.6f + 0.4f * hash(k, 4)), (2f + hash(k, 5) * 3f).dp.toPx(), Offset(x, y))
                }
                14 -> for (b in 0 until 4) {                            // fireworks bursts
                    val t0 = b * 0.14f; val f = ((v - t0) / 0.45f); if (f <= 0f || f >= 1f) continue
                    val bc = Offset(size.width * (0.2f + 0.6f * hash(b, 9)), size.height * (0.18f + 0.3f * hash(b, 8)))
                    val col = listOf(Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF48B0C8), Color(0xFFFF8A1E))[b]
                    for (k in 0 until 18) { val an = k / 18f * 2 * PI.toFloat(); val rr = f * 90.dp.toPx()
                        drawCircle(col.copy(alpha = 1 - f), 3.dp.toPx(), Offset(bc.x + cos(an) * rr, bc.y + sin(an) * rr + f * f * 30.dp.toPx())) }
                }
                else -> drawCircle(Brush.radialGradient(listOf(ORANGE.copy(alpha = 0.35f), Color.Transparent), c, 150.dp.toPx() * pop), 150.dp.toPx() * pop, c)
            }
            // the "bloom": a growing hole shows the app underneath (the curtain opens its own way)
            if (open > 0f && style == 10) { val half = size.width / 2; val cover = half * (1 - open) * 0.62f
                drawRect(Color.Black, Offset(cover, 26.dp.toPx() * (1 - open)), androidx.compose.ui.geometry.Size((size.width - cover * 2).coerceAtLeast(0f), size.height), blendMode = BlendMode.Clear) }
            else if (open > 0f && style != 1) drawCircle(Color.Black, maxR * open * open, c, blendMode = BlendMode.Clear)
        }
        val fl = if (style == 7) flick(v) else 1f
        val iconAlpha = (if (style == 1) 1f - open else (1f - open * 1.6f).coerceIn(0f, 1f)) * fl
        val iconScale = if (style == 1) pop * (1f - open * 0.6f) else pop * (1f + open * 1.4f)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            Image(painterResource(R.drawable.app_logo), null, Modifier.size(120.dp).graphicsLayer {
                scaleX = iconScale; scaleY = iconScale; alpha = iconAlpha
                rotationZ = if (style == 1) v * 360f else 0f
                translationY = if (style == 1) open * 300f else 0f
            })
            Spacer(Modifier.height(16.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = SKY)) { append("TOM'S ") }
                withStyle(SpanStyle(color = ORANGE)) { append("JUKEBOX") }
            }, fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { alpha = (min(1f, v * 3f) - open * 2f).coerceIn(0f, 1f) * fl })
            Text("Focus On One Thing And Do It Well", color = SPLASH_TEXT, fontSize = 13.sp, modifier = Modifier.graphicsLayer { alpha = (min(1f, v * 2.5f - 0.3f) - open * 2f).coerceIn(0f, 1f) })
        }
    }
}

/** "Tai Nghe Đánh Thức": the headband is drawn left to right, the ear cups appear, the 5 bars jump with the opening
 *  sound, TOM'S then JUKEBOX fade in, then the screen opens into the app. */
@Composable
private fun WakeSplash(total: Int, onDone: () -> Unit) {
    // Android 12+ already drew the headphones in its own splash, so carry on from there instead of starting again
    val start = if (android.os.Build.VERSION.SDK_INT >= 31) 0.5f else 0f
    val p = remember { Animatable(start) }
    val hpf = LocalHapticFeedback.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        SplashFx.playSound(ctx)
        if (start < 0.5f) p.animateTo(0.5f, tween((total * (0.5f - start)).toInt(), easing = LinearEasing))
        if (Prefs.splashHaptic.value && Prefs.haptics.value) hpf.performHapticFeedback(HapticFeedbackType.LongPress)
        p.animateTo(0.8f, tween((total * 0.3f).toInt(), easing = LinearEasing))
        p.animateTo(1f, tween((total * 0.2f).toInt()))
        onDone()
    }
    val v = p.value
    val open = ((v - 0.8f) / 0.2f).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(ICON_NAVY2, ICON_NAVY)))
            val c = center
            // glow pulses with the bars once they are on
            if (v > 0.35f) drawCircle(Brush.radialGradient(listOf(ORANGE.copy(alpha = 0.22f * (1 - open)), Color.Transparent), c, 170.dp.toPx()), 170.dp.toPx(), c)
            if (open > 0f) drawCircle(Color.Black, kotlin.math.hypot(size.width, size.height) / 2 * open * open, c, blendMode = BlendMode.Clear)
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            JukeLogo(190.dp, Modifier.graphicsLayer { val k = 1f + open * 1.2f; scaleX = k; scaleY = k; alpha = (1f - open * 1.6f).coerceIn(0f, 1f) },
                always = true, circle = false, wake = { (v / 0.5f) }, textIn = { (v - 0.5f) / 0.25f })
            Spacer(Modifier.height(4.dp))
            Text("Focus On One Thing And Do It Well", color = SPLASH_TEXT, fontSize = 13.sp,
                modifier = Modifier.graphicsLayer { alpha = ((v - 0.65f) / 0.15f).coerceIn(0f, 1f) * (1f - open * 2f).coerceIn(0f, 1f) })
        }
    }
}

private val NEON_PINK = Color(0xFFFF4FA3)
private val LASER = Color(0xFF39FF88)
/** Neon tube switching on: a few flickers in the first part, then steady. */
private fun flick(v: Float): Float = if (v > 0.32f) 1f else when (((v * 50).toInt()) % 5) { 0 -> 0.15f; 2 -> 0.5f; else -> 1f }
/** Repeatable 0..1 "random" number for positions. */
private fun hash(i: Int, k: Int): Float { val x = kotlin.math.sin(i * 12.9898f + k * 78.233f) * 43758.547f; return x - kotlin.math.floor(x) }
