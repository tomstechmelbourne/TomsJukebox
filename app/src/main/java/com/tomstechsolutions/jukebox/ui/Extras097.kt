@file:OptIn(ExperimentalLayoutApi::class)

package com.tomstechsolutions.jukebox.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.data.LyricLine
import com.tomstechsolutions.jukebox.data.Lyrics
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.data.Net
import com.tomstechsolutions.jukebox.data.Playlists
import com.tomstechsolutions.jukebox.data.PodStore
import com.tomstechsolutions.jukebox.data.Track
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import kotlin.math.max

/** Which 0.9.7 dialog is open (hosted by AppRoot). */
object X97 {
    val batch = mutableStateOf<List<String>>(emptyList())
    val usb = mutableStateOf<List<String>>(emptyList())
    val usbOpen = mutableStateOf(false)
    val recap = mutableStateOf(false)
    val sync = mutableStateOf(false)
    val skinMaker = mutableStateOf<Int?>(null)     // -1 = new, n = edit custom skin n
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
}

@Composable
fun X97Host(act: MainActivity, th: JTheme) {
    if (X97.batch.value.isNotEmpty()) BatchDialog(act, th, X97.batch.value) { X97.batch.value = emptyList() }
    if (X97.usbOpen.value) UsbDialog(th, X97.usb.value) { X97.usbOpen.value = false; X97.usb.value = emptyList() }
    if (X97.recap.value) RecapDialog(th) { X97.recap.value = false }
    if (X97.sync.value) SyncDialog(th) { X97.sync.value = false }
    X97.skinMaker.value?.let { SkinMakerDialog(th, if (it < 0) null else it) { X97.skinMaker.value = null } }
}

// ======================================================================= settings rows
@Composable
fun SkinExtras(act: MainActivity, th: JTheme) {
    Text(t("LCD / time colour", "Màu màn hình LCD / số giờ"), color = th.text, fontSize = 14.sp)
    FlowRow { SkinArt2.LCD.forEach { (k, en, vi) -> Chip(t(en, vi), Prefs.lcdColour.value == k, th) { Prefs.lcdColour.value = k } } }
    BtnRow {
        Btn(t("Make Your Own Skin…", "Tự Làm Skin…"), th) { X97.skinMaker.value = -1 }
        SkinArt2.customs().forEachIndexed { i, o -> Btn("✎ " + o.optString("name", "?"), th) { X97.skinMaker.value = i } }
    }
    SwitchRow(t("Change Skin With The Time Of Day", "Đổi Skin Theo Giờ (sáng / tối)"), th, Prefs.skinAuto.value) { Prefs.skinAuto.value = it }
    if (Prefs.skinAuto.value) {
        val keys = SkinList.keys + SkinArt2.customs().indices.map { "c:$it" }
        Text(t("Day skin", "Skin ban ngày"), color = th.text, fontSize = 14.sp)
        FlowRow { keys.forEach { k -> Chip(SkinList.name(k), Prefs.skinDay.value == k, th) { Prefs.skinDay.value = k } } }
        Text(t("Night skin", "Skin ban đêm"), color = th.text, fontSize = 14.sp)
        FlowRow { keys.forEach { k -> Chip(SkinList.name(k), Prefs.skinNight.value == k, th) { Prefs.skinNight.value = k } } }
        SliderRow(t("Day starts at", "Ban ngày từ"), th, Prefs.skinDayFrom.value.toFloat(), 4f..11f, 6, "${Prefs.skinDayFrom.value}:00") { Prefs.skinDayFrom.value = it.toInt() }
        SliderRow(t("Night starts at", "Ban đêm từ"), th, Prefs.skinNightFrom.value.toFloat(), 16f..22f, 5, "${Prefs.skinNightFrom.value}:00") { Prefs.skinNightFrom.value = it.toInt() }
    }
}

@Composable
fun Extras097(act: MainActivity, th: JTheme) {
    val ctx = LocalContext.current
    Sec(t("Sound Output", "Âm Thanh Ra"), th, "Âm Thanh Ra") {
        Card(th) {
            Text(t("Now: ", "Đang ra: ") + OutputSwitch.current(ctx), color = th.text)
            Row { Btn(t("Choose Speaker / Headphones…", "Chọn Loa / Tai Nghe…"), th, primary = true) { OutputSwitch.show(ctx) } }
            SwitchRow(t("Bit-Perfect Through A USB DAC", "Âm Thanh Nguyên Gốc Qua DAC USB"), th, Prefs.usbDac.value,
                if (Build.VERSION.SDK_INT >= 34) t("For a DAC plugged into the USB-C port. The phone's own mixer is skipped while it's in use.",
                    "Dành cho DAC cắm vào cổng USB-C. Bỏ qua bộ trộn của điện thoại khi đang dùng DAC.")
                else t("Needs Android 14 or newer.", "Cần Android 14 trở lên.")) { Prefs.usbDac.value = it; Toasts.show(UsbDac.apply(ctx)) }
        }
    }
    Sec(t("Floating Lyrics", "Lời Bài Hát Nổi"), th, "Lời Bài Hát Nổi") {
        Card(th) {
            SwitchRow(t("Lyrics Over Other Apps", "Lời Bài Hát Nổi Trên Màn Hình"), th, Prefs.deskLyrics.value,
                t("A line of lyrics floats over other apps. Drag it up or down. Android asks once for \"Display over other apps\".",
                    "Một dòng lời bài hát nổi trên các app khác. Kéo lên xuống để dời chỗ. Android sẽ hỏi một lần quyền \"Hiển thị trên ứng dụng khác\".")) {
                Prefs.deskLyrics.value = it; LyricsOverlay.update(ctx)
            }
            SliderRow(t("Text size", "Cỡ chữ"), th, Prefs.deskLyricsSize.value, 14f..40f, label = "${Prefs.deskLyricsSize.value.toInt()}") { Prefs.deskLyricsSize.value = it; LyricsOverlay.restyle() }
        }
    }
    Sec(t("Library Helpers", "Tiện Ích Thư Viện"), th, "Tiện Ích Thư Viện") {
        Card(th) {
            SwitchRow(t("Rescan When A USB Stick Or SD Card Is Plugged In", "Tự Quét Khi Cắm USB OTG Hoặc Thẻ Nhớ"), th, Prefs.autoScanUsb.value) { Prefs.autoScanUsb.value = it }
            SwitchRow(t("Radio Recordings: One File Per Song", "Thâu Radio: Mỗi Bài Một File"), th, Prefs.radioSplit.value,
                t("When the station sends song names.", "Khi đài có gửi tên bài.")) { Prefs.radioSplit.value = it }
            Text(t("Batch editing and Copy To USB: long-press a song › Select Several…, then use the buttons at the top.",
                "Sửa hàng loạt và Chép ra USB: nhấn giữ một bài › Chọn Nhiều Bài…, rồi bấm nút ở trên cùng."), color = th.muted, fontSize = 12.sp)
            Row {
                Btn(t("Copy To USB For The Car…", "Chép Ra USB Cho Xe…"), th) { X97.usb.value = emptyList(); X97.usbOpen.value = true }
            }
        }
    }
    Sec(t("Sync And Year In Music", "Đồng Bộ Và Tổng Kết Năm"), th, "Đồng Bộ Và Tổng Kết Năm") {
        Card(th) {
            BtnRow {
                Btn(t("Sync With The Computer…", "Đồng Bộ Với Máy Tính…"), th, primary = true) { X97.sync.value = true }
                Btn(t("Year In Music", "Tổng Kết Năm"), th) { X97.recap.value = true }
            }
        }
    }
}

object Toasts { fun show(s: String) { if (s.isNotBlank()) { Messages.add(s); Snack.show(s) } } }   // 0.9.17: also the One UI note at the bottom

// ======================================================================= Đổi loa
object OutputSwitch {
    fun current(ctx: Context): String {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val pri = listOf(AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET)
        val d = pri.firstNotNullOfOrNull { ty -> outs.firstOrNull { it.type == ty } }
        return d?.productName?.toString()?.takeIf { it.isNotBlank() } ?: t("Phone speaker", "Loa điện thoại")
    }

    fun show(ctx: Context) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                if (android.media.MediaRouter2.getInstance(ctx).showSystemOutputSwitcher()) return
            }
            val i = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").setPackage("com.android.systemui")
                .putExtra("package_name", ctx.packageName).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            ctx.sendBroadcast(i)
        } catch (_: Exception) {
            try { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        }
    }
}

// ======================================================================= DAC USB nguyên gốc (Android 14+)
object UsbDac {
    @SuppressLint("NewApi")
    fun apply(ctx: Context): String {
        if (Build.VERSION.SDK_INT < 34) return if (Prefs.usbDac.value) t("Bit-perfect needs Android 14.", "Chế độ nguyên gốc cần Android 14.") else ""
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val attrs = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build()
        val dac = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
            ?: return if (Prefs.usbDac.value) t("No USB DAC plugged in right now – it turns on when you plug one in.", "Chưa cắm DAC USB – sẽ tự bật khi cắm DAC.") else ""
        return try {
            if (!Prefs.usbDac.value) { am.clearPreferredMixerAttributes(attrs, dac); return t("Normal sound again.", "Đã trở lại âm thanh bình thường.") }
            val bp = am.getSupportedMixerAttributes(dac).filter { it.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                .maxByOrNull { it.format.sampleRate }
            if (bp == null) t("This DAC doesn't offer bit-perfect mode.", "DAC này không có chế độ nguyên gốc.")
            else if (am.setPreferredMixerAttributes(attrs, dac, bp)) t("Bit-perfect on: ", "Đã bật nguyên gốc: ") + (dac.productName ?: "USB DAC")
            else t("Android refused bit-perfect mode.", "Android không cho bật chế độ nguyên gốc.")
        } catch (e: Exception) { t("Bit-perfect failed: ", "Không bật được nguyên gốc: ") + (e.message ?: "") }
    }
}

// ======================================================================= Lời bài hát nổi
@SuppressLint("StaticFieldLeak")
object LyricsOverlay {
    private var view: LinearLayout? = null
    private var cur: TextView? = null
    private var nxt: TextView? = null
    private var lines: List<LyricLine> = emptyList()
    private var forTitle = ""
    private val h = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private val tick = object : Runnable { override fun run() { refresh(); h.postDelayed(this, 300) } }

    fun update(ctx: Context) {
        app = ctx.applicationContext
        if (!Prefs.deskLyrics.value) { remove(); return }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(app)) {
            try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
            return
        }
        if (view == null) add()
    }

    fun restyle() { cur?.textSize = Prefs.deskLyricsSize.value; nxt?.textSize = Prefs.deskLyricsSize.value * 0.62f }

    @SuppressLint("ClickableViewAccessibility")
    private fun add() {
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP
        val dm = app.resources.displayMetrics
        lp.y = (dm.heightPixels * Prefs.deskLyricsY.value).toInt()
        val box = LinearLayout(app).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(24, 8, 24, 8) }
        fun tv(size: Float, col: Int, bold: Boolean) = TextView(app).apply {
            textSize = size; setTextColor(col); gravity = Gravity.CENTER; maxLines = 2
            setShadowLayer(6f, 0f, 0f, 0xFF000000.toInt()); if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        cur = tv(Prefs.deskLyricsSize.value, ORANGE.toArgb(), true)
        nxt = tv(Prefs.deskLyricsSize.value * 0.62f, 0xFFFFFFFF.toInt(), false)
        box.addView(cur); box.addView(nxt)
        var downY = 0f; var startY = 0
        box.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downY = e.rawY; startY = lp.y; true }
                MotionEvent.ACTION_MOVE -> { lp.y = (startY + (e.rawY - downY)).toInt().coerceIn(0, dm.heightPixels - 100); try { wm.updateViewLayout(box, lp) } catch (_: Exception) { }; true }
                MotionEvent.ACTION_UP -> { Prefs.deskLyricsY.value = lp.y / dm.heightPixels.toFloat(); true }
                else -> false
            }
        }
        try { wm.addView(box, lp); view = box; h.post(tick) } catch (e: Exception) { Messages.add(t("Floating lyrics: ", "Lời nổi: ") + (e.message ?: "")) }
    }

    fun remove() {
        h.removeCallbacks(tick)
        view?.let { v -> try { (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (_: Exception) { } }
        view = null
    }

    private fun refresh() {
        val title = Core.title.value
        if (title != forTitle) {
            forTitle = title; lines = emptyList()
            X97.scope.launch { lines = try { Lyrics.get(app, title, Core.artist.value, Core.album.value, Core.duration.longValue / 1000) } catch (_: Exception) { emptyList() } }
        }
        val v = view ?: return
        v.visibility = if (title.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        val pos = Core.position.longValue + 300
        val timed = lines.any { it.timeMs > 0 }
        if (timed) {
            val i = lines.indexOfLast { it.timeMs <= pos }
            cur?.text = lines.getOrNull(i)?.text?.ifBlank { "♪" } ?: title
            nxt?.text = lines.getOrNull(i + 1)?.text ?: ""
        } else {
            cur?.text = title
            nxt?.text = Core.artist.value
        }
    }
}

// ======================================================================= Tự quét USB OTG / thẻ nhớ
object UsbWatcher {
    private var on = false
    fun register(ctx: Context) {
        if (on) return
        on = true
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (!Prefs.autoScanUsb.value) return
                Messages.add(t("Storage plugged in – updating the library…", "Đã cắm bộ nhớ ngoài – đang cập nhật thư viện…"))
                X97.scope.launch { kotlinx.coroutines.delay(4000); Library.scan(c.applicationContext) }
            }
        }
        val f = IntentFilter(Intent.ACTION_MEDIA_MOUNTED).apply { addDataScheme("file") }
        androidx.core.content.ContextCompat.registerReceiver(ctx.applicationContext, r, f, androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
    }
}

// ======================================================================= Lịch sử nghe + Tổng kết năm
object History {
    private fun file(ctx: Context) = File(ctx.filesDir, "history.tsv")
    fun add(ctx: Context, tr: Track?) {
        if (tr == null) return
        try {
            val line = listOf(System.currentTimeMillis() / 1000, tr.uri, tr.title, tr.artist, tr.genre, tr.durationMs / 1000)
                .joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }
            file(ctx).appendText(line + "\n")
        } catch (_: Exception) { }
    }

    data class Stats(val year: Int, val plays: Int, val hours: Float, val songs: List<Pair<String, Int>>, val artists: List<Pair<String, Int>>,
                     val genres: List<Pair<String, Int>>, val months: IntArray, val busiest: Int)

    fun years(ctx: Context): List<Int> {
        val now = Calendar.getInstance().get(Calendar.YEAR)
        val ys = mutableSetOf(now)
        try { file(ctx).forEachLine { l -> l.substringBefore('\t').toLongOrNull()?.let { ys += Calendar.getInstance().apply { timeInMillis = it * 1000 }.get(Calendar.YEAR) } } } catch (_: Exception) { }
        return ys.sortedDescending()
    }

    fun stats(ctx: Context, year: Int): Stats {
        val songs = HashMap<String, Int>(); val artists = HashMap<String, Int>(); val genres = HashMap<String, Int>()
        val months = IntArray(12); val hours = IntArray(24); var secs = 0L; var plays = 0
        val cal = Calendar.getInstance()
        try {
            file(ctx).forEachLine { l ->
                val a = l.split('\t'); val ts = a.getOrNull(0)?.toLongOrNull() ?: return@forEachLine
                cal.timeInMillis = ts * 1000
                if (cal.get(Calendar.YEAR) != year) return@forEachLine
                plays++
                val title = a.getOrElse(2) { "" }; val artist = a.getOrElse(3) { "" }; val genre = a.getOrElse(4) { "" }
                songs.merge("$title — $artist", 1, Int::plus)
                if (artist.isNotBlank()) artists.merge(artist, 1, Int::plus)
                if (genre.isNotBlank()) genres.merge(genre, 1, Int::plus)
                secs += a.getOrNull(5)?.toLongOrNull() ?: 0
                months[cal.get(Calendar.MONTH)]++; hours[cal.get(Calendar.HOUR_OF_DAY)]++
            }
        } catch (_: Exception) { }
        fun top(m: Map<String, Int>, n: Int = 5) = m.entries.sortedByDescending { it.value }.take(n).map { it.key to it.value }
        return Stats(year, plays, secs / 3600f, top(songs), top(artists), top(genres), months, hours.indices.maxByOrNull { hours[it] } ?: 0)
    }
}

@Composable
private fun RecapDialog(th: JTheme, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val years = remember { History.years(ctx) }
    var year by remember { mutableStateOf(years.first()) }
    val st = remember(year) { History.stats(ctx, year) }
    AlertDialog(onDismissRequest = onClose, confirmButton = { TextButton(onClose) { Text(t("Close", "Đóng")) } },
        title = { Text(t("Year In Music", "Tổng Kết Năm")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow { years.forEach { y -> Chip("$y", y == year, th) { year = y } } }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                    Canvas(Modifier.matchParentSize()) { drawRect(Brush.linearGradient(listOf(Color(0xFF0D2C40), Color(0xFF0E88AA), Color(0xFFFBB040)), Offset.Zero, Offset(size.width, size.height))) }
                    Column(Modifier.padding(16.dp)) {
                        Text(t("Your $year in music", "Năm $year Tom nghe gì"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Row { Text("${st.plays}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
                            Text(t("plays", "lượt nghe"), color = Color(0xFFCFE3EC), modifier = Modifier.padding(top = 14.dp, end = 18.dp))
                            Text(if (st.hours >= 1f) "${st.hours.toInt()}" else "${(st.hours * 60).toInt()}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
                            Text(if (st.hours >= 1f) t("hours", "giờ") else t("min", "phút"), color = Color(0xFFCFE3EC), modifier = Modifier.padding(top = 14.dp)) }
                        Text(t("Top songs", "Bài nghe nhiều nhất"), color = Color(0xFFFFE2A8), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        st.songs.forEachIndexed { i, (s, n) -> Text("${i + 1}. $s  ·  $n×", color = Color.White, fontSize = 13.sp) }
                        Text(t("Top artists", "Nghệ sĩ hàng đầu"), color = Color(0xFFFFE2A8), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        st.artists.forEachIndexed { i, (s, _) -> Text("${i + 1}. $s", color = Color.White, fontSize = 13.sp) }
                        if (st.genres.isNotEmpty()) {
                            Text(t("Top genres", "Thể loại hàng đầu"), color = Color(0xFFFFE2A8), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                            Text(st.genres.joinToString(" · ") { it.first }, color = Color.White, fontSize = 13.sp)
                        }
                        Canvas(Modifier.fillMaxWidth().height(70.dp).padding(top = 10.dp)) {
                            val mx = max(1, st.months.maxOrNull() ?: 1); val bw = size.width / 12
                            st.months.forEachIndexed { i, n -> val bh = size.height * n / mx
                                drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(i * bw + 3, size.height - bh), Size(bw - 6, max(2f, bh)), CornerRadius(4f)) }
                        }
                        if (st.plays > 0) Text(t("You listen most around ${st.busiest}:00.", "Tom hay nghe nhạc nhất vào khoảng ${st.busiest} giờ."), color = Color(0xFF2A1A00), modifier = Modifier.padding(top = 6.dp))
                        else Text(t("Plays are counted from version 0.9.7 on.", "Lượt nghe được đếm từ bản 0.9.7 trở đi."), color = Color(0xFF2A1A00), modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        })
}

// ======================================================================= Sửa hàng loạt
object Batch {
    fun overrides(): JSONObject = try { JSONObject(Prefs.tagOverrides.value) } catch (_: Exception) { JSONObject() }
    fun setOverride(uri: String, title: String?, artist: String?, album: String?) {
        val all = overrides(); val o = all.optJSONObject(uri) ?: JSONObject()
        title?.let { o.put("title", it) }; artist?.let { o.put("artist", it) }; album?.let { o.put("album", it) }
        all.put(uri, o); Prefs.tagOverrides.value = all.toString()
    }

    fun coverDir(ctx: Context) = File(ctx.filesDir, "covers").apply { mkdirs() }
    private fun albumKey(tr: Track) = (tr.artist + "|" + tr.album).lowercase().hashCode().toUInt().toString(16)
    fun coverFile(ctx: Context, uri: String): File? {
        val tr = Library.byUri(uri) ?: return null
        return File(coverDir(ctx), albumKey(tr) + ".jpg").takeIf { it.exists() }
    }

    fun render(pattern: String, tr: Track, i: Int): String {
        fun safe(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]+"), " ").trim().take(120)
        var out = pattern.replace("{track:02}", String.format(java.util.Locale.US, "%02d", if (tr.trackNo > 0) tr.trackNo % 1000 else i + 1))
            .replace("{track}", "${if (tr.trackNo > 0) tr.trackNo % 1000 else i + 1}")
            .replace("{title}", safe(tr.title)).replace("{artist}", safe(tr.artist)).replace("{album}", safe(tr.album)).replace("{year}", if (tr.year > 0) "${tr.year}" else "")
        out = out.replace(Regex("\\s*-\\s*-\\s*"), " - ").trim(' ', '-')
        return out.ifBlank { "untitled" }
    }

    /** MusicBrainz + Cover Art Archive, one request per second. */
    suspend fun findCovers(ctx: Context, tracks: List<Track>): Int = withContext(Dispatchers.IO) {
        var n = 0
        for ((key, list) in tracks.groupBy { albumKey(it) }) {
            val tr = list.first()
            if (tr.album.isBlank() || File(coverDir(ctx), "$key.jpg").exists()) continue
            try {
                val q = URLEncoder.encode("release:\"${tr.album}\"" + if (tr.artist.isNotBlank()) " AND artist:\"${tr.artist}\"" else "", "UTF-8")
                val c = URL("https://musicbrainz.org/ws/2/release/?fmt=json&limit=1&query=$q").openConnection() as HttpURLConnection
                c.setRequestProperty("User-Agent", Net.UA); c.connectTimeout = 10000; c.readTimeout = 10000
                val id = JSONObject(c.inputStream.bufferedReader().readText()).optJSONArray("releases")?.optJSONObject(0)?.optString("id")
                if (!id.isNullOrBlank()) {
                    val ci = URL("https://coverartarchive.org/release/$id/front-500").openConnection() as HttpURLConnection
                    ci.setRequestProperty("User-Agent", Net.UA); ci.instanceFollowRedirects = true
                    val bytes = ci.inputStream.readBytes()
                    if (bytes.size > 1000) { File(coverDir(ctx), "$key.jpg").writeBytes(bytes); n++ }
                }
            } catch (_: Exception) { }
            Thread.sleep(1100)
        }
        n
    }
}

@Composable
private fun BatchDialog(act: MainActivity, th: JTheme, uris: List<String>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracks = remember(uris) { uris.mapNotNull { Library.byUri(it) } }
    var artist by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("{track:02} - {title}") }
    var status by remember { mutableStateOf("") }
    val pending = remember { mutableStateOf<List<Pair<Uri, String>>>(emptyList()) }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) {
            var ok = 0
            pending.value.forEach { (u, name) -> try { if (ctx.contentResolver.update(u, ContentValues().apply { put(MediaStore.Audio.Media.DISPLAY_NAME, name) }, null, null) > 0) ok++ } catch (_: Exception) { } }
            status = t("$ok files renamed.", "Đã đổi tên $ok file."); scope.launch { Library.scan(ctx) }
        }
    }
    AlertDialog(onDismissRequest = onClose, confirmButton = { TextButton(onClose) { Text(t("Close", "Đóng")) } },
        title = { Text(t("Batch Edit", "Sửa Hàng Loạt") + " (${tracks.size})") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(t("Names shown in Tom's Jukebox (the files keep their own tags):", "Tên hiện trong Tom's Jukebox (thông tin trong file giữ nguyên):"), color = th.muted, fontSize = 12.sp)
                OutlinedTextField(artist, { artist = it }, label = { Text(t("Artist for all", "Nghệ sĩ cho tất cả")) }, singleLine = true)
                OutlinedTextField(album, { album = it }, label = { Text(t("Album for all", "Album cho tất cả")) }, singleLine = true)
                Row { Btn(t("Apply", "Áp Dụng"), th, primary = true) {
                    tracks.forEach { Batch.setOverride(it.uri, null, artist.ifBlank { null }, album.ifBlank { null }) }
                    status = t("Saved.", "Đã lưu."); scope.launch { Library.scan(ctx) } } }
                Text(t("Rename files: {track:02} {title} {artist} {album} {year}", "Đổi tên file: {track:02} {title} {artist} {album} {year}"), color = th.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                OutlinedTextField(pattern, { pattern = it }, singleLine = true)
                tracks.take(4).forEachIndexed { i, tr -> Text("→ " + Batch.render(pattern, tr, i) + "." + tr.mime.substringAfter('/').replace("mpeg", "mp3"), color = th.text, fontSize = 12.sp) }
                BtnRow {
                    Btn(t("Rename Files", "Đổi Tên File"), th) {
                        val media = tracks.mapIndexedNotNull { i, tr -> if (!tr.uri.startsWith("content://media")) null else {
                            val ext = tr.mime.substringAfter('/').replace("mpeg", "mp3").replace("x-flac", "flac").replace("mp4", "m4a")
                            Uri.parse(tr.uri) to (Batch.render(pattern, tr, i) + "." + ext) } }
                        pending.value = media
                        if (Build.VERSION.SDK_INT >= 30 && media.isNotEmpty()) {
                            try { writeLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(MediaStore.createWriteRequest(ctx.contentResolver, media.map { it.first }).intentSender).build()) }
                            catch (e: Exception) { status = e.message ?: "" }
                        } else status = t("Renaming needs Android 11 or newer.", "Đổi tên file cần Android 11 trở lên.")
                    }
                    Btn(t("Find Missing Covers", "Tìm Ảnh Bìa Còn Thiếu"), th) {
                        status = t("Looking online…", "Đang tìm trên mạng…")
                        scope.launch { val n = Batch.findCovers(ctx, tracks); status = t("Covers found for $n albums.", "Tìm được ảnh bìa cho $n album.") }
                    }
                }
                Row { Btn(t("Copy To USB For The Car…", "Chép Ra USB Cho Xe…"), th) { X97.usb.value = uris; X97.usbOpen.value = true; onClose() } }
                if (status.isNotBlank()) Text(status, color = th.accent)
            }
        })
    @Suppress("UNUSED_EXPRESSION") act
}

// ======================================================================= Chép ra USB cho xe
object UsbCopy {
    /** AAC (.m4a) – the encoder every Android phone has. Most car stereos play it; MP3 files are copied as they are. */
    fun toAac(ctx: Context, src: Uri, out: java.io.FileDescriptor, kbps: Int = 256): Boolean {
        val ex = MediaExtractor(); ex.setDataSource(ctx, src, null)
        val ti = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return false
        ex.selectTrack(ti)
        val inFmt = ex.getTrackFormat(ti)
        val dec = MediaCodec.createDecoderByType(inFmt.getString(MediaFormat.KEY_MIME)!!)
        dec.configure(inFmt, null, null, 0); dec.start()
        var rate = inFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = inFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var enc: MediaCodec? = null; var mux: MediaMuxer? = null; var muxTrack = -1
        val info = MediaCodec.BufferInfo(); var inDone = false; var decDone = false; var encDone = false
        var pts = 0L
        fun startEnc() {
            val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, ch)
            f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); f.setInteger(MediaFormat.KEY_BIT_RATE, kbps * 1000)
            f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 shl 16)
            enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply { configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); start() }
            mux = MediaMuxer(out, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }
        try {
            while (!encDone) {
                if (!inDone) { val i = dec.dequeueInputBuffer(5000); if (i >= 0) { val n = ex.readSampleData(dec.getInputBuffer(i)!!, 0)
                    if (n < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true } else { dec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() } } }
                if (!decDone) {
                    val o = dec.dequeueOutputBuffer(info, 5000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val f = dec.outputFormat; rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        val enc0 = (if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT)
                        if (enc0 != AudioFormat.ENCODING_PCM_16BIT) return false }
                    else if (o >= 0) {
                        if (enc == null) startEnc()
                        val pcm = dec.getOutputBuffer(o)!!; var left = info.size; pcm.position(info.offset)
                        while (left > 0) { val ei = enc!!.dequeueInputBuffer(10000); if (ei < 0) continue
                            val b = enc!!.getInputBuffer(ei)!!; b.clear(); val n = minOf(left, b.remaining()); val slice = pcm.slice(); slice.limit(n); b.put(slice)
                            pcm.position(pcm.position() + n); left -= n
                            enc!!.queueInputBuffer(ei, 0, n, pts, 0); pts += n * 1_000_000L / (2L * ch * rate) }
                        val eos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        dec.releaseOutputBuffer(o, false)
                        if (eos) { decDone = true; if (enc == null) startEnc(); val ei = enc!!.dequeueInputBuffer(10000); if (ei >= 0) enc!!.queueInputBuffer(ei, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                    }
                }
                val e = enc ?: continue
                val eo = e.dequeueOutputBuffer(info, 5000)
                if (eo == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { muxTrack = mux!!.addTrack(e.outputFormat); mux!!.start() }
                else if (eo >= 0) {
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0 && muxTrack >= 0) mux!!.writeSampleData(muxTrack, e.getOutputBuffer(eo)!!, info)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) encDone = true
                    e.releaseOutputBuffer(eo, false)
                }
            }
            return true
        } catch (_: Exception) { return false } finally {
            try { dec.stop(); dec.release() } catch (_: Exception) { }
            try { enc?.stop(); enc?.release() } catch (_: Exception) { }
            try { if (muxTrack >= 0) mux?.stop(); mux?.release() } catch (_: Exception) { }
            ex.release()
        }
    }

    suspend fun copy(ctx: Context, tree: Uri, tracks: List<Track>, folderName: String, convert: Boolean, progress: (Int) -> Unit): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(ctx, tree) ?: return@withContext 0 to tracks.size
        fun safe(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]+"), " ").trim().take(100).ifBlank { "Unknown" }
        val dir = root.findFile(safe(folderName)) ?: root.createDirectory(safe(folderName)) ?: root
        var ok = 0; var bad = 0
        tracks.forEachIndexed { i, tr ->
            val base = String.format(java.util.Locale.US, "%02d %s - %s", i + 1, safe(tr.artist), safe(tr.title))
            val isMp3 = tr.mime.contains("mpeg") || tr.mime.contains("mp3")
            val keep = isMp3 || !convert
            val ext = if (keep) (tr.mime.substringAfter('/').replace("mpeg", "mp3").replace("x-flac", "flac").replace("mp4", "m4a")) else "m4a"
            val name = "$base.$ext"
            try {
                if (dir.findFile(name) == null) {
                    val f = dir.createFile(if (keep) tr.mime else "audio/mp4", name) ?: throw java.io.IOException("create")
                    if (keep) ctx.contentResolver.openInputStream(Uri.parse(tr.uri))!!.use { inp -> ctx.contentResolver.openOutputStream(f.uri)!!.use { inp.copyTo(it) } }
                    else ctx.contentResolver.openFileDescriptor(f.uri, "rw")!!.use { pfd -> if (!toAac(ctx, Uri.parse(tr.uri), pfd.fileDescriptor)) { f.delete(); throw java.io.IOException("convert") } }
                }
                ok++
            } catch (_: Exception) { bad++ }
            withContext(Dispatchers.Main) { progress(i + 1) }
        }
        ok to bad
    }
}

@Composable
private fun UsbDialog(th: JTheme, uris: List<String>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val favs = Prefs.favSet()
    var source by remember { mutableStateOf(if (uris.isNotEmpty()) "sel" else "fav") }
    var convert by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    fun chosen(): Pair<List<Track>, String> = when {
        source == "sel" -> uris.mapNotNull { Library.byUri(it) } to "Tom's Jukebox"
        source == "fav" -> Library.tracks.value.filter { it.uri in favs } to t("Favourites", "Yêu Thích")
        else -> (Playlists.all()[source] ?: emptyList()).mapNotNull { Library.byUri(it) } to source
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        if (tree != null) {
            val (list, name) = chosen()
            if (list.isEmpty()) { status = t("Nothing to copy.", "Không có bài nào để chép."); return@rememberLauncherForActivityResult }
            status = "0/${list.size}"
            scope.launch {
                val (ok, bad) = UsbCopy.copy(ctx, tree, list, name, convert) { status = "$it/${list.size}" }
                status = t("Done: $ok songs copied, $bad failed. Eject the stick before pulling it out.", "Xong: chép được $ok bài, $bad bài lỗi. Nhớ tháo USB an toàn trước khi rút.")
            }
        }
    }
    AlertDialog(onDismissRequest = onClose, confirmButton = { TextButton(onClose) { Text(t("Close", "Đóng")) } },
        title = { Text(t("Copy To USB For The Car", "Chép Ra USB Cho Xe")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(t("Plug the USB stick into the phone (USB OTG), then choose it.", "Cắm USB vào điện thoại (USB OTG), rồi chọn ổ USB."), color = th.muted, fontSize = 12.sp)
                FlowRow {
                    if (uris.isNotEmpty()) Chip(t("Chosen songs", "Bài đang chọn") + " (${uris.size})", source == "sel", th) { source = "sel" }
                    Chip(t("★ Favourites", "★ Yêu Thích"), source == "fav", th) { source = "fav" }
                    Playlists.all().keys.forEach { pl -> Chip("♫ $pl", source == pl, th) { source = pl } }
                }
                SwitchRow(t("Make FLAC / WAV into AAC (.m4a, 256 kbps)", "Đổi FLAC / WAV sang AAC (.m4a, 256 kbps)"), th, convert,
                    t("Phones have no MP3 maker built in – AAC plays in most cars. MP3 files are copied as they are. For MP3 use the Windows app.",
                        "Điện thoại không có sẵn bộ tạo MP3 – AAC chạy được trên đa số xe. File MP3 chép y nguyên. Cần MP3 thì dùng bản Windows.")) { convert = it }
                Row { Btn(t("Choose USB Stick And Copy", "Chọn USB Và Chép"), th, primary = true) { pick.launch(null) } }
                if (status.isNotBlank()) Text(status, color = th.accent)
            }
        })
}

// ======================================================================= Đồng bộ với máy tính
object SyncClient {
    fun key(title: String, artist: String): String {
        fun n(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        return n(title) + "|" + n(artist)
    }

    fun discover(): Pair<String, String>? = try {
        DatagramSocket().use { s ->
            s.broadcast = true; s.soTimeout = 2500
            val msg = "TOMSJUKEBOX?".toByteArray()
            s.send(DatagramPacket(msg, msg.size, InetAddress.getByName("255.255.255.255"), 47821))
            val buf = ByteArray(512); val p = DatagramPacket(buf, buf.size); s.receive(p)
            val o = JSONObject(String(p.data, 0, p.length))
            p.address.hostAddress!! to o.optString("name", "PC")
        }
    } catch (_: Exception) { null }

    fun state(ctx: Context): JSONObject {
        val favs = Prefs.favSet()
        val byUri = Library.tracks.value.associateBy { it.uri }
        val o = JSONObject().put("app", "TomsJukebox").put("from", "android")
        o.put("favourites", JSONArray(favs.mapNotNull { byUri[it] }.map { key(it.title, it.artist) }))
        o.put("playlists", JSONArray(Playlists.all().map { (name, list) -> JSONObject().put("name", name).put("tracks", JSONArray(list.mapNotNull { byUri[it] }.map { key(it.title, it.artist) })) }))
        o.put("podcasts", JSONArray(com.tomstechsolutions.jukebox.data.Podcasts.subscribed().map { JSONObject().put("title", it.title).put("feed", it.feed) }))
        return o
    }

    fun merge(st: JSONObject): Triple<Int, Int, Int> {
        val byKey = Library.tracks.value.groupBy { key(it.title, it.artist) }
        var f = 0; var p = 0; var pod = 0
        val favs = Prefs.favSet().toMutableSet()
        st.optJSONArray("favourites")?.let { a -> for (i in 0 until a.length()) byKey[a.getString(i)]?.forEach { if (favs.add(it.uri)) f++ } }
        Prefs.favourites.value = favs.joinToString("\n")
        st.optJSONArray("playlists")?.let { a -> for (i in 0 until a.length()) { val pl = a.getJSONObject(i); val name = pl.optString("name"); if (name.isBlank()) continue
            val have = Playlists.all()[name]?.toSet() ?: emptySet()
            val tr = pl.optJSONArray("tracks") ?: continue
            val add = (0 until tr.length()).mapNotNull { byKey[tr.getString(it)]?.firstOrNull()?.uri }.filter { it !in have }
            if (add.isNotEmpty() || name !in Playlists.all().keys) { Playlists.add(name, add); p++ } } }
        st.optJSONArray("podcasts")?.let { a ->
            val subs = com.tomstechsolutions.jukebox.data.Podcasts.subscribed().toMutableList()
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); val feed = o.optString("feed")
                if (feed.isNotBlank() && subs.none { it.feed == feed }) { subs += com.tomstechsolutions.jukebox.data.Podcast(o.optString("title"), "", feed, ""); pod++ } }
            if (pod > 0) com.tomstechsolutions.jukebox.data.Podcasts.setSubscribed(subs) }
        return Triple(f, p, pod)
    }

    suspend fun run(ctx: Context, host: String, pin: String): String = withContext(Dispatchers.IO) {
        try {
            val c = URL("http://$host:47820/sync").openConnection() as HttpURLConnection
            c.setRequestProperty("X-Pin", pin); c.connectTimeout = 6000; c.readTimeout = 15000
            if (c.responseCode == 403) return@withContext t("Wrong PIN.", "Sai mã PIN.")
            val theirs = JSONObject(c.inputStream.bufferedReader().readText())
            val (f, p, pod) = withContext(Dispatchers.Main) { merge(theirs) }
            val mine = withContext(Dispatchers.Main) { state(ctx) }
            val c2 = URL("http://$host:47820/sync").openConnection() as HttpURLConnection
            c2.requestMethod = "POST"; c2.doOutput = true; c2.setRequestProperty("X-Pin", pin); c2.setRequestProperty("Content-Type", "application/json")
            c2.outputStream.use { it.write(mine.toString().toByteArray()) }
            val back = JSONObject(c2.inputStream.bufferedReader().readText())
            Prefs.syncLast.value = System.currentTimeMillis()
            t("Done. Phone: +$f ★, +$p playlists, +$pod podcasts. Computer: +${back.optInt("favourites")} ★, +${back.optInt("playlists")} playlists, +${back.optInt("podcasts")} podcasts.",
                "Xong. Điện thoại: +$f ★, +$p playlist, +$pod podcast. Máy tính: +${back.optInt("favourites")} ★, +${back.optInt("playlists")} playlist, +${back.optInt("podcasts")} podcast.")
        } catch (e: Exception) { t("Could not reach the computer: ", "Không kết nối được máy tính: ") + (e.message ?: "") }
    }
}

@Composable
private fun SyncDialog(th: JTheme, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf(Prefs.syncHost.value) }
    var pin by remember { mutableStateOf(Prefs.syncPin.value) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { if (host.isBlank()) { status = t("Looking for the computer…", "Đang tìm máy tính…"); val d = withContext(Dispatchers.IO) { SyncClient.discover() }
        status = if (d != null) { host = d.first; t("Found: ", "Tìm thấy: ") + d.second } else t("Not found – type the IP shown on the computer.", "Không thấy – gõ địa chỉ IP hiện trên máy tính.") } }
    AlertDialog(onDismissRequest = onClose, confirmButton = { TextButton(onClose) { Text(t("Close", "Đóng")) } },
        title = { Text(t("Sync With The Computer", "Đồng Bộ Với Máy Tính")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(t("On the computer: Tom's Jukebox › Options › Sync With The Phone, turn it on and read the PIN. Same home Wi-Fi. Nothing is deleted.",
                    "Trên máy tính: Tom's Jukebox › Tùy Chọn › Đồng Bộ Với Điện Thoại, bật lên rồi đọc mã PIN. Cùng mạng Wi-Fi trong nhà. Không xoá gì."), color = th.muted, fontSize = 12.sp)
                OutlinedTextField(host, { host = it.trim() }, label = { Text(t("Computer IP", "IP máy tính")) }, singleLine = true)
                OutlinedTextField(pin, { pin = it.trim() }, label = { Text("PIN") }, singleLine = true)
                Row { Btn(t("Sync Now", "Đồng Bộ Ngay"), th, primary = true) {
                    Prefs.syncHost.value = host; Prefs.syncPin.value = pin; status = t("Syncing…", "Đang đồng bộ…")
                    scope.launch { status = SyncClient.run(ctx, host, pin) } } }
                if (status.isNotBlank()) Text(status, color = th.accent)
            }
        })
}

// ======================================================================= Tự làm skin
@Composable
private fun SkinMakerDialog(th: JTheme, index: Int?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val old = remember { Prefs.skin.value }
    val start = remember { index?.let { SkinArt2.customs().getOrNull(it) } ?: JSONObject().put("name", t("My Skin", "Skin Của Tom"))
        .put("base1", 0xFF1E4A63).put("base2", 0xFF0D2C40).put("text", 0xFFFFFFFF).put("btn", 0xFFFFFFFF).put("border", 0x40FFFFFF)
        .put("lcd", 0xFF7EE3C1).put("edge", 0).put("dim", 0.3).put("imgAlpha", 0.85) }
    var name by remember { mutableStateOf(start.optString("name")) }
    var hue1 by remember { mutableStateOf(200f) }
    var hueBtn by remember { mutableStateOf(-1f) }
    var hueLcd by remember { mutableStateOf(160f) }
    var dim by remember { mutableStateOf(start.optDouble("dim", 0.3).toFloat()) }
    var edge by remember { mutableStateOf(start.optInt("edge", 0)) }
    var image by remember { mutableStateOf(start.optString("image", "")) }
    fun data(): JSONObject {
        val base1 = Color.hsv(hue1, 0.7f, 0.45f).toArgb().toLong() and 0xFFFFFFFFL
        val base2 = Color.hsv(hue1, 0.7f, 0.22f).toArgb().toLong() and 0xFFFFFFFFL
        return JSONObject(start.toString()).put("name", name).put("base1", base1).put("base2", base2)
            .put("btn", if (hueBtn < 0) 0xFFFFFFFFL else (Color.hsv(hueBtn, 0.6f, 1f).toArgb().toLong() and 0xFFFFFFFFL))
            .put("lcd", Color.hsv(hueLcd, 0.55f, 1f).toArgb().toLong() and 0xFFFFFFFFL).put("dim", dim.toDouble()).put("edge", edge).put("image", image)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u: Uri? ->
        if (u != null) try {
            val f = File(File(ctx.filesDir, "skins").apply { mkdirs() }, "skin_${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(u)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
            image = f.absolutePath
        } catch (_: Exception) { }
    }
    AlertDialog(onDismissRequest = { Prefs.skin.value = old; onClose() },
        confirmButton = { TextButton({ Prefs.skin.value = SkinArt2.customSave(index, data()); onClose() }) { Text(t("Save And Use", "Lưu Và Dùng")) } },
        dismissButton = { Row {
            if (index != null) TextButton({ SkinArt2.customDelete(index); Prefs.skin.value = if (old.startsWith("c:")) "pill" else old; onClose() }) { Text(t("Delete", "Xoá")) }
            TextButton({ Prefs.skin.value = old; onClose() }) { Text(t("Cancel", "Huỷ")) } } },
        title = { Text(t("Make Your Own Skin", "Tự Làm Skin")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(18.dp))) {
                    val d = data()
                    Canvas(Modifier.matchParentSize()) {
                        drawRect(Brush.verticalGradient(listOf(Color(d.optLong("base1").toInt()), Color(d.optLong("base2").toInt()))))
                        drawEdge(edge, (System.currentTimeMillis() % 100000) / 1000f, 18.dp.toPx(), listOf(SKY, ORANGE), 3.dp.toPx(), 1f, 1f)
                    }
                    Text("01:23", color = Color(d.optLong("lcd").toInt()), fontSize = 30.sp, modifier = Modifier.padding(16.dp))
                }
                OutlinedTextField(name, { name = it }, label = { Text(t("Name", "Tên skin")) }, singleLine = true)
                Row { Btn(if (image.isBlank()) t("Choose Background Picture…", "Chọn Ảnh Nền…") else t("Change Picture…", "Đổi Ảnh…"), th) { picker.launch("image/*") } }
                SliderRow(t("Background colour", "Màu nền"), th, hue1, 0f..359f) { hue1 = it }
                SliderRow(t("Button colour (left = white)", "Màu nút (trái cùng = trắng)"), th, hueBtn, -1f..359f) { hueBtn = it }
                SliderRow(t("LCD / time colour", "Màu LCD / số giờ"), th, hueLcd, 0f..359f) { hueLcd = it }
                SliderRow(t("Darken the picture", "Làm tối ảnh nền"), th, dim, 0f..0.9f, label = "${(dim * 100).toInt()}%") { dim = it }
                Text(t("Edge light", "Ánh sáng chạy viền") + ": " + EdgeEffects.name(edge), color = th.text)
                SliderRow("", th, edge.toFloat(), 0f..(EdgeEffects.names.size - 1).toFloat(), EdgeEffects.names.size - 2) { edge = it.toInt() }
            }
        })
}
