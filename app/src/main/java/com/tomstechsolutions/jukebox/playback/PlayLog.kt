package com.tomstechsolutions.jukebox.playback

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nhật Ký Phát Nhạc (0.9.12): why playback started / stopped, errors, the service ending. Kept in a small file
 * (last 300 lines) so Tom can open it in Thêm › Giới Thiệu and send it if music stops by itself.
 */
object PlayLog {
    private val lines = ArrayDeque<String>()
    private val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US)
    @Volatile private var loaded = false

    private fun file(): File? = Core.app?.let { File(it.filesDir, "play_log.txt") }

    @Synchronized private fun load() {
        if (loaded) return
        loaded = true
        try { file()?.takeIf { it.exists() }?.readLines()?.takeLast(300)?.forEach { lines.addLast(it) } } catch (_: Exception) { }
    }

    @Synchronized fun add(msg: String) {
        load()
        lines.addLast(fmt.format(Date()) + "  " + msg)
        while (lines.size > 300) lines.removeFirst()
        try { file()?.writeText(lines.joinToString("\n")) } catch (_: Exception) { }
        android.util.Log.i("TJPlayLog", msg)
    }

    @Synchronized fun all(): List<String> { load(); return lines.toList() }

    @Synchronized fun clear() { lines.clear(); try { file()?.delete() } catch (_: Exception) { } }

    fun stateName(s: Int) = when (s) { 1 -> "IDLE"; 2 -> "BUFFERING"; 3 -> "READY"; 4 -> "ENDED"; else -> "?$s" }
    fun pwrName(r: Int) = when (r) {
        1 -> "bấm / app"; 2 -> "mất tập trung âm thanh (app khác phát)"; 3 -> "tai nghe rút ra"; 4 -> "từ xa (thẻ / đồng hồ / xe)"
        5 -> "hết bài"; 6 -> "bị ngưng quá lâu"; else -> "lý do $r"
    }
}
