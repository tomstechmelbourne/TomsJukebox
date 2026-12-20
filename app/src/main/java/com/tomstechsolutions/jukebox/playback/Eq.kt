package com.tomstechsolutions.jukebox.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t
import org.json.JSONObject
import kotlin.math.ln

data class EqPreset(val key: String, val en: String, val vi: String, val gains: FloatArray) {
    val name: String get() = t(en, vi)
}

object EqPresets {
    val FREQS = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    private fun g(vararg v: Number) = FloatArray(10) { v[it].toFloat() }
    /** 0.9.18 (Tom 21/12): like Samsung One UI – few but effective. Tự Chỉnh holds the sliders and Tom's own saved styles. */
    val builtIn = listOf(
        EqPreset("flat", "Balanced", "Cân Bằng", g(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
        EqPreset("bass", "Bass Boost", "Tăng Bass", g(6, 5, 4, 2, 0, 0, 0, 0, 0, 0)),
        EqPreset("clear", "Clear", "Rõ Tiếng", g(-3, -2, -1, 1, 3, 4, 4, 3, 1, 0)),
        EqPreset("dynamic", "Dynamic", "Sống Động", g(5, 4, 2, 0, -1, -1, 1, 3, 4, 5)),
        EqPreset("smooth", "Smooth", "Êm Dịu", g(2, 2, 1, 0, 0, -1, -2, -2, -3, -4)),
        EqPreset("treble", "Treble Boost", "Tăng Treble", g(0, 0, 0, 0, 0, 1, 2, 4, 5, 6)),
    )
    /** One line under the chosen style (Samsung shows a short description). */
    fun describe(key: String): String = when (key) {
        "flat" -> t("The original sound, nothing added or taken away.", "Âm thanh gốc, không thêm bớt.")
        "bass" -> t("Deeper, fuller low notes – good for pop, dance and the car.", "Tiếng trầm dày, chắc hơn – hợp nhạc trẻ, nhạc sàn và nghe trong xe.")
        "clear" -> t("Voices stand out – singing, talk radio, podcasts, bolero, cải lương.", "Giọng hát, giọng nói rõ hơn – hợp radio, podcast, bolero, cải lương.")
        "dynamic" -> t("Bass and treble up together for a lively sound – rock, EDM, hip-hop.", "Bass và treble cùng tăng, nghe sôi động – hợp rock, EDM, hip-hop.")
        "smooth" -> t("Soft on the ears for long or late-night listening – jazz, piano, classical.", "Dịu tai, nghe lâu hay nghe ban đêm không mệt – hợp jazz, piano, nhạc cổ điển.")
        "treble" -> t("Brighter, clearer high notes – acoustic guitar, strings, small earphones.", "Tiếng cao trong và sáng hơn – hợp guitar mộc, đàn dây, tai nghe nhỏ.")
        else -> t("Your own setting: move each band, or save it as your own style.", "Tom tự chỉnh: kéo từng dải theo ý mình, hoặc lưu thành kiểu riêng.")
    }
    /** Styles that were removed in 0.9.18 → the nearest new one. */
    fun migrate(old: String): String = when (old) {
        "flat", "bass", "clear", "dynamic", "smooth", "treble", "manual" -> old
        "bass_light", "bass_super", "headphones" -> "bass"
        "vocal", "bolero", "cailuong", "voice", "laptop" -> "clear"
        "rock", "pop", "dance", "hiphop", "electronic", "vshape", "loud", "car", "bt_speaker", "hall" -> "dynamic"
        "jazz", "classical", "acoustic", "piano", "night", "treble_cut" -> "smooth"
        "treble_light", "treble_super", "bass_cut" -> "treble"
        else -> if (old.startsWith("c:")) old else "flat"
    }

    fun custom(): List<EqPreset> = try {
        val o = JSONObject(Prefs.eqCustom.value.ifBlank { "{}" })
        o.keys().asSequence().map { k ->
            val a = o.getJSONArray(k); EqPreset("c:$k", k, k, FloatArray(10) { a.optDouble(it, 0.0).toFloat() })
        }.toList()
    } catch (_: Exception) { emptyList() }

    fun saveCustom(name: String, gains: FloatArray) {
        val o = try { JSONObject(Prefs.eqCustom.value.ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }
        o.put(name, org.json.JSONArray(gains.map { it.toDouble() }))
        Prefs.eqCustom.value = o.toString()
    }

    fun all() = builtIn + custom()
    fun byKey(k: String) = all().firstOrNull { it.key == k }

    fun forGenre(genre: String): String? {
        val g = genre.lowercase()
        return when {
            "rock" in g || "metal" in g || "hip" in g || "rap" in g || "dance" in g || "edm" in g || "house" in g || "electr" in g || "techno" in g || "trance" in g -> "dynamic"
            "jazz" in g || "blues" in g || "classic" in g || "opera" in g || "piano" in g || "instrumental" in g || "hòa tấu" in g || "hoa tau" in g -> "smooth"
            "bolero" in g || "trữ tình" in g || "tru tinh" in g || "cải lương" in g || "cai luong" in g || "dân ca" in g || "ballad" in g || "vocal" in g -> "clear"
            "acoustic" in g || "folk" in g -> "treble"
            "pop" in g -> "bass"
            else -> null
        }
    }

    fun currentGains(): FloatArray =
        Prefs.eqBands.value.split(',').mapNotNull { it.trim().toFloatOrNull() }.let { l -> FloatArray(10) { l.getOrElse(it) { 0f } } }
}

/** Android's own sound effects attached to the player's audio session. Phones have 5 (or more) bands, so the 10
 *  sliders are spread over them on a log-frequency scale. */
class EqEngine {
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var loud: LoudnessEnhancer? = null
    var bands = 0; private set
    var error = ""; private set

    fun attach(session: Int) {
        release()
        if (session == 0) return
        try { eq = Equalizer(1000, session); bands = eq!!.numberOfBands.toInt() } catch (e: Exception) { error = e.message ?: "eq" }
        try { bass = BassBoost(1000, session) } catch (_: Exception) { }
        try { loud = LoudnessEnhancer(session) } catch (_: Exception) { }
        apply()
    }

    fun apply() {
        val on = Prefs.eqOn.value && !Prefs.pureMode.value
        val gains = EqPresets.currentGains()
        val e = eq ?: return
        try {
            e.enabled = on
            val range = e.bandLevelRange
            for (b in 0 until e.numberOfBands) {
                val hz = e.getCenterFreq(b.toShort()) / 1000.0
                var gDb = interp(gains, hz)
                if (hz >= 3000) gDb += Prefs.treble.value
                if (hz <= 150 && Prefs.bass.value < 0) gDb += Prefs.bass.value
                val mb = (gDb * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                e.setBandLevel(b.toShort(), mb.toShort())
            }
            bass?.let { bb ->
                val st = (Prefs.bass.value.coerceAtLeast(0) * 80).coerceIn(0, 1000)
                bb.enabled = on && st > 0
                if (bb.strengthSupported) bb.setStrength(st.toShort())
            }
            loud?.let { l ->
                val peak = gains.maxOrNull() ?: 0f
                l.setTargetGain(0); l.enabled = false
                if (on && Prefs.eqPreset.value == "loud") { l.setTargetGain(800); l.enabled = true }
                else if (on && peak < 0) { l.setTargetGain((-peak * 60).toInt()); l.enabled = true }
            }
        } catch (_: Exception) { }
    }

    private fun interp(g: FloatArray, hz: Double): Float {
        val f = EqPresets.FREQS
        if (hz <= f[0]) return g[0]
        if (hz >= f[9]) return g[9]
        for (i in 0 until 9) if (hz >= f[i] && hz <= f[i + 1]) {
            val k = (ln(hz) - ln(f[i].toDouble())) / (ln(f[i + 1].toDouble()) - ln(f[i].toDouble()))
            return (g[i] + (g[i + 1] - g[i]) * k).toFloat()
        }
        return 0f
    }

    fun release() {
        try { eq?.release() } catch (_: Exception) { }
        try { bass?.release() } catch (_: Exception) { }
        try { loud?.release() } catch (_: Exception) { }
        eq = null; bass = null; loud = null
    }
}
