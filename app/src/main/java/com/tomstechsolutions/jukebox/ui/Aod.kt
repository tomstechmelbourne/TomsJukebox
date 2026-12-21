package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.graphics.compositeOver

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Net
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * 0.9.11 – Mặt đồng hồ kiểu AOD for Màn Hình Chờ Khi Sạc and the Tom's Jukebox lock screen.
 * The faces are the demo's own canvas code (assets/aod/aod.html, made by tools/make_aod.py) in a WebView, fed with
 * the real song, music levels, weather (Open-Meteo, Deanside) and the goat style Tom picks.
 */
object AodFaces {
    data class Face(val key: String, val en: String, val vi: String, val group: String)
    val list: List<Face> = buildList {
        add(Face("classic", "Classic (cover + big buttons)", "Cổ Điển (ảnh bìa + nút to)", "basic"))
        listOf("Flip Clock" to "Đồng Hồ Lật", "Rings" to "Đồng Hồ Đồng Tâm", "Clock In Words" to "Đồng Hồ Bằng Chữ", "Starry Sky + Moon Phase" to "Trời Sao + Tuần Trăng",
            "Solar System" to "Hệ Mặt Trời", "Eclipse" to "Nhật Thực", "Retro 8-bit" to "Retro 8-bit").forEachIndexed { i, (e, v) -> add(Face("b:$i", e, v, "basic")) }
        listOf("Advent Wreath" to "Vòng Hoa Mùa Vọng" to "xmas", "Holy Night Manger" to "Hang Đá Đêm Thánh" to "xmas", "Snow Globe" to "Quả Cầu Tuyết" to "xmas",
            "Lit Christmas Tree" to "Cây Thông Đèn Màu" to "xmas", "Aussie Christmas" to "Giáng Sinh Ở Úc" to "xmas",
            "New Year's Eve Countdown" to "Đếm Ngược Giao Thừa" to "tet", "Yellow Apricot, Year Of The Goat" to "Mai Vàng Năm Đinh Mùi" to "tet",
            "Tết Tear-Off Calendar" to "Lịch Bloc Tết" to "tet", "New Year's Eve Fireworks" to "Pháo Hoa Giao Thừa" to "tet", "Lucky Money & Bánh Tét" to "Lì Xì & Bánh Tét" to "tet",
            "Our Tết Corner" to "Góc Tết Nhà Mình" to "tet", "Real Moon" to "Trăng Thật" to "sky", "Real Sun · Moon At Night" to "Mặt Trời Thật · Tối Thành Trăng" to "sky",
            "Sky With The Weather" to "Bầu Trời Theo Thời Tiết" to "sky", "Southern Sky" to "Sao Nam Bán Cầu" to "sky",
        ).forEachIndexed { i, (n, g) -> add(Face("b2:$i", n.first, n.second, g)) }
        listOf("Flower Boats" to "Chợ Hoa Trên Bến Dưới Thuyền", "The Calligrapher" to "Ông Đồ Cho Chữ", "Folk Tết Pictures" to "Tranh Tết Dân Gian",
            "Seeing Off The Kitchen Gods" to "Đưa Ông Táo Về Trời", "Stripping The Apricot Leaves" to "Lặt Lá Mai", "Bánh Tét Pot, Night 30" to "Nồi Bánh Tét Đêm 30",
            "Old Saigon Tết Market" to "Chợ Tết Sài Gòn Xưa", "Bầu Cua Cá Cọp" to "Bầu Cua Cá Cọp", "Offering For The Ancestors" to "Mâm Cơm Cúng Ông Bà",
            "Golden Goat Đinh Mùi" to "Dê Vàng Đinh Mùi", "Tết Day By Day (changes by itself)" to "Lịch Tết Theo Ngày (tự đổi theo ngày)",
        ).forEachIndexed { i, (e, v) -> add(Face("b3:$i", e, v, "tet")) }
        add(Face("d:2", "Bethlehem Night", "Đêm Thánh Bê-lem", "xmas"))
        add(Face("d:3", "Bethlehem Night – Battery Saver", "Đêm Thánh Bê-lem – Tiết Kiệm Pin", "xmas"))
        // 0.9.15 – tab K: 3D clocks and the Earth
        listOf("3D Raised Numbers" to "Số Nổi 3D", "Real 3D Moon" to "Trăng 3D Thật", "Turning Earth · Real Day & Night" to "Trái Đất Xoay · Ngày Đêm Thật",
            "Seen From Australia · Two Places" to "Nhìn Từ Úc · Hai Nơi", "Neon Dot Globe" to "Địa Cầu Chấm Neon", "Earth With The Music" to "Trái Đất Theo Nhạc",
        ).forEachIndexed { i, (e, v) -> if (i != 3 && i != 5) add(Face("k:$i", e, v, if (i < 2) "3d" else "earth")) }   // 0.9.16: bỏ Hai Nơi + Trái Đất Theo Nhạc (như Tom's Car #478)
    }
    fun name(key: String) = list.firstOrNull { it.key == key }?.let { t(it.en, it.vi) } ?: key
    val goats = listOf("side" to t("Side View", "Dê Nhìn Ngang"), "cute" to t("Cartoon Kid", "Dê Con Hoạt Hình"), "gold" to t("Golden Mascot", "Dê Vàng Linh Vật"), "paper" to t("Red Paper Cut", "Dê Cắt Giấy Đỏ"))

    /** The face to show now: Tom's pick, or – with "Theo Dịp" on – Đêm Thánh Bê-lem 1–26/12 and Lịch Tết Theo Ngày around Tết. */
    fun current(): String {
        val f = Prefs.standbyFace.value
        if (Prefs.standbyFaceSeason.value) when (Looks.season(Calendar.getInstance())) { "xmas" -> return "d:2"; "tet" -> return "b3:10" }
        return f
    }
}

/** Data the faces read every frame (called from the WebView's own thread). */
object AodBridge {
    @Volatile var wx = "sun"; @Volatile var temp: Double? = null
    @JavascriptInterface fun state(): String = try {
        val o = JSONObject()
        val radio = Core.kind.value == "radio"
        o.put("title", if (radio && Core.radioSong.value.isNotBlank()) Core.radioSong.value else Core.title.value)
        o.put("artist", if (radio) Core.title.value.takeIf { Core.radioSong.value.isNotBlank() } ?: "" else Core.artist.value)
        o.put("playing", Core.playing.value)
        if (Core.realLevels && Core.playing.value) o.put("levels", JSONArray().apply { Core.levels.value.forEach { put(it.toDouble()) } })
        o.put("beatAge", System.currentTimeMillis() - Core.beat.longValue)
        o.put("wx", wx); temp?.let { o.put("temp", it) }
        o.put("goat", Prefs.goatStyle.value)
        o.toString()
    } catch (_: Exception) { "{}" }
}

/** Real weather for "Bầu Trời Theo Thời Tiết": Open-Meteo (free, no key), Deanside, every 30 minutes while a face shows. */
object AodWeather {
    private var at = 0L
    suspend fun refresh() = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - at < 30 * 60_000L) return@withContext
        try {
            val o = JSONObject(Net.get("https://api.open-meteo.com/v1/forecast?latitude=-37.73&longitude=144.75&current=weather_code,temperature_2m", 10000)).getJSONObject("current")
            val c = o.optInt("weather_code", 0)
            AodBridge.wx = when (c) { 0, 1 -> "sun"; 2, 3 -> "cloud"; 45, 48 -> "fog"; in 95..99 -> "storm"; in 51..86 -> "rain"; else -> "cloud" }
            AodBridge.temp = o.optDouble("temperature_2m").takeIf { !it.isNaN() }
            at = System.currentTimeMillis()
        } catch (_: Exception) { }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AodWeb(face: String, modifier: Modifier = Modifier) {
    // 0.9.18: "Mặt Trời Thật" is now the real sky (Tom's Car way): NASA sun by day, sunset, then the 3D moon and the southern stars at night
    if (face == "b2:12") { MoonSunWeb("mode=sky&clock=1", modifier); return }
    LaunchedEffect(face) { while (true) { if (face == "b2:13") AodWeather.refresh(); delay(60_000) } }
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.mediaPlaybackRequiresUserGesture = true
            // 0.9.16: the page is served as https://appassets.androidplatform.net/assets/aod/ so it can read its own pictures (Earth faces)
            val loader = androidx.webkit.WebViewAssetLoader.Builder().addPathHandler("/assets/", androidx.webkit.WebViewAssetLoader.AssetsPathHandler(ctx)).build()
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) = loader.shouldInterceptRequest(request.url)
            }
            isVerticalScrollBarEnabled = false; isHorizontalScrollBarEnabled = false
            addJavascriptInterface(AodBridge, "JB")
            loadUrl("https://appassets.androidplatform.net/assets/aod/aod.html?f=$face")
            tag = face
        }
    }, update = { w -> if (w.tag != face) { w.tag = face; w.evaluateJavascript("setFace('$face')", null) } }, onRelease = { it.destroy() })
}

/** Màn Hình Chờ with a clock face: tap shows the buttons for 6 seconds (play, next, sleep, next face, close). */
@Composable
fun AodStandby(th: JTheme, onClose: (() -> Unit)?, onSleep: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(show, tick) { if (show) { delay(6000); show = false } }
    val face = AodFaces.current()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AodWeb(face, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { show = !show; tick++ })
        if (show) Row(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 24.dp)
            .clip(RoundedCornerShape(40.dp)).background(Color(0xCC111417)).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Gl.prev, Color.White, 34.dp) { Core.prev(); tick++ }
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).clickable { Core.toggle(); tick++ }, contentAlignment = Alignment.Center) {
                G(if (Core.playing.value) Gl.pause else Gl.play, Color.White, 30.dp) }
            IconBtn(Gl.next, Color.White, 34.dp) { Core.next(); tick++ }
            IconBtn(Gl.timer, if (Core.sleepMode.value != "NONE") ORANGE else Color.White, 28.dp) { onSleep() }
            Text("⟳", color = Color.White, fontSize = 24.sp, modifier = Modifier.clickable {
                val keys = AodFaces.list.map { it.key }; Prefs.standbyFaceSeason.value = false
                Prefs.standbyFace.value = keys[(keys.indexOf(Prefs.standbyFace.value) + 1) % keys.size]; tick++ }.padding(6.dp))
            if (onClose != null) IconBtn(Gl.close, Color.White, 28.dp) { onClose() }
        }
    }
}

/** Picker: list of faces by group, each opens a full-screen preview. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun AodFacePicker(th: JTheme, onDismiss: () -> Unit) {
    var preview by remember { mutableStateOf<String?>(null) }
    val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.86f).dp
    Dialog(onDismissRequest = onDismiss) {
        // 0.9.12: solid background (the theme's card colour is see-through), list scrolls, "Done" on its own bar
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).clip(RoundedCornerShape(20.dp)).background(dialogSurface(th))) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = 16.dp)) {
                item {
                    Text(t("Clock Face", "Mặt Đồng Hồ"), color = th.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                    Text(t("For Standby While Charging and the Tom's Jukebox lock screen. Tap a name to preview, tap the preview to choose.",
                        "Cho Màn Hình Chờ Khi Sạc và màn hình khoá Tom's Jukebox. Bấm tên để coi thử, bấm vô hình coi thử để chọn."), color = th.muted, fontSize = 12.sp)
                    SwitchRow(t("Follow The Season", "Theo Dịp"), th, Prefs.standbyFaceSeason.value,
                        t("1–26 December: Bethlehem Night. 23 tháng Chạp – mùng 10: Tết Day By Day.", "1–26/12: Đêm Thánh Bê-lem. 23 tháng Chạp – mùng 10 Tết: Lịch Tết Theo Ngày.")) { Prefs.standbyFaceSeason.value = it }
                    Text(t("Goat (Year Of The Goat faces)", "Kiểu dê (các mặt năm Đinh Mùi)"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    androidx.compose.foundation.layout.FlowRow { AodFaces.goats.forEach { (k, n) -> Chip(n, Prefs.goatStyle.value == k, th) { Prefs.goatStyle.value = k } } }
                }
                val groups = listOf("basic" to t("Clocks", "Đồng Hồ"), "xmas" to t("Christmas", "Giáng Sinh"), "tet" to t("Tết", "Tết"), "sky" to t("Real Sky", "Trời Thật"), "3d" to "3D", "earth" to t("The Earth", "Trái Đất"))
                groups.forEach { (g, gn) ->
                    item { Text(gn, color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) }
                    items(AodFaces.list.filter { it.group == g }) { f ->
                        val on = Prefs.standbyFace.value == f.key
                        Text((if (on) "✓ " else "") + t(f.en, f.vi), color = if (on) th.accent else th.text, fontSize = 15.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.fillMaxWidth().clickable { if (f.key == "classic") Prefs.standbyFace.value = "classic" else preview = f.key }.padding(vertical = 9.dp))
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
            Box(Modifier.fillMaxWidth().background(dialogSurface(th)).padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.CenterEnd) {
                Btn(t("Done", "Xong"), th, primary = true) { onDismiss() }
            }
        }
    }
    preview?.let { k ->
        Dialog(onDismissRequest = { preview = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AodWeb(k, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().clickable { Prefs.standbyFace.value = k; Prefs.standbyFaceSeason.value = false; preview = null })
                Text(t("Tap to choose · Back to close", "Bấm để chọn · Quay lại để đóng") + "\n" + AodFaces.name(k), color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0x99000000)).padding(10.dp))
            }
        }
    }
}

/** The two manger pictures Tom sent (the ✦ mark cut off), for the Đêm Thánh Bê-lem look and lock screen. */
object Nativity {
    private val cache = arrayOfNulls<ImageBitmap>(2)
    private val small = arrayOfNulls<ImageBitmap>(2)
    fun img(ctx: android.content.Context, i: Int): ImageBitmap? = cache[i] ?: try {
        ctx.assets.open("nat/nat${i + 1}.jpg").use { BitmapFactory.decodeStream(it) }.asImageBitmap().also { cache[i] = it }
    } catch (_: Exception) { null }
    /** A tiny copy: drawn big it looks blurred, cheaply, on every Android version. */
    fun soft(ctx: android.content.Context, i: Int): ImageBitmap? = small[i] ?: try {
        val b = ctx.assets.open("nat/nat${i + 1}.jpg").use { BitmapFactory.decodeStream(it) }
        android.graphics.Bitmap.createScaledBitmap(b, 32, 54, true).asImageBitmap().also { small[i] = it }
    } catch (_: Exception) { null }
    /** Which picture today: they take turns day by day. */
    fun today(): Int = ((System.currentTimeMillis() + java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis())) / 86_400_000L % 2).toInt()
}

/** Lock screen background: the picture of the day, with the star softly breathing with the music. */
@Composable
fun NativityBackground(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val i = Nativity.today()
    Box(modifier) {
        Nativity.img(ctx, i)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        val clock by rememberClock()
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val lv = Core.levels.value; val bass = (lv[0] + lv[1] + lv[2]) / 3f
            // the star sits at the same place in the picture (x 50 %, y 22 % / 12 %) – with crop-to-fill the x stays centred
            val iw = 640f; val ih = 1086f; val s = maxOf(size.width / iw, size.height / ih)
            val oy = (size.height - ih * s) / 2
            val sy = oy + ih * s * (if (i == 0) 0.223f else 0.123f)
            drawContext.canvas.nativeCanvas.let { c -> EdgeFx6.star(c, size.width / 2, sy, 10.dp.toPx(), (0.6f + bass * 0.3f + 0.05f * kotlin.math.sin(clock * 2))) }
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x8C000000), Color.Transparent), 0f, size.height * 0.3f))
        }
    }
}

/** A solid colour for dialogs: the theme's card colour laid on its top colour (cards are see-through in dark themes). */
fun dialogSurface(th: JTheme): Color = if (th.light) Color.White else th.card.compositeOver(th.top).let { if (it.alpha < 1f) it.copy(alpha = 1f) else it }
