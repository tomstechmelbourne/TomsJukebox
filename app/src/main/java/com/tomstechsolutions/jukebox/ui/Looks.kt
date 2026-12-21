package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.graphics.Color
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t
import com.tomstechsolutions.jukebox.playback.Core
import java.util.Calendar

/**
 * 0.9.10 "Giao Diện": one list of complete looks. Choosing one sets the skin, the player bar and its buttons, the colours,
 * the time bar, the edge light (inside and cover screen), the visualisation and the opening sound together.
 * 0.9.18: four One UI looks only; nothing to tweak part by part any more.
 */
data class Look(
    val id: String, val en: String, val vi: String, val groups: Set<String>,
    val skin: String, val btn: Int, val theme: String, val edge: Int = -2, val viz: Int = 0,
    val btnColour: String = "white", val edgeColour: String = "cover", val bar: String = "#FBB040",
    val player: String = "card", val sound: Int = 1, val flower: String = "mai", val pack: Int = -1,
) { val name get() = t(en, vi) }

object Looks {
    private fun L(id: String, en: String, vi: String, g: Set<String>, skin: String, btn: Int, theme: String, edge: Int = -2, viz: Int = 0,
                  btnColour: String = "white", edgeColour: String = "cover", bar: String = "#FBB040", player: String = "card", sound: Int = 1, flower: String = "mai") =
        Look("lk:$id", en, vi, g, skin, btn, theme, edge, viz, btnColour, edgeColour, bar, player, sound, flower)

    private val oneui = setOf("basic", "modern")

    val list: List<Look> by lazy {
        // 0.9.18 (Tom 21/12): only the four Samsung One UI looks; choosing one changes the bar, Now Playing, lock screen, buttons, switches and tabs together
        listOf(
            L("oneui", "One UI Dark", "One UI Tối", oneui, "oneui", 13, "lk:oneui", edge = 28, bar = "cover", player = "samsung"),
            L("oneui_light", "One UI Light", "One UI Sáng", oneui, "oneui", 13, "lk:oneui_light", edge = 28, bar = "cover", player = "samsung"),
            L("oneui_frost", "One UI Frosted Cover Glass", "One UI Kính Mờ Theo Ảnh Bìa", oneui, "oneui", 13, "lk:oneui_frost", edge = 28, bar = "cover", player = "samsung"),
            L("oneui_black", "One UI Pure Black", "One UI Đen Tuyền", oneui, "oneui", 13, "lk:oneui_black", edge = 28, bar = "cover", player = "samsung"),
        )
    }

    /** Looks Tom removed in 0.9.12 (anyone using one goes back to Mặc Định). */
    val REMOVED = setOf("lk:double", "lk:woodradio", "lk:winamp", "lk:sonmai", "lk:gold", "lk:hud", "lk:dash", "lk:gachbong")
    /** Their skins, no longer offered on their own either. */
    val REMOVED_SKINS = setOf("radio", "winamp", "lacquer", "gold", "hud", "dash", "gachbong")

    fun byId(id: String) = list.firstOrNull { it.id == id }
    fun current(): Look? = byId(Prefs.look.value)

    /** 0.9.18: the four One UI looks – Tom's orange for switches and selected things in all of them. */
    val ONEUI = JTheme("lk:oneui", "One UI Dark", "One UI Tối", Color(0xFF151517), Color(0xFF0C0C0D), Color(0xFF232326), Color.White, Color(0xFFA1A1A6),
        ORANGE, ON_ORANGE, Color(0xFF111113))
    val ONEUI_LIGHT = JTheme("lk:oneui_light", "One UI Light", "One UI Sáng", Color(0xFFF4F4F6), Color(0xFFEDEDF0), Color(0xFFFFFFFF), Color(0xFF111114), Color(0xFF6A6A70),
        Color(0xFFF08C00), Color.White, Color(0xFFFAFAFB), light = true)
    val ONEUI_BLACK = JTheme("lk:oneui_black", "One UI Pure Black", "One UI Đen Tuyền", Color(0xFF000000), Color(0xFF000000), Color(0xFF161618), Color.White, Color(0xFF9E9EA3),
        ORANGE, ON_ORANGE, Color(0xFF000000))
    /** Kính Mờ Theo Ảnh Bìa: the cover, blurred, behind everything (AppRoot); cards are see-through glass tinted by the cover. */
    fun frost(): JTheme {
        val pal = Core.palette.value; val base = if (Core.art.value != null && pal.isNotEmpty()) Color(pal[0]) else Color(0xFF2A3442)
        val top = Motifs.lighten(base, -0.55f); val bot = Motifs.lighten(base, -0.8f)
        return JTheme("lk:oneui_frost", "One UI Frosted Cover Glass", "One UI Kính Mờ Theo Ảnh Bìa", top, bot, Color(0x26FFFFFF), Color.White, Color(0xFFD0D6DE),
            ORANGE, ON_ORANGE, Color(0x66000000))
    }

    fun theme(key: String): JTheme? = when (key) {
        "lk:oneui" -> ONEUI; "lk:oneui_light" -> ONEUI_LIGHT; "lk:oneui_black" -> ONEUI_BLACK; "lk:oneui_frost" -> frost(); else -> null
    }

    /** Choose a look: everything follows it, single tweaks go back to the look's own. */
    fun apply(id: String, auto: Boolean = false) {
        val lk = byId(id) ?: return
        if (!auto) Prefs.lookSeasonApplied.value = season()?.let { "manual:$it" } ?: ""   // Tom chose himself: don't switch over him
        Prefs.look.value = id
        if (lk.pack >= 0) {
            Motifs.applyPack(lk.pack)
        } else {
            Prefs.pack.value = -1
            Prefs.skin.value = lk.skin; Prefs.theme.value = lk.theme
            Prefs.btnStyle.value = lk.btn; Prefs.btnColour.value = lk.btnColour
            Prefs.edgeEffect.value = lk.edge; Prefs.edgeColour.value = lk.edgeColour
            Prefs.barColour.value = lk.bar; Prefs.viz.value = lk.viz; Prefs.vizAuto.value = false
        }
        Prefs.edgeAuto.value = false; Prefs.edgeRandom.value = false; Prefs.edgeFavRotate.value = false
        Prefs.edgeShape.value = "default"; Prefs.edgeMotion.value = "default"; Prefs.edgeFlower.value = lk.flower
        Prefs.btnScale.value = 1f; Prefs.skinAuto.value = false
        if (Prefs.playerStyle.value != "nowbar") Prefs.playerStyle.value = lk.player   // 0.9.13: keep the Now Bar the user chose
        // the card player shows the look's own skin (Mặc Định keeps the album cover behind the card)
        Prefs.cardBg.value = if (lk.id == "lk:default") "cover" else "skin"; Prefs.pillAlpha.value = 1f
        if (Prefs.splashSound.value != 0 && Prefs.splashSound.value != SplashFx.SOUND_RANDOM) Prefs.splashSound.value = lk.sound
        Prefs.coverEdgeEffect.value = coverEdgeFor(lk)
        Motifs.addRecent("look", id)
        try { com.tomstechsolutions.jukebox.system.Widgets.refresh(com.tomstechsolutions.jukebox.App.ctx) } catch (_: Exception) { }
    }

    /** Which cover-screen edge goes with a look (Z Fold8 cover screen). */
    private fun coverEdgeFor(lk: Look): Int = when {
        "xmas" in lk.groups -> 70           // Mưa Nốt Nhạc
        "tet" in lk.groups -> 75            // Báo Bài Mới
        lk.skin in listOf("hifi", "winamp", "nixie") -> 76   // Đèn LED Ampli Dọc
        lk.skin == "turntable" -> 73        // Đĩa Than Viền
        else -> 66                          // Tiến Độ Bài
    }

    // ---------------- Giáng Sinh / Tết by the calendar ----------------
    /** Tết Nguyên Đán (mùng 1) – solar dates. */
    private val TET_DAYS = mapOf(2026 to (2 to 17), 2027 to (2 to 6), 2028 to (1 to 26), 2029 to (2 to 13), 2030 to (2 to 3), 2031 to (1 to 23),
        2032 to (2 to 11), 2033 to (1 to 31), 2034 to (2 to 19), 2035 to (2 to 8), 2036 to (1 to 28), 2037 to (2 to 15), 2038 to (2 to 4), 2039 to (1 to 24), 2040 to (2 to 12))

    /** "xmas" from 1 to 26 December, "tet" from 23 tháng Chạp to mùng 10, else null. */
    fun season(now: Calendar = Calendar.getInstance()): String? {
        val m = now.get(Calendar.MONTH) + 1; val d = now.get(Calendar.DAY_OF_MONTH)
        if (m == 12 && d in 1..26) return "xmas"
        val y = now.get(Calendar.YEAR); val td = TET_DAYS[y] ?: return null
        val tetDay = Calendar.getInstance().apply { clear(); set(y, td.first - 1, td.second) }
        val diff = ((now.timeInMillis - tetDay.timeInMillis) / 86_400_000.0)
        return if (diff >= -7.0 && diff < 10.0) "tet" else null
    }

    /** Everything a look sets, as one line – so Tom's own mix comes back exactly after Giáng Sinh / Tết. */
    private val parts: List<com.tomstechsolutions.jukebox.Pref<*>> get() = listOf(Prefs.look, Prefs.pack, Prefs.theme, Prefs.skin, Prefs.btnStyle, Prefs.btnColour, Prefs.edgeEffect,
        Prefs.edgeColour, Prefs.barColour, Prefs.viz, Prefs.vizAuto, Prefs.playerStyle, Prefs.splashSound, Prefs.btnScale, Prefs.coverEdgeEffect, Prefs.edgeFlower, Prefs.cardBg, Prefs.pillAlpha)
    private fun snap(): String = "snap:" + parts.joinToString("\u0001") { "${it.key}=${it.value}" }
    @Suppress("UNCHECKED_CAST")
    private fun unsnap(s: String) {
        val m = s.removePrefix("snap:").split('\u0001').associate { it.substringBefore('=') to it.substringAfter('=') }
        parts.forEach { p -> val v = m[p.key] ?: return@forEach
            try { when (p.default) {
                is Int -> (p as com.tomstechsolutions.jukebox.Pref<Int>).value = v.toInt()
                is Float -> (p as com.tomstechsolutions.jukebox.Pref<Float>).value = v.toFloat()
                is Boolean -> (p as com.tomstechsolutions.jukebox.Pref<Boolean>).value = v.toBoolean()
                else -> (p as com.tomstechsolutions.jukebox.Pref<String>).value = v
            } } catch (_: Exception) { } }
        try { com.tomstechsolutions.jukebox.system.Widgets.refresh(com.tomstechsolutions.jukebox.App.ctx) } catch (_: Exception) { }
    }

    /** Called when the app opens: switch to the chosen Giáng Sinh / Tết look in season, and back afterwards. */
    fun checkSeason() {
        if (!Prefs.lookSeasonAuto.value) return
        val s = season()
        val applied = Prefs.lookSeasonApplied.value
        when {
            s != null && applied != s && applied != "manual:$s" -> {
                if (applied.isEmpty()) Prefs.lookBeforeSeason.value = snap()
                apply(if (s == "xmas") Prefs.lookXmas.value else Prefs.lookTet.value, auto = true)
                Prefs.lookSeasonApplied.value = s
            }
            s == null && applied.isNotEmpty() -> {
                if (!applied.startsWith("manual:")) restoreBefore()
                Prefs.lookSeasonApplied.value = ""
            }
        }
    }

    /** Back to what Tom had before the season look. */
    fun restoreBefore() {
        val b = Prefs.lookBeforeSeason.value
        if (b.startsWith("snap:")) unsnap(b) else apply(b.ifBlank { "lk:oneui" }, auto = true)
    }

    fun seasonName(s: String?) = when (s) { "xmas" -> t("Christmas", "Giáng Sinh"); "tet" -> t("Lunar New Year", "Tết"); else -> "" }
}

/** 0.9.12 one-time changes Tom asked for, plus a check every start for things that were removed. */
object Migrate0912 {
    fun run(ctx: android.content.Context) {
        try {
            if (!Prefs.migrated0912.value) {
                Prefs.lookSeasonAuto.value = false; Prefs.lookSeasonApplied.value = ""
                Looks.apply("lk:default")                                   // Giao diện mặc định: Tom's Tech
                Prefs.splashStyle.value = SplashFx.RANDOM; Prefs.splashSound.value = SplashFx.SOUND_RANDOM
                Prefs.recStyle.value = 1; Prefs.recColour.value = "red"; Prefs.recBlink.value = true
                AppFonts.cleanup(ctx)
                Prefs.migrated0912.value = true
            }
            // 0.9.16: kiểu đã bỏ → về mặc định (ảnh bìa Phẳng, sóng Dải Lụa, mặt đồng hồ Cổ Điển)
            if (Prefs.coverStyle.value !in listOf("flat", "vinyl", "cd")) Prefs.coverStyle.value = "flat"
            if (!VizStyles.shown(Prefs.viz.value)) Prefs.viz.value = VizStyles.silk
            if (Prefs.standbyFace.value == "k:3" || Prefs.standbyFace.value == "k:5") Prefs.standbyFace.value = "classic"
            // 0.9.16: renamed stations keep their place in favourites / recently played
            for (pr in listOf(Prefs.radioFavs, Prefs.radioRecent)) {
                val l = pr.value.split('\n'); val n = l.map { com.tomstechsolutions.jukebox.data.Stations.renamed[it] ?: it }
                if (n != l) pr.value = n.distinct().joinToString("\n")
            }
            if (Prefs.look.value in Looks.REMOVED || Prefs.skin.value in Looks.REMOVED_SKINS) Looks.apply("lk:oneui")
            if (Prefs.lookXmas.value in Looks.REMOVED) Prefs.lookXmas.value = "lk:x_holynight"
            if (Prefs.lookTet.value in Looks.REMOVED) Prefs.lookTet.value = "lk:t_mai"
            if (Prefs.recStyle.value != 1) Prefs.recStyle.value = 1
            if (Prefs.recColour.value != "red") Prefs.recColour.value = "red"
        } catch (e: Exception) { android.util.Log.w("TJ", "migrate 0.9.12", e) }
    }
}

/** 0.9.13: Now Bar in the app for everyone once (Tom's choice); they can switch back in Thêm. */
/** 0.9.17: Samsung One UI is the default for everything – new phones and phones already using the app switch once (Tom, 19/12). */
object Migrate0917 {
    fun run() {
        try {
            if (!Prefs.migrated0917.value) {
                Looks.apply("lk:oneui"); Prefs.playerStyle.value = "samsung"; Prefs.haptics.value = true
                Prefs.migrated0917.value = true
            }
            if (Prefs.look.value.isBlank()) Looks.apply("lk:oneui")
            // 0.9.18: anyone on a removed look goes to One UI Tối; no more Giáng Sinh / Tết switching
            if (Looks.byId(Prefs.look.value) == null || Looks.theme(Prefs.theme.value) == null) Looks.apply("lk:oneui")
            Prefs.lookSeasonAuto.value = false; Prefs.lookSeasonApplied.value = ""
            if (Prefs.playerStyle.value != "samsung") Prefs.playerStyle.value = "samsung"
            // 0.9.18: the 31 old sound styles → the nearest of the 6 Samsung ones (Tom's own saved styles stay, under Tự Chỉnh)
            val eqk = Prefs.eqPreset.value; val eqn = com.tomstechsolutions.jukebox.playback.EqPresets.migrate(eqk)
            if (eqn != eqk) com.tomstechsolutions.jukebox.playback.Core.applyPreset(eqn)
            // 0.9.18 (Tom 21/12): the standby screen starts on Trăng 3D (once; Tom can still pick another face)
            if (!Prefs.migrated0918.value) { Prefs.standbyFace.value = "k:1"; Prefs.standbyFaceSeason.value = false; Prefs.migrated0918.value = true }
            // 0.9.18: Hiệu Ứng Mở App is fixed to Nhoè Rồi Nét (orange) with the one warm sound
            if (Prefs.splashStyle.value != 0) Prefs.splashStyle.value = 0
            if (Prefs.splashSound.value != 0 && Prefs.splashSound.value != 1) Prefs.splashSound.value = 1
        } catch (_: Exception) { }
    }
}

object Migrate0913 {
    fun run() {
        try { if (!Prefs.migrated0913.value) { Prefs.playerStyle.value = "nowbar"; Prefs.migrated0913.value = true } } catch (_: Exception) { }
    }
}
