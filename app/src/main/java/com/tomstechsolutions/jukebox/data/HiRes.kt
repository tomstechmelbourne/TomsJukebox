package com.tomstechsolutions.jukebox.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import com.tomstechsolutions.jukebox.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What one song file really is: format, bit depth, sample rate. */
data class AudioInfo(val codec: String, val bits: Int, val rate: Int, val channels: Int, val kbps: Int, val lossless: Boolean) {
    val hiRes get() = lossless && (bits >= 24 || rate > 48000)
    /** "FLAC · 24-bit / 96 kHz · Hi-Res" */
    fun label(): String = buildString {
        append(codec)
        if (lossless && bits > 0) append(" · $bits-bit") else if (!lossless && kbps > 0) append(" · $kbps kbps")
        if (rate > 0) append(if (lossless && bits > 0) " / " else " · ").append(khz(rate))
        if (hiRes) append(" · Hi-Res")
    }
    companion object {
        fun khz(r: Int) = if (r % 1000 == 0) "${r / 1000} kHz" else String.format("%.1f kHz", r / 1000f)
    }
}

/**
 * Hi-Res tools (0.9.10): reads the real format of a song (FLAC STREAMINFO, or Android's extractor), FLAC tags
 * (ReplayGain, an embedded CUE sheet), CUE files, and turns DSD (.dsf / .dff) into 24-bit PCM so it can play.
 */
object HiRes {
    val now = mutableStateOf<AudioInfo?>(null)       // the song playing now
    private val cache = HashMap<String, AudioInfo?>()
    private val losslessCodecs = setOf("FLAC", "ALAC", "WAV", "AIFF", "PCM", "DSD", "APE", "WAVPACK")

    // ------------------------------------------------------------------ reading files
    private fun open(ctx: Context, uri: String): InputStream? = try {
        if (uri.startsWith("/")) File(uri).inputStream() else ctx.contentResolver.openInputStream(Uri.parse(uri))
    } catch (_: Exception) { null }

    private fun InputStream.readFully(n: Int): ByteArray? { val b = ByteArray(n); var o = 0; while (o < n) { val r = read(b, o, n - o); if (r <= 0) return null; o += r }; return b }
    private fun InputStream.skipFully(n: Long) { var left = n; while (left > 0) { val s = skip(left); if (s <= 0) { if (read() < 0) return; left-- } else left -= s } }

    class Flac(val rate: Int, val channels: Int, val bits: Int, val samples: Long, val tags: Map<String, String>, val cue: List<Pair<Int, Long>>)   // cue: track no → start sample

    /** FLAC header: STREAMINFO, Vorbis comments and the CUESHEET block, without reading the music. */
    fun readFlac(ctx: Context, uri: String): Flac? = open(ctx, uri)?.use { s0 ->
        val s = s0.buffered(64 * 1024)
        var head = s.readFully(4) ?: return null
        if (String(head, 0, 3, Charsets.ISO_8859_1) == "ID3") {        // skip an ID3v2 tag some FLACs have
            val h = s.readFully(6) ?: return null
            val size = ((h[2].toInt() and 0x7f) shl 21) or ((h[3].toInt() and 0x7f) shl 14) or ((h[4].toInt() and 0x7f) shl 7) or (h[5].toInt() and 0x7f)
            s.skipFully(size.toLong()); head = s.readFully(4) ?: return null
        }
        if (String(head, Charsets.ISO_8859_1) != "fLaC") return null
        var rate = 0; var ch = 0; var bits = 0; var total = 0L
        val tags = HashMap<String, String>(); val cue = ArrayList<Pair<Int, Long>>()
        var last = false; var guard = 0
        while (!last && guard++ < 64) {
            val bh = s.readFully(4) ?: break
            last = (bh[0].toInt() and 0x80) != 0
            val type = bh[0].toInt() and 0x7f
            val len = ((bh[1].toInt() and 0xff) shl 16) or ((bh[2].toInt() and 0xff) shl 8) or (bh[3].toInt() and 0xff)
            when (type) {
                0 -> { val b = s.readFully(len) ?: break; fun u(i: Int) = b[i].toInt() and 0xff
                    rate = (u(10) shl 12) or (u(11) shl 4) or (u(12) shr 4); ch = ((u(12) shr 1) and 7) + 1; bits = (((u(12) and 1) shl 4) or (u(13) shr 4)) + 1
                    total = ((u(13) and 0x0f).toLong() shl 32) or (u(14).toLong() shl 24) or (u(15).toLong() shl 16) or (u(16).toLong() shl 8) or u(17).toLong() }
                4 -> { val b = s.readFully(len) ?: break; var p = 0
                    fun le(): Int { val v = (b[p].toInt() and 0xff) or ((b[p + 1].toInt() and 0xff) shl 8) or ((b[p + 2].toInt() and 0xff) shl 16) or ((b[p + 3].toInt() and 0xff) shl 24); p += 4; return v }
                    try { val vl = le(); p += vl; val n = le()
                        repeat(n) { val l = le(); val kv = String(b, p, l, Charsets.UTF_8); p += l
                            val k = kv.substringBefore('=').uppercase(); if (k.isNotBlank()) tags[k] = kv.substringAfter('=') }
                    } catch (_: Exception) { } }
                5 -> { val b = s.readFully(len) ?: break
                    try { var p = 128 + 8 + 1 + 258; val nt = b[p].toInt() and 0xff; p++
                        fun u64(): Long { var v = 0L; repeat(8) { v = (v shl 8) or (b[p++].toLong() and 0xff) }; return v }
                        repeat(nt) { val off = u64(); val num = b[p].toInt() and 0xff; p += 1 + 12 + 1 + 13; val ni = b[p].toInt() and 0xff; p++
                            var start = off
                            repeat(ni) { val io = u64(); val inum = b[p].toInt() and 0xff; p += 4; if (inum == 1) start = off + io }
                            if (num in 1..99) cue += num to start }
                    } catch (_: Exception) { } }
                else -> s.skipFully(len.toLong())
            }
        }
        if (rate <= 0) null else Flac(rate, ch, bits, total, tags, cue)
    }

    /** Format of any file. FLAC from its own header, others from Android's extractor. */
    fun info(ctx: Context, uri: String, mimeHint: String = ""): AudioInfo? {
        val base = uri.substringBefore("#cue=")
        cache[base]?.let { return it }
        val r: AudioInfo? = try {
            readFlac(ctx, base)?.let { AudioInfo("FLAC", it.bits, it.rate, it.channels, 0, true) } ?: run {
                if (isDsd(base, mimeHint)) return@run dsdInfo(ctx, base)
                val ex = MediaExtractor()
                try {
                    if (base.startsWith("/")) ex.setDataSource(base) else ex.setDataSource(ctx, Uri.parse(base), null)
                    val f = (0 until ex.trackCount).map { ex.getTrackFormat(it) }.firstOrNull { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return@run null
                    val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                    val rate = if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) f.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 0
                    val ch = if (f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2
                    val kbps = if (f.containsKey(MediaFormat.KEY_BIT_RATE)) f.getInteger(MediaFormat.KEY_BIT_RATE) / 1000 else 0
                    var bits = if (f.containsKey("bits-per-sample")) f.getInteger("bits-per-sample") else 0
                    if (bits == 0 && f.containsKey(MediaFormat.KEY_PCM_ENCODING)) bits = when (f.getInteger(MediaFormat.KEY_PCM_ENCODING)) { 3 -> 8; 2 -> 16; 21 -> 24; 22, 4 -> 32; else -> 0 }
                    val codec = when {
                        "flac" in mime -> "FLAC"; "alac" in mime -> "ALAC"; "raw" in mime || "wav" in mime || "pcm" in mime -> "WAV"
                        "mpeg" in mime && "mp4" !in mime -> "MP3"; "mp4a" in mime || "aac" in mime -> "AAC"; "opus" in mime -> "Opus"; "vorbis" in mime -> "Ogg"
                        else -> mime.substringAfter('/').uppercase()
                    }
                    val lossless = codec in losslessCodecs
                    if (lossless && bits == 0) bits = 16
                    AudioInfo(codec, bits, rate, ch, kbps, lossless)
                } finally { ex.release() }
            }
        } catch (_: Exception) { null }
        cache[base] = r
        if (r != null) remember(base, r)
        return r
    }

    // ---- a small saved list so the library filter knows which songs are lossless / Hi-Res ----
    private var savedLoaded = false
    private val saved = HashMap<String, String>()
    private fun file(ctx: Context) = File(ctx.filesDir, "hires.tsv")
    private fun loadSaved(ctx: Context) { if (savedLoaded) return; savedLoaded = true
        try { file(ctx).forEachLine { l -> val p = l.split('\t'); if (p.size == 2) saved[p[0]] = p[1] } } catch (_: Exception) { } }
    private fun remember(uri: String, i: AudioInfo) { saved[uri] = (if (i.hiRes) "H" else if (i.lossless) "L" else "N") }
    fun flush(ctx: Context) { try { file(ctx).writeText(saved.entries.joinToString("\n") { "${it.key}\t${it.value}" }) } catch (_: Exception) { } }
    val scanned = mutableStateOf(0)

    fun quickLossless(t: Track): Boolean { val m = t.mime.lowercase(); return "flac" in m || "alac" in m || "wav" in m || "aiff" in m || "dsd" in m || "dsf" in m || "ape" in m || "wavpack" in m || "x-dff" in m }
    fun kind(ctx: Context, t: Track): String { loadSaved(ctx); return saved[t.uri.substringBefore("#cue=")] ?: if (quickLossless(t)) "L?" else "N" }

    /** Reads every lossless song once (in the background) so "Hi-Res" knows the bit depth and sample rate. */
    suspend fun scanLibrary(ctx: Context) = withContext(Dispatchers.IO) {
        loadSaved(ctx)
        var n = 0
        Library.all.value.filter { quickLossless(it) && it.uri.substringBefore("#cue=") !in saved }.distinctBy { it.uri.substringBefore("#cue=") }.forEach { t ->
            info(ctx, t.uri, t.mime); n++; if (n % 20 == 0) { scanned.value = n; flush(ctx) }
        }
        scanned.value = n; flush(ctx)
    }

    // ------------------------------------------------------------------ CUE
    data class CueTrack(val no: Int, val title: String, val performer: String, val startMs: Long)
    class Cue(val album: String, val performer: String, val file: String, val tracks: List<CueTrack>)

    fun parseCue(text: String): Cue? {
        var album = ""; var perf = ""; var file = ""; val list = ArrayList<CueTrack>()
        var cur: Int? = null; var tTitle = ""; var tPerf = ""
        fun q(s: String) = s.trim().removeSurrounding("\"").trim()
        text.lineSequence().map { it.trim() }.forEach { l ->
            val up = l.uppercase()
            when {
                up.startsWith("FILE ") -> { if (file.isEmpty()) file = l.substring(5).let { r -> if (r.trim().startsWith("\"")) r.trim().substringAfter('"').substringBefore('"') else r.trim().substringBeforeLast(' ') } }
                up.startsWith("TRACK ") -> { cur = up.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull(); tTitle = ""; tPerf = "" }
                up.startsWith("TITLE ") -> if (cur == null) album = q(l.substring(6)) else tTitle = q(l.substring(6))
                up.startsWith("PERFORMER ") -> if (cur == null) perf = q(l.substring(10)) else tPerf = q(l.substring(10))
                up.startsWith("INDEX 01 ") && cur != null -> {
                    val p = l.substring(9).trim().split(':').mapNotNull { it.trim().toIntOrNull() }
                    if (p.size == 3) list += CueTrack(cur!!, tTitle, tPerf, (p[0] * 60_000L + p[1] * 1000L + p[2] * 1000L / 75))
                }
            }
        }
        return if (list.size >= 2) Cue(album, perf, file, list) else null
    }

    /** Splits one long FLAC (with an embedded CUE sheet) or a file with a matching .cue into songs. */
    fun splitByCue(base: Track, cue: Cue?, flac: Flac?): List<Track> {
        val starts: List<Triple<Int, Long, Pair<String, String>>> = when {
            cue != null -> cue.tracks.map { Triple(it.no, it.startMs, it.title to it.performer) }
            flac != null && flac.cue.size >= 2 -> flac.cue.filter { it.first in 1..99 }.map { Triple(it.first, it.second * 1000 / flac.rate, "" to "") }
            else -> return listOf(base)
        }
        val totalMs = if (base.durationMs > 0) base.durationMs else flac?.let { it.samples * 1000 / it.rate } ?: 0L
        return starts.mapIndexed { i, (no, start, tp) ->
            val end = starts.getOrNull(i + 1)?.second ?: totalMs
            base.copy(id = -(5_000_000_000L + kotlin.math.abs(base.id) * 100 + no), uri = base.uri + "#cue=$start-${if (i == starts.size - 1) 0 else end}",
                title = tp.first.ifBlank { (cue?.album ?: base.album).ifBlank { base.title } + " – " + String.format("%02d", no) },
                artist = tp.second.ifBlank { cue?.performer?.ifBlank { null } ?: base.artist },
                album = cue?.album?.ifBlank { null } ?: base.album, trackNo = no, durationMs = if (end > start) end - start else 0)
        }
    }

    /** "content://…#cue=12000-185000" → real uri, start ms, end ms (0 = to the end). */
    fun cueParts(uri: String): Triple<String, Long, Long>? {
        if (!uri.contains("#cue=")) return null
        val p = uri.substringAfter("#cue=").split('-')
        return Triple(uri.substringBefore("#cue="), p.getOrNull(0)?.toLongOrNull() ?: 0L, p.getOrNull(1)?.toLongOrNull() ?: 0L)
    }

    // ------------------------------------------------------------------ ReplayGain
    /** dB from a tag like "-6.54 dB". */
    fun gainDb(s: String?): Float? = s?.trim()?.lowercase()?.removeSuffix("db")?.trim()?.toFloatOrNull()

    // ------------------------------------------------------------------ DSD
    fun isDsd(uri: String, mime: String = ""): Boolean {
        val m = mime.lowercase(); val u = uri.lowercase()
        if ("dsf" in m || "dsd" in m || "dff" in m) return true
        if (u.endsWith(".dsf") || u.endsWith(".dff")) return true
        return Library.all.value.firstOrNull { it.uri == uri }?.let { t -> val mm = t.mime.lowercase(); "dsf" in mm || "dsd" in mm || "dff" in mm || t.title.lowercase().endsWith(".dsf") } ?: false
    }

    private fun dsdInfo(ctx: Context, uri: String): AudioInfo? = open(ctx, uri)?.use { s ->
        val h = s.readFully(92) ?: return null
        val tag = String(h, 0, 4, Charsets.ISO_8859_1)
        if (tag == "DSD ") { fun le(i: Int) = (h[i].toInt() and 0xff) or ((h[i + 1].toInt() and 0xff) shl 8) or ((h[i + 2].toInt() and 0xff) shl 16) or ((h[i + 3].toInt() and 0xff) shl 24)
            AudioInfo("DSD", 1, le(28 + 28), le(28 + 24), 0, true) }
        else if (tag == "FRM8") AudioInfo("DSD", 1, 2822400, 2, 0, true) else null
    }

    /**
     * DSD (1-bit, 2.8 MHz and up) → 24-bit PCM WAV at 1/32 of the DSD rate (DSD64 → 88.2 kHz), with a 128-tap low-pass filter
     * done through byte look-up tables. Runs on the player's loading thread; the WAV is kept in the cache folder (last 2 songs).
     */
    fun dsdToWav(ctx: Context, uri: String): File? {
        val dir = File(ctx.cacheDir, "dsd").apply { mkdirs() }
        val out = File(dir, "dsd_" + Integer.toHexString(uri.hashCode()) + ".wav")
        if (out.exists() && out.length() > 1000) { out.setLastModified(System.currentTimeMillis()); return out }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(1)?.forEach { it.delete() }
        val tmp = File(dir, out.name + ".part")
        val ok = try { open(ctx, uri)?.use { convert(it.buffered(1 shl 16), tmp) } ?: false } catch (_: Exception) { false }
        return if (ok && tmp.renameTo(out)) out else { tmp.delete(); null }
    }

    private const val TAPS = 128
    private val coef: DoubleArray by lazy {
        // windowed sinc, cut-off 24 kHz at 2.8224 MHz (scaled the same for higher DSD rates), Blackman window
        val fc = 24000.0 / 2822400.0
        val c = DoubleArray(TAPS) { n -> val x = n - (TAPS - 1) / 2.0
            val sinc = if (x == 0.0) 2 * fc else sin(2 * PI * fc * x) / (PI * x)
            val w = 0.42 - 0.5 * cos(2 * PI * n / (TAPS - 1)) + 0.08 * cos(4 * PI * n / (TAPS - 1))
            sinc * w }
        val sum = c.sum(); DoubleArray(TAPS) { c[it] / sum }
    }
    /** table[bytePos][byte] = filter output contribution of those 8 bits (MSB-first order). */
    private val tableMsb: Array<DoubleArray> by lazy { Array(TAPS / 8) { bp -> DoubleArray(256) { v -> var s = 0.0; for (b in 0 until 8) { val bit = (v shr (7 - b)) and 1; s += coef[bp * 8 + b] * (if (bit == 1) 1.0 else -1.0) }; s } } }

    private fun convert(ins: InputStream, out: File): Boolean {
        val head = ins.readFully(4) ?: return false
        val tag = String(head, Charsets.ISO_8859_1)
        var channels: Int; var rate: Int; var lsbFirst: Boolean; var block: Int; var dataLen: Long
        if (tag == "DSD ") {
            val rest = ins.readFully(24) ?: return false          // DSD chunk rest (size 28)
            val fmtHead = ins.readFully(12) ?: return false
            fun le32(b: ByteArray, i: Int) = (b[i].toInt() and 0xff) or ((b[i + 1].toInt() and 0xff) shl 8) or ((b[i + 2].toInt() and 0xff) shl 16) or ((b[i + 3].toInt() and 0xff) shl 24)
            fun le64(b: ByteArray, i: Int): Long { var v = 0L; for (k in 7 downTo 0) v = (v shl 8) or (b[i + k].toLong() and 0xff); return v }
            val fmtSize = le64(fmtHead, 4); val fmt = ins.readFully((fmtSize - 12).toInt()) ?: return false
            channels = le32(fmt, 12); rate = le32(fmt, 16); val bps = le32(fmt, 20); block = le32(fmt, 32)
            lsbFirst = bps == 1
            val dh = ins.readFully(12) ?: return false
            dataLen = le64(dh, 4) - 12
            if (rest.isEmpty()) return false
        } else if (tag == "FRM8") {
            // DSDIFF: big-endian chunks; find PROP/FS, CHNL, then the "DSD " sound data (bytes interleaved per channel, MSB first)
            ins.readFully(8) ?: return false; ins.readFully(4) ?: return false   // size + "DSD "
            channels = 2; rate = 2822400; lsbFirst = false; block = 1; dataLen = 0
            fun be64(b: ByteArray, i: Int): Long { var v = 0L; for (k in 0 until 8) v = (v shl 8) or (b[i + k].toLong() and 0xff); return v }
            var found = false
            while (!found) {
                val ch = ins.readFully(12) ?: return false
                val id = String(ch, 0, 4, Charsets.ISO_8859_1); val size = be64(ch, 4)
                when (id) {
                    "PROP" -> { ins.readFully(4); var left = size - 4
                        while (left > 0) { val sh = ins.readFully(12) ?: return false; val sid = String(sh, 0, 4, Charsets.ISO_8859_1); val ss = be64(sh, 4)
                            val body = ins.readFully(ss.toInt()) ?: return false; if (ss % 2 == 1L) ins.read()
                            if (sid == "FS  ") rate = ((body[0].toInt() and 0xff) shl 24) or ((body[1].toInt() and 0xff) shl 16) or ((body[2].toInt() and 0xff) shl 8) or (body[3].toInt() and 0xff)
                            if (sid == "CHNL") channels = ((body[0].toInt() and 0xff) shl 8) or (body[1].toInt() and 0xff)
                            left -= 12 + ss + (ss % 2) } }
                    "DSD " -> { dataLen = size; found = true }
                    else -> ins.skipFully(size + (size % 2))
                }
            }
        } else return false
        if (channels !in 1..8 || rate < 2_000_000) return false
        val dec = 32; val outRate = rate / dec
        val frames = (dataLen / channels * 8 / dec)
        val dataBytes = frames * channels * 3
        out.outputStream().buffered(1 shl 16).use { o ->
            fun w32(v: Int) { o.write(v and 0xff); o.write((v shr 8) and 0xff); o.write((v shr 16) and 0xff); o.write((v shr 24) and 0xff) }
            fun w16(v: Int) { o.write(v and 0xff); o.write((v shr 8) and 0xff) }
            o.write("RIFF".toByteArray()); w32((36 + dataBytes).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()); o.write("WAVE".toByteArray())
            o.write("fmt ".toByteArray()); w32(16); w16(1); w16(channels); w32(outRate); w32(outRate * channels * 3); w16(channels * 3); w16(24)
            o.write("data".toByteArray()); w32(dataBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            val nb = TAPS / 8                                  // bytes of history per channel
            val hist = Array(channels) { ByteArray(nb) }       // ring of the last nb bytes (MSB-first order)
            val pos = IntArray(channels); val got = IntArray(channels)
            val rev = IntArray(256) { v -> var r = 0; for (b in 0 until 8) if ((v shr b) and 1 == 1) r = r or (1 shl (7 - b)); r }
            val step = dec / 8                                 // 4 new bytes per output sample
            val tbl = tableMsb
            val acc = IntArray(channels)
            fun push(c: Int, b0: Int) {
                val b = if (lsbFirst) rev[b0 and 0xff] else (b0 and 0xff)
                hist[c][pos[c]] = b.toByte(); pos[c] = (pos[c] + 1) % nb; got[c]++
            }
            fun sample(c: Int): Int { var s = 0.0; val h = hist[c]; val p = pos[c]
                for (k in 0 until nb) s += tbl[k][h[(p + k) % nb].toInt() and 0xff]
                return (s * 8_388_607).toInt().coerceIn(-8_388_608, 8_388_607) }
            fun emitIfReady() {
                if (got.all { it >= step }) { for (c in 0 until channels) { got[c] -= step; acc[c] = sample(c) }
                    for (c in 0 until channels) { val v = acc[c]; o.write(v and 0xff); o.write((v shr 8) and 0xff); o.write((v shr 16) and 0xff) } }
            }
            var left = dataLen
            if (tag == "DSD ") {
                val buf = ByteArray(block * channels)
                while (left > 0) {
                    val n = ins.readFully(buf.size) ?: break; left -= n.size
                    // one block per channel; walk them together byte by byte
                    for (i in 0 until block) { for (c in 0 until channels) push(c, buf[c * block + i].toInt()); emitIfReady() }
                }
            } else {
                val buf = ByteArray(channels * 4096)
                while (left > 0) {
                    val want = minOf(buf.size.toLong(), left).toInt() / channels * channels; if (want <= 0) break
                    val n = ins.readFully(want) ?: break; left -= n.size
                    var i = 0; while (i + channels <= n.size) { for (c in 0 until channels) push(c, n[i + c].toInt()); i += channels; emitIfReady() }
                }
            }
        }
        return true
    }
}
