package com.tomstechsolutions.jukebox.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import java.net.HttpURLConnection
import java.net.URL

/**
  * 0.9.16 (from Tom's Car 0.9.37 #463 / #462 / #465): the radio stream goes through one connection that keeps the last ~10 minutes in memory.
 *  - the player reads from that memory ("tap://…"), so Tom can go back 30 seconds and come back to live;
 *  - the song name the station sends inside the stream (ICY StreamTitle) is read here;
 *  - every byte is counted, for the "MB hôm nay" line; the recorder takes its bytes from here too (no second connection).
 * Only for plain MP3 / AAC streams; anything else (HLS playlists, Ogg) plays straight from the station as before.
 */
object RadioTap {
    private const val CAP = 12 * 1024 * 1024
    private val buf = ByteArray(CAP)
    private val lock = Object()
    @Volatile var gen = 0; private set
    @Volatile var written = 0L; private set
    @Volatile var title = ""; private set
    @Volatile var bps = 16000.0; private set          // bytes per second of the stream
    @Volatile private var brHeader = 0
    @Volatile private var startAt = 0L
    @Volatile var ok = false; private set              // the stream answered with MP3 / AAC sound
    @Volatile var failed = false; private set
    @Volatile var codec = ""; private set
    var onTitle: (String) -> Unit = {}
    var onBytes: (Long) -> Unit = {}

    fun active(g: Int) = g == gen && ok && !failed

    /** Opens the station; returns the session number. Call [waitReady] to know if the player can use it. */
    fun start(url: String, ua: String): Int {
        val g: Int
        synchronized(lock) { gen++; g = gen; written = 0; title = ""; ok = false; failed = false; codec = ""; brHeader = 0; bps = 16000.0; startAt = System.currentTimeMillis(); lock.notifyAll() }
        Thread({ pump(g, url, ua) }, "RadioTap").start()
        return g
    }
    fun stop() { synchronized(lock) { gen++; lock.notifyAll() } }
    fun waitReady(g: Int, ms: Long): Boolean {
        val end = System.currentTimeMillis() + ms
        synchronized(lock) { while (g == gen && !failed && !(ok && written >= 16 * 1024) && System.currentTimeMillis() < end) lock.wait(250) }
        return g == gen && ok && !failed && written >= 16 * 1024
    }

    private fun pump(g: Int, url0: String, ua: String) {
        var tries = 0
        while (g == gen && tries < 30) {
            var c: HttpURLConnection? = null
            try {
                var u = url0; var hops = 0
                while (true) {
                    c = URL(u).openConnection() as HttpURLConnection
                    c.instanceFollowRedirects = false; c.connectTimeout = 10000; c.readTimeout = 15000
                    c.setRequestProperty("User-Agent", ua); c.setRequestProperty("Icy-MetaData", "1")
                    val code = c.responseCode
                    if (code in 300..399 && hops++ < 6) { u = URL(URL(u), c.getHeaderField("Location")).toString(); c.disconnect(); continue }
                    if (code >= 400) throw java.io.IOException("HTTP $code")
                    break
                }
                val ct = (c!!.contentType ?: "").lowercase()
                val good = ct.contains("mpeg") || ct.contains("mp3") || ct.contains("aac") || ct.contains("mp4a")
                if (!good) { synchronized(lock) { if (g == gen) { failed = true; lock.notifyAll() } }; return }
                codec = if (ct.contains("aac") || ct.contains("mp4a")) "AAC" else "MP3"
                brHeader = (c.getHeaderField("icy-br") ?: "").split(",")[0].trim().toIntOrNull() ?: 0
                if (brHeader in 16..512) bps = brHeader * 125.0
                val metaInt = (c.getHeaderField("icy-metaint") ?: "").trim().toIntOrNull() ?: 0
                synchronized(lock) { if (g == gen) { ok = true; lock.notifyAll() } }
                val inp = c.inputStream.buffered(32 * 1024)
                val chunk = ByteArray(16 * 1024)
                var toMeta = metaInt
                while (g == gen) {
                    val want = if (metaInt > 0) minOf(chunk.size, toMeta) else chunk.size
                    val n = inp.read(chunk, 0, want); if (n < 0) break
                    put(g, chunk, n); tries = 0
                    if (metaInt > 0) { toMeta -= n
                        if (toMeta == 0) { val len = inp.read() * 16
                            if (len > 0) { val mb = ByteArray(len); var got = 0; while (got < len) { val r = inp.read(mb, got, len - got); if (r < 0) break; got += r }
                                val s = String(mb, 0, got, Charsets.UTF_8).let { fixLatin(it, mb, got) }
                                val t = Regex("StreamTitle='(.*?)';").find(s)?.groupValues?.get(1)?.trim() ?: ""
                                if (t != title && g == gen) { title = t; onTitle(t) } }
                            toMeta = metaInt } }
                }
            } catch (_: Exception) { } finally { try { c?.disconnect() } catch (_: Exception) {} }
            if (g != gen) return
            tries++; Thread.sleep(2000)
        }
        synchronized(lock) { if (g == gen && !ok) { failed = true; lock.notifyAll() } }
    }
    /** Some stations send the song name in Latin-1, not UTF-8 */
    private fun fixLatin(s: String, b: ByteArray, n: Int): String = if (s.contains('\uFFFD')) String(b, 0, n, Charsets.ISO_8859_1) else s

    private fun put(g: Int, b: ByteArray, n: Int) {
        synchronized(lock) {
            if (g != gen) return
            var off = 0; var left = n
            while (left > 0) { val p = (written % CAP).toInt(); val k = minOf(left, CAP - p); System.arraycopy(b, off, buf, p, k); off += k; left -= k; written += k }
            val sec = (System.currentTimeMillis() - startAt) / 1000.0
            if (brHeader !in 16..512 && sec > 20) bps = maxOf(4000.0, written / sec)   /* measured, after the first burst settles */
            lock.notifyAll()
        }
        onBytes(n.toLong())
    }
    /** Oldest byte still kept. */
    fun oldest(): Long = maxOf(0L, written - CAP + 256 * 1024)

    /** Blocks until bytes at [pos] exist (or the session ends). -1 = end. */
    fun read(g: Int, pos: Long, out: ByteArray, off: Int, len: Int): Int {
        synchronized(lock) {
            val end = System.currentTimeMillis() + 30_000
            while (g == gen && written <= pos && !failed && System.currentTimeMillis() < end) lock.wait(500)
            if (g != gen || written <= pos) return -1
            val from = pos
            val p = (from % CAP).toInt()
            val k = minOf(len.toLong(), written - from, (CAP - p).toLong()).toInt()
            System.arraycopy(buf, p, out, off, k)
            return k
        }
    }
    fun uri(g: Int, pos: Long): String = "tap://s/$g/$pos"
}

/** Reads "tap://s/<session>/<start byte>" from [RadioTap]. */
@androidx.annotation.OptIn(UnstableApi::class)
class TapSource : BaseDataSource(true) {
    private var uri: Uri? = null
    private var g = 0
    private var pos = 0L
    override fun open(spec: DataSpec): Long {
        uri = spec.uri; val p = spec.uri.pathSegments
        g = p.getOrNull(0)?.toIntOrNull() ?: -1; pos = (p.getOrNull(1)?.toLongOrNull() ?: 0L) + spec.position
        pos = maxOf(pos, RadioTap.oldest())
        transferInitializing(spec); transferStarted(spec)
        return C.LENGTH_UNSET.toLong()
    }
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (pos < RadioTap.oldest()) pos = RadioTap.oldest()   /* Tom paused longer than the memory holds: carry on from the oldest part kept */
        val n = RadioTap.read(g, pos, buffer, offset, length)
        if (n < 0) return C.RESULT_END_OF_INPUT
        pos += n; bytesTransferred(n); return n
    }
    override fun getUri(): Uri? = uri
    override fun close() { if (uri != null) { uri = null; transferEnded() } }
}

/** The player's sources: tap:// from memory, everything else as before. */
@androidx.annotation.OptIn(UnstableApi::class)
class TapFactory(ctx: Context) : DataSource.Factory {
    private val def = DefaultDataSource.Factory(ctx)
    override fun createDataSource(): DataSource = object : DataSource {
        private var d: DataSource? = null
        private val ls = ArrayList<TransferListener>()
        override fun addTransferListener(l: TransferListener) { ls.add(l) }
        override fun open(spec: DataSpec): Long {
            val s: DataSource = if (spec.uri.scheme == "tap") TapSource() else def.createDataSource()
            ls.forEach { s.addTransferListener(it) }; d = s
            return s.open(spec)
        }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = d?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
        override fun getUri(): Uri? = d?.uri
        override fun getResponseHeaders(): Map<String, List<String>> = d?.responseHeaders ?: emptyMap()
        override fun close() { try { d?.close() } finally { d = null } }
    }
}
