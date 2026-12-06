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
import kotlin.math.abs
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.BiasAlignment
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

/** Màn hình mở app (0.9.14): 4 kiểu "Nhoè Rồi Nét" theo kiểu Morphe + Ngẫu Nhiên. Các kiểu cũ đã bỏ cho nhẹ app. */
object SplashFx {
    val names = listOf("Blur To Sharp" to "Nhoè Rồi Nét", "Blur To Sharp + Sound Wave" to "Nhoè Rồi Nét + Sóng Âm",
        "Album Cover Colour" to "Theo Màu Ảnh Bìa", "By Season" to "Theo Dịp", "Random" to "Ngẫu Nhiên")
    const val RANDOM = 4
    /** Order shown in Settings: Random (the default) first. */
    val order = listOf(4, 0, 1, 2, 3)
    fun randomStyle(): Int = listOf(0, 1, 2, 3).random()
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

/**
 * "Nhoè Rồi Nét" (0.9.14, after the Morphe opening Tom liked): the headphones stand still, melt into a soft cloud of light,
 * come back sharp with a neon glow, calm down, then the app fades in. Style 0 A orange · 1 B + the 5 bars jump ·
 * 2 C glow in the colours of the album cover · 3 D Christmas red + green with snow / Tết yellow with mai petals (A on other days).
 * A tap skips it.
 */
@Composable
fun AnimatedSplash(styleIn: Int, onDone: () -> Unit) {
    val style = remember { if (styleIn == SplashFx.RANDOM || styleIn !in 0..3) SplashFx.randomStyle() else styleIn }
    val season = remember { if (style == 3) (try { Looks.season() } catch (_: Exception) { null }) else null }
    val total = (if (Prefs.splashFast.value) 1150 else 1650) * SplashFx.slowK
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val hpf = LocalHapticFeedback.current
    // Android 12+ already showed the still icon in its own splash, so start a little later
    val start = if (android.os.Build.VERSION.SDK_INT >= 31) 0.12f else 0f
    val p = remember { Animatable(start) }
    var done by remember { mutableStateOf(false) }
    fun finish() { if (!done) { done = true; onDone() } }
    LaunchedEffect(Unit) {
        SplashFx.playSound(ctx)
        p.animateTo(0.47f, tween((total * (0.47f - start)).toInt(), easing = LinearEasing))
        if (Prefs.splashHaptic.value && Prefs.haptics.value) hpf.performHapticFeedback(HapticFeedbackType.LongPress)
        p.animateTo(1f, tween((total * 0.53f).toInt(), easing = LinearEasing))
        finish()
    }
    val v = p.value
    fun seg(a: Float, b: Float): Float { val x = ((v - a) / (b - a)).coerceIn(0f, 1f); return if (x < 0.5f) 2 * x * x else 1 - (-2 * x + 2) * (-2 * x + 2) / 2 }
    // timeline (share of the whole): 0–.23 still · .23–.40 melts · .40–.66 sharp + neon · .66–.83 calms · .83–1 app fades in
    val melt = seg(0.23f, 0.40f); val focus = seg(0.40f, 0.66f); val calm = seg(0.66f, 0.83f); val open = seg(0.83f, 1f)
    val blurDp = 26f * melt * (1 - focus)
    val scale = 1f + 0.55f * melt - 0.48f * focus - 0.07f * calm
    val neon = focus * (1 - calm * 0.8f)
    val album = Core.palette.value.map { Color(it) }
    val (glow, glow2) = when {
        style == 2 -> album.getOrElse(0) { SKY } to album.getOrElse(1) { album.getOrElse(0) { SKY } }
        style == 3 && season == "xmas" -> Color(0xFFFF3B3B) to Color(0xFF2FD66B)
        style == 3 && season == "tet" -> Color(0xFFFFD23F) to Color(0xFFFFD23F)
        else -> ORANGE to ORANGE
    }
    val tint = melt * (1 - calm)
    val logoCol = when {
        style == 2 -> lerpC(ORANGE, glow, tint)
        style == 3 && season == "xmas" -> lerpC(ORANGE, Color(0xFFFF5A5A), tint * 0.7f)
        style == 3 && season == "tet" -> lerpC(ORANGE, Color(0xFFFFD23F), tint)
        else -> ORANGE
    }.let { lerpC(it, Color.White, 0.35f * neon) }
    val bars = if (style == 1) {
        val jump = seg(0.53f, 0.62f)
        val tt = v * total / 1000f
        floatArrayOf(0.31f, 0.69f, 1f, 0.69f, 0.31f).mapIndexed { i, b0 ->
            val k = 0.45f + 0.55f * abs(sin(tt * 6.283f * (0.9f + 0.37f * i) + i * 1.3f))
            (b0 * (1 + jump * (k * 1.6f - 0.6f))).coerceIn(0.16f, 1.25f)
        }.toFloatArray()
    } else floatArrayOf(0.31f, 0.69f, 1f, 0.69f, 0.31f)

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - open }
        .pointerInput(Unit) { detectTapGestures { finish() } }) {
        // background + the soft cloud of light behind the logo + snow / petals
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(ICON_NAVY2, ICON_NAVY)))
            val c = Offset(size.width / 2, size.height * 0.46f)
            val cloud = melt * (1 - focus * 0.7f) + neon * 0.35f
            if (cloud > 0.01f) {
                val r = size.minDimension * (0.32f + 0.25f * melt)
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.8f), glow2.copy(alpha = 0.4f), glow2.copy(alpha = 0f)), Offset(c.x - r * 0.25f, c.y), r),
                    r * 1.2f, c, alpha = cloud.coerceIn(0f, 1f))
            }
            if (style == 3 && season != null && v > 0.25f) for (k in 0 until 40) {
                val f = (v - 0.25f) * (0.9f + hash(k, 3) * 0.8f)
                val x = hash(k, 1) * size.width + sin(f * 9f + k) * 10.dp.toPx()
                val y = (hash(k, 2) * 0.7f - 0.1f + f * 0.9f) * size.height
                val r = (3f + hash(k, 4) * 4f).dp.toPx()
                if (season == "xmas") for (a in 0 until 6) {
                    val an = a * PI.toFloat() / 3 + f * 2
                    drawLine(Color.White.copy(alpha = 0.9f), Offset(x, y), Offset(x + cos(an) * r, y + sin(an) * r), 1.2.dp.toPx())
                } else {
                    for (a in 0 until 5) { val an = a * 2 * PI.toFloat() / 5 + f * 3 + k
                        drawCircle(Color(0xFFFFD23F), r * 0.42f, Offset(x + cos(an) * r * 0.55f, y + sin(an) * r * 0.55f)) }
                    drawCircle(Color(0xFFE8590C), r * 0.22f, Offset(x, y))
                }
            }
        }
        // the neon glow: a blurred copy of the logo behind it (Android 12+ can blur; older phones keep the cloud only)
        val logoSize = 240.dp   // about the size of the icon in Android's own splash, so there is no jump
        Box(Modifier.fillMaxSize(), contentAlignment = BiasAlignment(0f, -0.08f)) {
            if (neon > 0.02f && android.os.Build.VERSION.SDK_INT >= 31) Canvas(Modifier.size(logoSize).graphicsLayer {
                scaleX = scale; scaleY = scale; alpha = neon.coerceIn(0f, 1f)
                renderEffect = androidx.compose.ui.graphics.BlurEffect(18.dp.toPx() * neon + 1f, 18.dp.toPx() * neon + 1f, androidx.compose.ui.graphics.TileMode.Decal)
            }) { drawPhones(Offset(size.width / 2, size.height / 2 - size.width * 0.06f), size.width * 0.82f, bars, glow) }
            Canvas(Modifier.size(logoSize).graphicsLayer {
                scaleX = scale; scaleY = scale
                if (blurDp > 0.3f && android.os.Build.VERSION.SDK_INT >= 31)
                    renderEffect = androidx.compose.ui.graphics.BlurEffect(blurDp.dp.toPx(), blurDp.dp.toPx(), androidx.compose.ui.graphics.TileMode.Decal)
                alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 1f else 1f - 0.7f * melt * (1 - focus)
            }) { drawPhones(Offset(size.width / 2, size.height / 2 - size.width * 0.06f), size.width * 0.82f, bars, logoCol) }
        }
    }
}

private fun lerpC(a: Color, b: Color, f: Float): Color { val k = f.coerceIn(0f, 1f)
    return Color(a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k, 1f) }

private val NEON_PINK = Color(0xFFFF4FA3)
private val LASER = Color(0xFF39FF88)
/** Neon tube switching on: a few flickers in the first part, then steady. */
private fun flick(v: Float): Float = if (v > 0.32f) 1f else when (((v * 50).toInt()) % 5) { 0 -> 0.15f; 2 -> 0.5f; else -> 1f }
/** Repeatable 0..1 "random" number for positions. */
private fun hash(i: Int, k: Int): Float { val x = kotlin.math.sin(i * 12.9898f + k * 78.233f) * 43758.547f; return x - kotlin.math.floor(x) }
