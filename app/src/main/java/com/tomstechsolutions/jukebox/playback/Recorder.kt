package com.tomstechsolutions.jukebox.playback

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.data.Net
import com.tomstechsolutions.jukebox.t
import java.io.File
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

/** Thâu âm radio: saves the station's original stream bytes (no re-encoding = the best quality the station sends)
 *  into Music/Tom's Jukebox/Recordings. Reconnects if the stream drops. Keeps going when the sleep timer fires. */
class Recorder(private val ctx: Context) {
    @Volatile private var running = false
    private var worker: Thread? = null

    fun start(name: String, url: String, codec: String) {
        if (running) return
        running = true
        Core.recording.value = true
        Core.recordedBytes.value = 0
        worker = thread(name = "recorder") {
            val ext = when {
                codec.contains("AAC", true) -> "aac"
                codec.contains("OGG", true) || codec.contains("VORBIS", true) -> "ogg"
                codec.contains("OPUS", true) -> "opus"
                codec.contains("FLAC", true) -> "flac"
                else -> "mp3"
            }
            fun clean(x: String) = x.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
            fun stampNow() = SimpleDateFormat("yyyy-MM-dd HH.mm", Locale.US).format(Date())
            var file = "${clean(name)} ${stampNow()}.$ext"
            var out: OutputStream? = null
            var pendingUri: Uri? = null
            val saved = mutableListOf<String>()
            fun open(fname: String) {
                if (Build.VERSION.SDK_INT >= 29) {
                    val cv = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, fname)
                        put(MediaStore.Audio.Media.MIME_TYPE, if (ext == "mp3") "audio/mpeg" else "audio/$ext")
                        put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Tom's Jukebox/Recordings")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    pendingUri = ctx.contentResolver.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), cv)
                    out = pendingUri?.let { ctx.contentResolver.openOutputStream(it) }
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Tom's Jukebox/Recordings")
                    dir.mkdirs()
                    out = File(dir, fname).outputStream()
                }
                if (out == null) throw java.io.IOException("cannot write")
            }
            fun close(fname: String) {
                try { out?.flush(); out?.close() } catch (_: Exception) { }
                out = null
                if (Build.VERSION.SDK_INT >= 29 && pendingUri != null) {
                    ctx.contentResolver.update(pendingUri!!, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                }
                pendingUri = null
                saved += fname
            }
            try {
                open(file)
                var tries = 0
                var lastTitle: String? = null
                while (running && tries < 20) {
                    try {
                        val c = URL(url).openConnection() as HttpURLConnection
                        c.connectTimeout = 10000; c.readTimeout = 15000
                        c.setRequestProperty("User-Agent", Net.UA)
                        c.setRequestProperty("Icy-MetaData", "1")
                        val metaInt = c.getHeaderField("icy-metaint")?.toIntOrNull() ?: 0
                        c.inputStream.use { inp ->
                            val buf = ByteArray(16 * 1024)
                            var untilMeta = metaInt
                            while (running) {
                                val want = if (metaInt > 0) minOf(buf.size, untilMeta) else buf.size
                                val n = inp.read(buf, 0, want)
                                if (n < 0) break
                                out!!.write(buf, 0, n)
                                Core.recordedBytes.value = Core.recordedBytes.value + n
                                tries = 0
                                if (metaInt > 0) {
                                    untilMeta -= n
                                    if (untilMeta == 0) {
                                        val len = inp.read() * 16
                                        if (len > 0) {
                                            val mb = ByteArray(len); var got = 0
                                            while (got < len) { val r = inp.read(mb, got, len - got); if (r < 0) break; got += r }
                                            val meta = String(mb, 0, got, Charsets.UTF_8)
                                            val title = Regex("StreamTitle='(.*?)';").find(meta)?.groupValues?.get(1)?.trim().orEmpty()
                                            if (title.isNotBlank() && title != lastTitle) {
                                                if (Prefs.radioSplit.value && lastTitle != null) {
                                                    close(file)
                                                    file = "${clean(name)} ${stampNow()} - ${clean(title)}.$ext"
                                                    open(file)
                                                }
                                                lastTitle = title
                                            }
                                        }
                                        untilMeta = metaInt
                                    }
                                }
                            }
                        }
                        c.disconnect()
                    } catch (_: Exception) { }
                    if (running) { tries++; Thread.sleep(2000) }
                }
                close(file)
                Messages.add(if (saved.size <= 1) t("Recording saved: Music/Tom's Jukebox/Recordings/$file", "Đã lưu bản thâu: Music/Tom's Jukebox/Recordings/$file")
                    else t("${saved.size} recordings saved (one per song) in Music/Tom's Jukebox/Recordings", "Đã lưu ${saved.size} bản thâu (mỗi bài một file) trong Music/Tom's Jukebox/Recordings"))
            } catch (e: Exception) {
                try { out?.close() } catch (_: Exception) { }
                Messages.add(t("Recording failed: ", "Thâu âm bị lỗi: ") + (e.message ?: ""))
            }
            running = false
            Core.recording.value = false
        }
    }

    fun stop() { running = false }
    val isRunning get() = running
}
