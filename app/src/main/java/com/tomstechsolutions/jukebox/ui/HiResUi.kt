package com.tomstechsolutions.jukebox.ui

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.AudioInfo
import com.tomstechsolutions.jukebox.data.HiRes
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

fun HiResBadgeAvailable() = HiRes.now.value != null

private val GOLD = Color(0xFFE8C468)

/** Self-drawn quality badge: "FLAC · 24-bit / 96 kHz · Hi-Res". Tap = the sound path. */
@Composable
fun QualityBadge(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val i = HiRes.now.value ?: return
    val col = if (i.hiRes) GOLD else if (i.lossless) Color(0xFF9FE3C9) else Color(0xFFB8A99C)
    Row(modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, col.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
        .background(Color(0x33000000)).combinedClickableCompat { onClick() }.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (i.hiRes) { Text("Hi", color = Color(0xFF1A1300), fontSize = 9.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(GOLD).padding(horizontal = 3.dp)); Spacer(Modifier.width(5.dp)) }
        Text(i.label() + (Core.rgDb.value?.let { "  ·  RG " + String.format("%+.1f dB", it) } ?: "") + if (Prefs.pureMode.value) t("  ·  Pure", "  ·  Thuần Âm") else "",
            color = col, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** "Đường Đi Của Âm Thanh": where the sound goes from the file to your ears, and what changes it on the way. */
@Composable
fun SoundPathDialog(th: JTheme, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val i = HiRes.now.value
    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val outRate = try { am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 0 } catch (_: Exception) { 0 }
    val dev = outputName(ctx)
    val usb = Build.VERSION.SDK_INT >= 23 && am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
    val bt = Build.VERSION.SDK_INT >= 23 && am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
    val eqOn = Prefs.eqOn.value && !Prefs.pureMode.value
    val steps = listOf(
        t("File", "File") to (i?.label() ?: Core.format.value.ifBlank { "—" }),
        t("Decoder", "Giải Mã") to (if (i?.codec == "DSD") t("DSD → 24-bit PCM (Tom's Jukebox)", "DSD → PCM 24-bit (Tom's Jukebox tự đổi)") else t("Media3 ExoPlayer → PCM", "Media3 ExoPlayer → PCM")),
        t("Effects", "Hiệu Ứng") to listOfNotNull(if (eqOn) t("EQ on", "Có EQ") else t("EQ off", "Không EQ"),
            Core.rgDb.value?.let { "ReplayGain " + String.format("%+.1f dB", it) }, if (Prefs.pureMode.value) t("Pure Sound", "Thuần Âm") else null).joinToString(" · "),
        t("Android Mixer", "Bộ Trộn Android") to (if (usb && Prefs.usbDac.value) t("Bit-perfect to the USB DAC (Android 14+)", "Nguyên gốc thẳng ra DAC USB (Android 14+)")
            else if (outRate > 0) t("Mixed at ", "Trộn ở ") + AudioInfo.khz(outRate) else t("Phone's own rate", "Theo máy")),
        t("Output", "Đầu Ra") to (dev + if (bt) t(" (Bluetooth codec decides the final quality)", " (codec Bluetooth quyết định chất lượng cuối)") else ""),
    )
    AlertDialog(onDismissRequest = onClose, confirmButton = { TextButton(onClick = onClose) { Text(t("Close", "Đóng")) } },
        title = { Text(t("Sound Path", "Đường Đi Của Âm Thanh")) },
        text = {
            Column {
                steps.forEachIndexed { k, (a, b) ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("${k + 1}", color = th.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(th.accent).padding(horizontal = 7.dp, vertical = 1.dp))
                        Spacer(Modifier.width(8.dp))
                        Column { Text(a, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(b, fontSize = 13.sp) }
                    }
                    if (k < steps.size - 1) Text("↓", modifier = Modifier.padding(start = 6.dp))
                }
                if (i?.hiRes == true && !usb) Text(t("Note: without a USB DAC, Android plays Hi-Res through the phone's own mixer (often 48 kHz). Bluetooth also re-encodes the sound.",
                    "Lưu ý: không có DAC USB thì Android phát Hi-Res qua bộ trộn của máy (thường 48 kHz). Bluetooth cũng nén lại âm thanh."), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
        })
}

/** Hi-Res settings on the EQ page. */
@Composable
fun HiResSettings(act: MainActivity, th: JTheme) {
    SectionTitle(t("Hi-Res & Lossless", "Nhạc Chất Lượng Cao (Hi-Res)"), th)
    Card(th) {
        SwitchRow(t("Show The Quality Badge", "Hiện Nhãn Chất Lượng"), th, Prefs.showFormat.value, t("e.g. FLAC · 24-bit / 96 kHz · Hi-Res under the song title. Tap it to see the sound path.",
            "Ví dụ FLAC · 24-bit / 96 kHz · Hi-Res dưới tên bài. Chạm vào để xem đường đi của âm thanh.")) { Prefs.showFormat.value = it }
        SwitchRow(t("Pure Sound", "Chế Độ Thuần Âm"), th, Prefs.pureMode.value, t("No EQ, bass, loudness, ReplayGain or speed change – the file as it is.",
            "Tắt EQ, bass, tăng âm, ReplayGain và đổi tốc độ – nghe đúng nguyên bản file.")) {
            Prefs.pureMode.value = it; Core.service?.eq?.apply(); Core.service?.applyReplayGain(); if (it) Core.controller?.setPlaybackSpeed(1f) }
        Text("ReplayGain", color = th.text, fontSize = 14.sp)
        Row { listOf("off" to t("Off", "Tắt"), "track" to t("By Song", "Theo Bài"), "album" to t("By Album", "Theo Album")).forEach { (k, n) ->
            Chip(n, Prefs.replayGain.value == k, th) { Prefs.replayGain.value = k; Core.service?.applyReplayGain() } } }
        if (Prefs.replayGain.value != "off") SliderRow(t("Pre-amp", "Bù Thêm"), th, Prefs.replayPreamp.value, -12f..6f, 17, String.format("%+.0f dB", Prefs.replayPreamp.value)) {
            Prefs.replayPreamp.value = it; Core.service?.applyReplayGain() }
        Text(t("Uses the REPLAYGAIN tags in the files (FLAC, MP3, Ogg). Songs without tags play as they are.", "Dùng thẻ REPLAYGAIN có sẵn trong file (FLAC, MP3, Ogg). Bài không có thẻ thì giữ nguyên."), color = th.muted, fontSize = 12.sp)
        SwitchRow(t("Split Long FLAC + CUE Into Songs", "Tách FLAC Dài + CUE Thành Từng Bài"), th, Prefs.cueSplit.value,
            t("CUE sheet inside the FLAC, or a .cue file next to it in a folder added with + Add Folder. Applied at the next rescan.",
              "CUE nằm trong file FLAC, hoặc file .cue đặt cạnh trong thư mục đã thêm bằng + Thêm Thư Mục. Có tác dụng khi quét lại.")) { Prefs.cueSplit.value = it }
        Row { Btn(t("Check This Song Is Really Lossless…", "Kiểm Tra Lossless Thật…"), th) { if (Core.uri.value.isNotBlank()) act.losslessCheck.value = Core.uri.value } }
        Text(t("Plays: FLAC, ALAC, WAV, AIFF up to 32-bit / 384 kHz, and DSD (.dsf / .dff, turned into 24-bit PCM). APE and WavPack can't be played yet.",
            "Phát được: FLAC, ALAC, WAV, AIFF tới 32-bit / 384 kHz, và DSD (.dsf / .dff, đổi sang PCM 24-bit). APE và WavPack chưa phát được."), color = th.muted, fontSize = 12.sp)
    }
}

// ----------------------------------------------------------------------------- Kiểm Tra Lossless Thật

class Spectrum(val rate: Int, val cols: List<FloatArray>, val avg: FloatArray, val cutoffHz: Int, val verdict: String, val good: Boolean)

object LosslessCheck {
    private const val N = 4096

    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size; var j = 0
        for (i in 1 until n) { var bit = n shr 1; while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }; j = j xor bit
            if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var len = 2
        while (len <= n) { val ang = -2 * PI / len; val wr = cos(ang); val wi = sin(ang)
            var i = 0
            while (i < n) { var cr = 1.0; var ci = 0.0
                for (k in 0 until len / 2) { val ur = re[i + k]; val ui = im[i + k]; val vr = re[i + k + len / 2] * cr - im[i + k + len / 2] * ci; val vi = re[i + k + len / 2] * ci + im[i + k + len / 2] * cr
                    re[i + k] = ur + vr; im[i + k] = ui + vi; re[i + k + len / 2] = ur - vr; im[i + k + len / 2] = ui - vi
                    val nr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = nr }
                i += len }
            len = len shl 1 }
    }

    /** Decodes ~3 s at 20 %, 50 % and 80 % of the song, mono, as floats. */
    private fun decode(ctx: Context, uri: String): Pair<Int, FloatArray>? {
        val src = if (HiRes.isDsd(uri)) HiRes.dsdToWav(ctx, uri)?.path ?: return null else uri.substringBefore("#cue=")
        val ex = MediaExtractor()
        try {
            if (src.startsWith("/")) ex.setDataSource(src) else ex.setDataSource(ctx, Uri.parse(src), null)
            val ti = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
            ex.selectTrack(ti)
            val fmt = ex.getTrackFormat(ti); val mime = fmt.getString(MediaFormat.KEY_MIME)!!
            val durUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 180_000_000L
            val codec = MediaCodec.createDecoderByType(mime)
            if (Build.VERSION.SDK_INT >= 24) try { fmt.setInteger(MediaFormat.KEY_PCM_ENCODING, android.media.AudioFormat.ENCODING_PCM_FLOAT) } catch (_: Exception) { }
            codec.configure(fmt, null, null, 0); codec.start()
            var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var enc = 2
            val out = ArrayList<Float>()
            val info = MediaCodec.BufferInfo()
            for (pct in listOf(0.2, 0.5, 0.8)) {
                ex.seekTo((durUs * pct).toLong(), MediaExtractor.SEEK_TO_CLOSEST_SYNC); codec.flush()
                val want = out.size + rate * 3; var eos = false; var guard = 0
                while (out.size < want && guard++ < 20000) {
                    if (!eos) { val ii = codec.dequeueInputBuffer(5000); if (ii >= 0) { val b = codec.getInputBuffer(ii)!!; val n = ex.readSampleData(b, 0)
                        if (n < 0) { codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); eos = true } else { codec.queueInputBuffer(ii, 0, n, ex.sampleTime, 0); ex.advance() } } }
                    val oi = codec.dequeueOutputBuffer(info, 5000)
                    if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val of = codec.outputFormat; rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        enc = if (of.containsKey(MediaFormat.KEY_PCM_ENCODING)) of.getInteger(MediaFormat.KEY_PCM_ENCODING) else 2 }
                    else if (oi >= 0) { val b = codec.getOutputBuffer(oi)!!.order(ByteOrder.LITTLE_ENDIAN); b.position(info.offset); b.limit(info.offset + info.size)
                        when (enc) {
                            4 -> { val fb = b.asFloatBuffer(); while (fb.remaining() >= ch) { var s = 0f; repeat(ch) { s += fb.get() }; out += s / ch } }
                            22 -> { val ib = b.asIntBuffer(); while (ib.remaining() >= ch) { var s = 0f; repeat(ch) { s += ib.get() / 2147483648f }; out += s / ch } }
                            21 -> { while (b.remaining() >= 3 * ch) { var s = 0f; repeat(ch) { val v = (b.get().toInt() and 0xff) or ((b.get().toInt() and 0xff) shl 8) or (b.get().toInt() shl 16); s += v / 8388608f }; out += s / ch } }
                            else -> { val sb = b.asShortBuffer(); while (sb.remaining() >= ch) { var s = 0f; repeat(ch) { s += sb.get() / 32768f }; out += s / ch } }
                        }
                        codec.releaseOutputBuffer(oi, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break }
                    else if (eos && oi == MediaCodec.INFO_TRY_AGAIN_LATER) break
                }
            }
            codec.stop(); codec.release()
            return rate to out.toFloatArray()
        } catch (_: Exception) { return null } finally { ex.release() }
    }

    fun analyse(ctx: Context, uri: String): Spectrum? {
        val (rate, pcm) = decode(ctx, uri) ?: return null
        if (pcm.size < N * 4) return null
        val win = DoubleArray(N) { 0.5 - 0.5 * cos(2 * PI * it / (N - 1)) }
        val bins = N / 2; val sum = DoubleArray(bins); var frames = 0
        val cols = ArrayList<FloatArray>()
        val hop = max(N / 2, (pcm.size - N) / 160)
        var p = 0
        while (p + N <= pcm.size) {
            val re = DoubleArray(N) { pcm[p + it] * win[it] }; val im = DoubleArray(N); fft(re, im)
            val col = FloatArray(bins)
            for (k in 0 until bins) { val pw = re[k] * re[k] + im[k] * im[k]; sum[k] += pw; col[k] = (10 * log10(pw + 1e-12)).toFloat() }
            cols += col; frames++; p += hop
        }
        val avg = FloatArray(bins) { (10 * log10(sum[it] / frames + 1e-12)).toFloat() }
        val hz = rate.toDouble() / N
        // reference level: 1–8 kHz; cut-off: the highest 250 Hz band still within 50 dB of it
        fun band(f0: Double, f1: Double): Float { val a = (f0 / hz).toInt().coerceIn(0, bins - 1); val b = (f1 / hz).toInt().coerceIn(a + 1, bins); var s = 0.0; for (k in a until b) s += avg[k]; return (s / (b - a)).toFloat() }
        val ref = band(1000.0, 8000.0)
        var cut = 0.0; var f = 1000.0
        while (f + 250 < rate / 2.0) { if (band(f, f + 250) > ref - 50f) cut = f + 250; f += 250 }
        val cutHz = cut.toInt()
        val (verdict, good) = when {
            cutHz < 16500 -> t("Probably made from an MP3 around 128 kbps (nothing above ${cutHz / 1000} kHz).", "Có thể làm từ MP3 khoảng 128 kbps (không có gì trên ${cutHz / 1000} kHz).") to false
            cutHz < 19500 -> t("Probably made from an MP3 / AAC around 192–256 kbps.", "Có thể làm từ MP3 / AAC khoảng 192–256 kbps.") to false
            cutHz < 20600 -> t("Possibly made from an MP3 320 kbps (cut-off near 20 kHz).", "Có thể làm từ MP3 320 kbps (bị cắt gần 20 kHz).") to false
            rate > 48000 && cutHz < 23500 -> t("Real CD quality, but likely up-sampled: nothing above ${cutHz / 1000} kHz in a ${rate / 1000} kHz file.", "Chất lượng CD thật, nhưng có thể chỉ được nâng lên: file ${rate / 1000} kHz mà không có gì trên ${cutHz / 1000} kHz.") to false
            rate > 48000 -> t("Looks like real Hi-Res: sound goes up to ${cutHz / 1000} kHz.", "Có vẻ Hi-Res thật: âm thanh lên tới ${cutHz / 1000} kHz.") to true
            else -> t("Looks like real lossless (full range to ${cutHz / 1000} kHz).", "Có vẻ Lossless thật (đủ dải tới ${cutHz / 1000} kHz).") to true
        }
        return Spectrum(rate, cols, avg, cutHz, verdict, good)
    }
}

@Composable
fun LosslessCheckScreen(th: JTheme, uri: String, onClose: () -> Unit) {
    BackHandler { onClose() }
    val ctx = LocalContext.current
    var res by remember { mutableStateOf<Spectrum?>(null) }
    var busy by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(uri) { scope.launch { res = withContext(Dispatchers.Default) { try { LosslessCheck.analyse(ctx, uri) } catch (_: Exception) { null } }; busy = false } }
    Column(Modifier.fillMaxSize().background(th.bg).windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Gl.back, th.text) { onClose() }
            Text(t("Is It Really Lossless?", "Kiểm Tra Lossless Thật"), color = th.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(Core.title.value, color = th.muted, fontSize = 13.sp)
        HiRes.now.value?.let { Text(it.label(), color = th.accent, fontSize = 13.sp) }
        Spacer(Modifier.height(10.dp))
        if (busy) Text(t("Listening to three parts of the song…", "Đang nghe thử 3 đoạn của bài…"), color = th.text)
        val r = res
        if (!busy && r == null) Text(t("This file couldn't be read.", "Không đọc được file này."), color = th.text)
        if (r != null) {
            Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black)) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height; val bins = r.avg.size
                    val cw = w / r.cols.size; val rows = 160; val rh = h / rows
                    r.cols.forEachIndexed { ci, col ->
                        for (ri in 0 until rows) { val k0 = ri * bins / rows; val k1 = max(k0 + 1, (ri + 1) * bins / rows); var m = -200f; for (k in k0 until k1) m = max(m, col[k])
                            val v = ((m + 110f) / 90f).coerceIn(0f, 1f)
                            if (v > 0.02f) drawRect(heat(v), Offset(ci * cw, h - (ri + 1) * rh), Size(cw + 0.5f, rh + 0.5f)) }
                    }
                    val y = h - h * r.cutoffHz / (r.rate / 2f)
                    drawLine(Color.White.copy(alpha = 0.8f), Offset(0f, y), Offset(w, y), 1.5f)
                    listOf(5000, 10000, 15000, 20000, 22050, 44100).filter { it < r.rate / 2 }.forEach { f -> val yy = h - h * f / (r.rate / 2f)
                        drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, yy), Offset(w, yy), 1f) }
                }
                Text("${r.rate / 2000} kHz", color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
                Text("0", color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomStart).padding(4.dp))
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF0B1720))) {
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val p = Path(); val bins = r.avg.size
                    for (k in 0 until bins step 2) { val x = size.width * k / bins; val y = size.height * (1f - ((r.avg[k] + 110f) / 100f).coerceIn(0f, 1f)); if (k == 0) p.moveTo(x, y) else p.lineTo(x, y) }
                    drawPath(p, Brush.horizontalGradient(listOf(SKY, ORANGE)), style = Stroke(2f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text((if (r.good) "✓ " else "⚠ ") + r.verdict, color = if (r.good) Color(0xFF7EE3C1) else ORANGE, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(t("Highest sound found: about ${r.cutoffHz / 1000.0} kHz. This is a careful guess from the spectrum, not a certificate.",
                "Âm thanh cao nhất tìm thấy: khoảng ${r.cutoffHz / 1000.0} kHz. Đây là ước đoán theo phổ âm thanh, không phải chứng nhận."), color = th.muted, fontSize = 12.sp)
        }
    }
}

private fun heat(v: Float): Color = when {
    v < 0.33f -> Color(0f, 0f, v * 3f * 0.8f, 1f)
    v < 0.66f -> Color((v - 0.33f) * 3f, 0f, 0.8f - (v - 0.33f) * 2f, 1f)
    else -> Color(1f, (v - 0.66f) * 3f, min(1f, (v - 0.66f) * 1.5f), 1f)
}

