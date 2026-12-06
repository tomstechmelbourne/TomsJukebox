package com.tomstechsolutions.jukebox.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.data.Playlists
import com.tomstechsolutions.jukebox.data.Stations
import com.tomstechsolutions.jukebox.data.Track
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import java.util.zip.Deflater
import java.util.zip.Inflater

// ======================================================================= Thánh Ca & Giờ Kinh: chuông Truyền Tin
/** Optional Angelus bell at 12:00 and 18:00 (music ducks under it), with a short notification. */
object Angelus {
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(12, 18).forEachIndexed { i, h ->
            val pi = PendingIntent.getBroadcast(ctx, 7700 + i, Intent(ctx, AngelusReceiver::class.java).putExtra("hour", h), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.cancel(pi)
            if (!Prefs.angelus.value) return@forEachIndexed
            val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis() + 1000) add(Calendar.DAY_OF_YEAR, 1) }
            // a 1-minute window: exact alarms need a special permission that music apps don't get
            am.setWindow(AlarmManager.RTC_WAKEUP, c.timeInMillis, 60_000L, pi)
        }
    }

    fun ring(ctx: Context, hour: Int) {
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            val afd = ctx.resources.openRawResourceFd(R.raw.angelus_bell)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
            mp.setVolume(Prefs.angelusVol.value, Prefs.angelusVol.value)
            mp.setOnCompletionListener { it.release() }
            mp.prepare(); mp.start()
        } catch (_: Exception) { }
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("angelus", t("Angelus Bell", "Chuông Truyền Tin"), NotificationManager.IMPORTANCE_LOW))
            val n = NotificationCompat.Builder(ctx, "angelus").setSmallIcon(R.drawable.g_note)
                .setContentTitle(t("The Angelus", "Kinh Truyền Tin"))
                .setContentText(if (hour < 15) t("12 noon", "12 giờ trưa") else t("6 pm", "6 giờ chiều"))
                .setAutoCancel(true).build()
            nm.notify(7700, n)
        } catch (_: Exception) { }
    }
}

class AngelusReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        try { com.tomstechsolutions.jukebox.App.ctx } catch (_: Exception) { try { Prefs.init(c) } catch (_: Exception) { } }
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) { Angelus.schedule(c); try { com.tomstechsolutions.jukebox.playback.VnHours.schedule(c) } catch (_: Exception) { }; return }
        if (Prefs.angelus.value) Angelus.ring(c, i.getIntExtra("hour", 12))
        Angelus.schedule(c)
    }
}

// ======================================================================= Nhạc Theo Lúc Trong Ngày
object DayMusic {
    /** 0 sáng (5–11), 1 trưa (11–14), 2 chiều (14–18), 3 tối (18–22), 4 khuya (22–5) */
    fun part(h: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) = when (h) { in 5..10 -> 0; in 11..13 -> 1; in 14..17 -> 2; in 18..21 -> 3; else -> 4 }
    fun partName(p: Int = part()) = when (p) { 0 -> t("Morning", "Buổi Sáng"); 1 -> t("Midday", "Buổi Trưa"); 2 -> t("Afternoon", "Buổi Chiều"); 3 -> t("Evening", "Buổi Tối"); else -> t("Late Night", "Đêm Khuya") }
    private val genreHints = listOf(
        listOf("pop", "acoustic", "folk", "country", "dance"), listOf("pop", "jazz", "acoustic", "indie"), listOf("rock", "pop", "hits", "nhạc trẻ"),
        listOf("bolero", "trữ tình", "jazz", "ballad", "tiền chiến"), listOf("classical", "piano", "ambient", "thánh ca", "hymn", "instrumental", "relax"))

    /** Songs Tom often plays at this time of day (from Lịch Sử Nghe), topped up with songs whose genre suits the hour. */
    fun suggest(ctx: Context, max: Int = 30): List<Track> {
        val p = part(); val cal = Calendar.getInstance(); val count = HashMap<String, Int>()
        try { File(ctx.filesDir, "history.tsv").forEachLine { l -> val a = l.split('\t'); val ts = a.getOrNull(0)?.toLongOrNull() ?: return@forEachLine
            cal.timeInMillis = ts * 1000; if (part(cal.get(Calendar.HOUR_OF_DAY)) == p) count.merge(a.getOrElse(1) { "" }, 1, Int::plus) } } catch (_: Exception) { }
        val lib = Library.tracks.value
        val fromHistory = count.entries.sortedByDescending { it.value }.mapNotNull { e -> lib.firstOrNull { it.uri == e.key } }.take(max)
        if (fromHistory.size >= max) return fromHistory
        val hints = genreHints[p]
        val byGenre = lib.filter { tr -> val g = (tr.genre + " " + tr.album).lowercase(); hints.any { it in g } && tr !in fromHistory }.shuffled().take(max - fromHistory.size)
        return (fromHistory + byGenre).ifEmpty { lib.shuffled().take(max) }
    }
}

@Composable
fun DayMusicCard(th: JTheme) {
    if (!Prefs.dayMusic.value || Library.tracks.value.isEmpty()) return
    val ctx = LocalContext.current
    val p = DayMusic.part()
    val list = remember(p, Library.tracks.value.size) { DayMusic.suggest(ctx) }
    if (list.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(th.card).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(t("Music For ", "Nhạc ") + DayMusic.partName(p), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(list.take(3).joinToString(" · ") { it.title }, color = th.muted, fontSize = 12.sp, maxLines = 1)
        }
        Btn(t("Play", "Phát"), th, Gl.play, primary = true) { Core.playTracks(list, 0, false) }
    }
}

// ======================================================================= Chia Sẻ Bằng Mã QR
/** Playlists, own stations and the look travel as a small QR code ("TJB1:" + packed JSON). */
object QrShare {
    private const val PREFIX = "TJB1:"
    fun pack(o: JSONObject): String {
        val raw = o.toString().toByteArray(); val d = Deflater(9); d.setInput(raw); d.finish()
        val buf = ByteArray(raw.size + 64); val n = d.deflate(buf); d.end()
        return PREFIX + Base64.encodeToString(buf, 0, n, Base64.NO_WRAP or Base64.URL_SAFE)
    }
    fun unpack(s: String): JSONObject? = try {
        if (!s.startsWith(PREFIX)) null else {
            val b = Base64.decode(s.removePrefix(PREFIX), Base64.NO_WRAP or Base64.URL_SAFE); val inf = Inflater(); inf.setInput(b)
            val out = ByteArrayOutputStream(); val buf = ByteArray(4096); while (!inf.finished()) { val n = inf.inflate(buf); if (n == 0 && inf.needsInput()) break; out.write(buf, 0, n) }; inf.end()
            JSONObject(out.toString("UTF-8")) }
    } catch (_: Exception) { null }

    fun playlist(name: String): String {
        val songs = JSONArray()
        (Playlists.all()[name] ?: emptyList()).mapNotNull { Library.byUri(it) }.take(80).forEach { songs.put(JSONObject().put("t", it.title).put("a", it.artist)) }
        return pack(JSONObject().put("k", "pl").put("n", name).put("s", songs))
    }
    /** 0.9.13: one song (or a few) as a QR playlist, from the long-press menu. */
    fun playlistOf(uris: List<String>): String {
        val songs = JSONArray(); uris.mapNotNull { Library.byUri(it) }.forEach { songs.put(JSONObject().put("t", it.title).put("a", it.artist)) }
        return pack(JSONObject().put("k", "pl").put("n", uris.firstOrNull()?.let { Library.byUri(it)?.title } ?: "QR").put("s", songs))
    }
    fun stations(): String {
        val a = JSONArray(); Stations.custom().forEach { a.put(JSONObject().put("n", it.name).put("u", it.url)) }
        return pack(JSONObject().put("k", "st").put("s", a))
    }
    fun look(): String = pack(JSONObject().put("k", "lk").put("id", Prefs.look.value).put("skin", Prefs.skin.value).put("theme", Prefs.theme.value)
        .put("edge", Prefs.edgeEffect.value).put("viz", Prefs.viz.value).put("bar", Prefs.barColour.value).put("cover", CoverEdge.save()))

    /** Reads a scanned code and adds what it carries. Returns a sentence for Tom. */
    fun import(s: String): String {
        val o = unpack(s) ?: return t("This QR code isn't from Tom's Jukebox.", "Mã QR này không phải của Tom's Jukebox.")
        return when (o.optString("k")) {
            "pl" -> { val name = o.optString("n", "QR"); val songs = o.optJSONArray("s") ?: JSONArray(); var found = 0
                val lib = Library.tracks.value
                val uris = (0 until songs.length()).mapNotNull { i -> val e = songs.getJSONObject(i)
                    lib.firstOrNull { it.title.equals(e.optString("t"), true) && (e.optString("a").isBlank() || it.artist.equals(e.optString("a"), true)) }?.uri }.also { found = it.size }
                if (uris.isNotEmpty()) Playlists.add(name, uris)
                t("Playlist \"$name\": $found of ${songs.length()} songs found on this phone.", "Danh sách \"$name\": tìm thấy $found / ${songs.length()} bài trên máy này.") }
            "st" -> { val a = o.optJSONArray("s") ?: JSONArray(); for (i in 0 until a.length()) a.getJSONObject(i).let { Stations.addCustom(it.optString("n"), it.optString("u")) }
                t("${a.length()} station(s) added to Added By Me.", "Đã thêm ${a.length()} đài vào Đài Tự Thêm.") }
            "lk" -> { val id = o.optString("id"); if (id.isNotBlank() && Looks.byId(id) != null) Looks.apply(id) else {
                    Prefs.skin.value = o.optString("skin", Prefs.skin.value); Prefs.theme.value = o.optString("theme", Prefs.theme.value)
                    Prefs.edgeEffect.value = o.optInt("edge", Prefs.edgeEffect.value); Prefs.viz.value = o.optInt("viz", Prefs.viz.value); Prefs.barColour.value = o.optString("bar", Prefs.barColour.value) }
                CoverEdge.load(o.optString("cover"))
                t("Look applied.", "Đã dùng giao diện được chia sẻ.") }
            else -> t("Nothing to add from this code.", "Mã này không có gì để thêm.")
        }
    }

    fun bitmap(text: String, px: Int = 720): Bitmap? = try {
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, px, px,
            mapOf(com.google.zxing.EncodeHintType.MARGIN to 1, com.google.zxing.EncodeHintType.ERROR_CORRECTION to com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L))
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.RGB_565)
        for (y in 0 until px) for (x in 0 until px) b.setPixel(x, y, if (m[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        b
    } catch (_: Exception) { null }

    fun scan(ctx: Context, done: (String) -> Unit) {
        try {
            val opts = com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder().setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE).build()
            com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(ctx, opts).startScan()
                .addOnSuccessListener { b -> done(import(b.rawValue ?: "")) }
                .addOnFailureListener { done(t("The camera scanner needs Google Play services.", "Máy quét cần Google Play services.")) }
        } catch (_: Exception) { done(t("The camera scanner isn't available on this phone.", "Máy này không có trình quét mã.")) }
    }

    val showing = mutableStateOf<Pair<String, String>?>(null)    // title, code
}

@Composable
fun QrDialog(th: JTheme) {
    val (title, code) = QrShare.showing.value ?: return
    val bmp = remember(code) { QrShare.bitmap(code) }
    AlertDialog(onDismissRequest = { QrShare.showing.value = null }, confirmButton = { TextButton(onClick = { QrShare.showing.value = null }) { Text(t("Close", "Đóng")) } },
        title = { Text(title) },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(260.dp).clip(RoundedCornerShape(12.dp)).background(Color.White))
            else Text(t("Too much to fit in one code.", "Quá nhiều, không vừa một mã."))
            Spacer(Modifier.height(8.dp))
            Text(t("On the other phone: Tom's Jukebox › More › Scan QR Code.", "Trên máy kia: Tom's Jukebox › Thêm › Quét Mã QR."), fontSize = 12.sp, color = th.muted)
        } })
}

// ======================================================================= Nhấn giữ biểu tượng app
object AppShortcuts {
    fun update(ctx: Context) {
        try {
            fun sc(id: String, en: String, vi: String, icon: Int, action: String) = ShortcutInfoCompat.Builder(ctx, id).setShortLabel(t(en, vi))
                .setIcon(IconCompat.createWithResource(ctx, icon))
                .setIntent(Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("sc_action", action).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)).build()
            val favStation = Prefs.radioFavs.value.split('\n').firstOrNull { it.isNotBlank() }
            val list = listOfNotNull(
                sc("resume", "Continue", "Phát Tiếp", R.drawable.g_play, "resume"),
                sc("shuffle", "Shuffle All", "Trộn Tất Cả", R.drawable.g_shuffle, "shuffle"),
                favStation?.let { sc("radio", it.take(20), it.take(20), R.drawable.g_radio, "radio") },
                sc("sleep", "Sleep Timer", "Hẹn Giờ Ngủ", R.drawable.g_timer, "sleep"),
            )
            ShortcutManagerCompat.setDynamicShortcuts(ctx, list.take(ShortcutManagerCompat.getMaxShortcutCountPerActivity(ctx).coerceAtLeast(1)))
        } catch (_: Exception) { }
    }

    fun handle(act: MainActivity, action: String) {
        when (action) {
            "resume" -> Core.whenReady(act) { Core.controller?.let { if (it.mediaItemCount > 0) { it.prepare(); it.play() } }; act.openNow.value = true }
            "shuffle" -> Core.whenReady(act) { val l = Library.tracks.value; if (l.isNotEmpty()) Core.playTracks(l.shuffled(), 0, true); act.openNow.value = true }
            "radio" -> Core.whenReady(act) { Prefs.radioFavs.value.split('\n').firstOrNull { it.isNotBlank() }?.let { n -> Stations.all.firstOrNull { it.name == n }?.let { Core.playStation(it) } } }
            "sleep" -> act.showSleep.value = true
        }
    }
}

