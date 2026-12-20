package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.graphics.Color
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t
import java.util.Calendar

/**
 * 0.9.10 "Giao Diện": one list of complete looks. Choosing one sets the skin, the player bar and its buttons, the colours,
 * the time bar, the edge light (inside and cover screen), the visualisation and the opening sound together.
 * Single parts can still be changed under "Tuỳ Chỉnh Thêm"; choosing another look puts them back.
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

    private val basic = setOf("basic"); private val modern = setOf("modern", "new"); private val d3 = setOf("3d", "new")
    private val classic = setOf("classic"); private val xmas = setOf("xmas", "new"); private val tet = setOf("tet", "vn", "east", "new")

    /** Colours for the looks that bring their own app colours: top, bottom, accent, light */
    private val COLS = mapOf(
        "oneui" to listOf(0xFFF2F2F4, 0xFFE6E8EE, 0xFF3E82F7, 1L), "puffy" to listOf(0xFFF4F1FB, 0xFFE4DDF3, 0xFF6E5BB8, 1L), "sonmai" to listOf(0xFF2A0A08, 0xFF120403, 0xFFE0B14A, 0L),
        "x_nativity" to listOf(0xFF3A2312, 0xFF101A33, 0xFFFFD36E, 0L), "x_holynight" to listOf(0xFF0B2E5C, 0xFF061A3A, 0xFFFFE38A, 0L), "x_bethlehem" to listOf(0xFF3A2410, 0xFF1B1030, 0xFFFFC860, 0L), "x_tree" to listOf(0xFF0D2B1E, 0xFF06140E, 0xFFE3262F, 0L),
        "x_snow" to listOf(0xFFEAF4FF, 0xFFCFE4F7, 0xFF2C6FA8, 1L), "x_candy" to listOf(0xFF8E0E1C, 0xFF4A0710, 0xFF2BAA55, 0L), "x_bells" to listOf(0xFF2A0B12, 0xFF14050A, 0xFFF2C14E, 0L),
        "x_fireplace" to listOf(0xFF3A1A0C, 0xFF1A0A05, 0xFFFF8A1E, 0L), "x_sleigh" to listOf(0xFF1E2E6E, 0xFF0B1440, 0xFFFFE38A, 0L), "x_church" to listOf(0xFF2A1A3A, 0xFF101A3C, 0xFFB49CFF, 0L),
        "x_aussie" to listOf(0xFFE9F7FF, 0xFFFFF1D6, 0xFFE3262F, 1L),
        "t_mai" to listOf(0xFFFFF4D6, 0xFFFFE3A8, 0xFFC8102E, 1L), "t_flowerboat" to listOf(0xFF2E5E6E, 0xFF173842, 0xFFF28C28, 0L), "t_nguyenhue" to listOf(0xFF2A0F1C, 0xFF160B2E, 0xFFFFD21F, 0L),
        "t_banhtet" to listOf(0xFF2F6B2A, 0xFF173A14, 0xFFC9B27A, 0L), "t_fruits" to listOf(0xFF6E1414, 0xFF3A0808, 0xFFE8C24A, 0L), "t_lixi" to listOf(0xFFA80D26, 0xFF5E0814, 0xFFFFD25A, 0L),
        "t_lion" to listOf(0xFF3A0E12, 0xFF160406, 0xFFFF8A1E, 0L), "t_fireworks" to listOf(0xFF14102E, 0xFF05061A, 0xFFFF4D6D, 0L), "t_cholon" to listOf(0xFF3A0A0A, 0xFF170404, 0xFFE3262F, 0L),
        "t_aodai" to listOf(0xFFFFF6DD, 0xFFF7E3A8, 0xFFC8102E, 1L),
        // 0.9.15 – look 3D
        "glass3d" to listOf(0xFF1C1838, 0xFF14122A, 0xFFB49CFF, 0L), "soft3d" to listOf(0xFFE6EAF0, 0xFFDDE2E9, 0xFFFB8C00, 1L),
        "chrome3d" to listOf(0xFF1F252C, 0xFF0B0E12, 0xFFC9D1D9, 0L), "amp3d" to listOf(0xFF4A2C18, 0xFF2A180C, 0xFFF5C542, 0L),
        // 0.9.16 – bóng 3D / kính sang trọng (Tom's Car #477)
        "smokeglass" to listOf(0xFF22262B, 0xFF121417, 0xFFD0D4DA, 0L), "pianoblack" to listOf(0xFF17181B, 0xFF050506, 0xFFE9EDF1, 0L),
        "deepsea" to listOf(0xFF0B3A55, 0xFF041E2E, 0xFF48B0C8, 0L), "winegloss" to listOf(0xFF4A1220, 0xFF2A0710, 0xFFE8A0AA, 0L),
        "mossmetal" to listOf(0xFF34422A, 0xFF1E2717, 0xFFB8C9A6, 0L), "violetglass" to listOf(0xFF2C2248, 0xFF161026, 0xFFC9B6F2, 0L),
    )

    val list: List<Look> by lazy {
        val l = mutableListOf(
            L("oneui", "Samsung One UI", "Samsung One UI", basic + modern, "oneui", 13, "lk:oneui", edge = 28, bar = "cover", player = "samsung"),   // 0.9.17: the default look (Tom, 19/12)
            L("default", "Default (Tom's Tech)", "Mặc Định (Tom's Tech)", basic, "pill", 0, "toms", edge = 0, player = "card"),
            L("pill", "Pill (Tom's Dock)", "Viên Thuốc (Tom's Dock)", basic, "pill", 0, "toms", edge = 0, player = "pill"),
            // the 12 earlier button sets, now each a whole look
            L("thin", "Thin Line", "Nét Mảnh", modern, "glass", 1, "frosted"),
            L("solid", "Solid Circle", "Tròn Đặc", modern, "slim", 2, "dark", btnColour = "theme"),
            L("ring", "Ring", "Vòng Viền", modern, "clear", 3, "ocean"),
            L("square", "Rounded Square", "Vuông Bo Góc", modern, "carbon", 4, "graphite"),
            L("double", "Double Arrows", "Mũi Tên Đôi", classic, "metal", 5, "dark"),
            L("neon", "Neon", "Neon", modern, "neon", 6, "plum", edge = 7, viz = 27),
            L("bubble", "Glass Bubble", "Kính Bong Bóng", modern, "liquid", 7, "frosted"),
            L("metal3d", "3D Metal", "Kim Loại 3D", d3, "alu", 8, "graphite"),
            L("cassette", "Cassette Keys", "Phím Cassette", classic, "cassette", 9, "coffee", viz = 43),
            L("hand", "Hand Drawn", "Vẽ Tay", classic, "grain", 10, "coffee"),
            L("pixel", "Pixel 8-bit", "Pixel 8-bit", classic, "lcdgreen", 11, "forest", viz = 6),
            L("chubby", "Chubby", "Bo Tròn Mập", modern, "ceramic", 12, "ocean"),
            // the 12 new player-bar looks
            L("nowbar", "Now Bar", "Now Bar", modern, "nowbar", 14, "dark", edge = 30),
            L("frostcover", "Frosted Cover Glass", "Kính Mờ Theo Ảnh Bìa", modern, "frostcover", 7, "frosted", edge = 55, bar = "cover"),
            L("island", "Dynamic Island", "Đảo Động", modern, "island", 14, "dark", edge = 30, player = "pill"),
            L("puffy", "Puffy", "Gối Phồng", d3, "puffy", 15, "lk:puffy", edge = 33, bar = "#A78BFA"),
            L("brushed", "Brushed Metal", "Kim Loại Chải", d3, "titan", 8, "graphite", edge = 50, bar = "#C9D1D9"),
            L("glowline", "Glowing Rim", "Viền Phát Sáng", d3, "glowline", 6, "plum", edge = 7, viz = 16),
            L("turntable", "Turntable", "Đầu Đĩa Than", classic + "new", "turntable", 17, "coffee", viz = 40),
            L("vu", "Valve Amp VU Meters", "Ampli Đèn Kim VU", classic + "new", "hifi", 17, "graphite", viz = 15, bar = "#F5C542"),
            L("woodradio", "Old Wooden Radio", "Radio Gỗ Xưa", classic + "new", "radio", 18, "coffee", edge = 46),
            L("winamp", "Winamp Classic", "Winamp Cổ Điển", classic + "new", "winamp", 16, "dark", edge = 44, viz = 6, bar = "#7CFF6B"),
            // 0.9.15 – 4 look 3D Tom chose (tab K)
            L("glass3d", "3D Glass One UI", "Kính 3D One UI", d3, "glass3d", 7, "lk:glass3d", edge = 28, bar = "#B49CFF"),
            L("soft3d", "Soft Raised", "Khối Nổi Mềm", d3, "soft3d", 15, "lk:soft3d", edge = 33, bar = "#FB8C00"),
            L("chrome3d", "Chrome Mirror", "Gương Chrome", d3, "chrome3d", 8, "lk:chrome3d", edge = 50, bar = "#C9D1D9"),
            L("amp3d", "3D Amplifier", "Ampli 3D", d3, "amp3d", 17, "lk:amp3d", edge = 46, viz = 15, bar = "#F5C542"),
            // 0.9.16 – 6 kiểu bóng / kính sang trọng + 6 kiểu nút mới (Tom's Car #475 / #477)
            L("smokeglass", "Smoked Glass", "Kính Khói Đen", d3, "smokeglass", 30, "lk:smokeglass", edge = 28, bar = "#D0D4DA"),
            L("pianoblack", "Glossy Piano Black", "Đen Piano Bóng", d3, "pianoblack", 33, "lk:pianoblack", edge = 50, bar = "#E9EDF1"),
            L("deepsea", "Glossy Deep Sea", "Xanh Biển Sâu Bóng", d3, "deepsea", 35, "lk:deepsea", edge = 28, bar = "#48B0C8"),
            L("winegloss", "Glossy Wine Red", "Đỏ Rượu Vang Bóng", d3, "winegloss", 32, "lk:winegloss", edge = 46, bar = "#E8A0AA"),
            L("mossmetal", "Metallic Moss", "Xanh Rêu Kim Loại", d3, "mossmetal", 31, "lk:mossmetal", edge = 50, bar = "#B8C9A6"),
            L("violetglass", "Violet Glass", "Kính Tím Than", d3, "violetglass", 34, "lk:violetglass", edge = 28, bar = "#C9B6F2"),
            L("sonmai", "Vietnamese Lacquer", "Sơn Mài", setOf("vn", "east", "new"), "lacquer", 19, "lk:sonmai", bar = "#F5C542"),
            // the other skins
            L("xp", "XP Classic", "XP Cổ Điển", classic, "xp", 2, "soft"), L("woodamp", "Wooden Amplifier", "Ampli Gỗ", classic, "wood", 18, "coffee"),
            L("ipod", "Classic iPod", "iPod Cổ Điển", classic, "ipod", 14, "graphite"), L("marble", "Marble", "Cẩm Thạch", modern, "marble", 7, "graphite"),
            L("gold", "Gold", "Vàng Gold", modern, "gold", 19, "coffee", bar = "#F5C542"), L("tinted", "Tinted Glass", "Kính Mờ Màu", modern, "tinted", 7, "frosted"),
            L("leather", "Leather", "Da Thuộc", classic, "leather", 12, "coffee"), L("nixie", "Nixie Tubes", "Đèn Nixie", classic, "nixie", 17, "dark"),
            L("boombox", "Boombox 80s", "Boombox 80", classic, "boombox", 4, "dark"), L("dash", "Car Dashboard", "Bảng Đồng Hồ Xe", modern, "dash", 3, "dark"),
            L("hud", "Spaceship HUD", "Màn Hình Phi Thuyền", modern, "hud", 6, "ocean"), L("synth", "Synthwave 80s", "Synthwave 80", modern, "synth", 6, "plum"),
            L("holo", "Hologram", "Hologram Óng Ánh", modern, "holo", 7, "frosted"), L("xacu", "Mother-of-Pearl Inlay", "Khảm Xà Cừ", setOf("vn", "east"), "xacu", 19, "dark"),
            L("lua", "Hà Đông Silk", "Lụa Hà Đông", setOf("vn", "east"), "lua", 12, "sunset"), L("gachbong", "Saigon Patterned Tiles", "Gạch Bông Sài Gòn", setOf("vn", "east"), "gachbong", 4, "ocean"),
            // Giáng Sinh
            L("x_holynight", "Silent Night", "Đêm Thánh Vô Cùng", xmas, "x_holynight", 23, "lk:x_holynight", 61, 11, sound = 4),
            L("x_nativity", "Bethlehem Night (Manger Pictures)", "Đêm Thánh Bê-lem", xmas, "x_nativity", 23, "lk:x_nativity", 95, 28, sound = 4),
            L("x_bethlehem", "Bethlehem Manger", "Hang Đá Bê-lem", xmas, "x_bethlehem", 23, "lk:x_bethlehem", 3, 28, sound = 4),
            L("x_tree", "Lit Christmas Tree", "Cây Thông Đèn Màu", xmas, "x_tree", 20, "lk:x_tree", 26, 22, sound = 4, edgeColour = "rainbow"),
            L("x_snow", "White Snow", "Tuyết Trắng", xmas, "x_snow", 21, "lk:x_snow", 57, 22, sound = 4, bar = "#48B0C8"),
            L("x_candy", "Classic Red & Green", "Đỏ Xanh Cổ Điển", xmas, "x_candy", 29, "lk:x_candy", 26, 13, sound = 4, edgeColour = "rainbow"),
            L("x_bells", "Ringing Bells", "Chuông Ngân", xmas, "x_bells", 22, "lk:x_bells", 4, 9, sound = 4, bar = "#F5C542"),
            L("x_fireplace", "Warm Fireplace", "Lò Sưởi Ấm", xmas, "x_fireplace", 23, "lk:x_fireplace", 10, 7, sound = 4, bar = "#E07A4B"),
            L("x_sleigh", "Flying Sleigh", "Xe Tuần Lộc Bay", xmas, "x_sleigh", 20, "lk:x_sleigh", 14, 11, sound = 4),
            L("x_church", "Christmas Eve Church", "Nhà Thờ Đêm Noel", xmas, "x_church", 23, "lk:x_church", 46, 22, sound = 4, bar = "#A78BFA"),
            L("x_aussie", "Aussie Summer Christmas", "Giáng Sinh Ở Úc", xmas, "x_aussie", 20, "lk:x_aussie", 26, 12, sound = 4, edgeColour = "rainbow", bar = "#48B0C8"),
            // Tết miền Nam
            L("t_mai", "Saigon Yellow Apricot", "Mai Vàng Sài Gòn", tet, "t_mai", 24, "lk:t_mai", 58, 39, sound = 5, bar = "#F5C542"),
            L("t_flowerboat", "Bến Bình Đông Flower Boats", "Chợ Hoa Bến Bình Đông", tet, "t_flowerboat", 24, "lk:t_flowerboat", 58, 39, sound = 5, bar = "#E07A4B"),
            L("t_nguyenhue", "Nguyễn Huệ Flower Street", "Đường Hoa Nguyễn Huệ", tet, "t_nguyenhue", 25, "lk:t_nguyenhue", 54, 37, sound = 5, bar = "#F5C542"),
            L("t_banhtet", "Bánh Tét", "Bánh Tét Lá Chuối", tet, "t_banhtet", 26, "lk:t_banhtet", 3, 38, sound = 5, bar = "#2ECC8F"),
            L("t_fruits", "Southern Five-Fruit Tray", "Mâm Ngũ Quả Miền Nam", tet, "t_fruits", 26, "lk:t_fruits", 27, 39, sound = 5, bar = "#F5C542"),
            L("t_lixi", "Red Lucky Money", "Lì Xì Đỏ", tet, "t_lixi", 26, "lk:t_lixi", 27, 61, sound = 5, bar = "#F5C542"),
            L("t_lion", "Lion Dance Drums", "Múa Lân Trống Rộn", tet, "t_lion", 27, "lk:t_lion", 19, 57, sound = 5, bar = "#EF4444"),
            L("t_fireworks", "New Year's Eve Fireworks", "Pháo Hoa Giao Thừa", tet, "t_fireworks", 28, "lk:t_fireworks", 65, 20, sound = 5, edgeColour = "rainbow"),
            L("t_cholon", "Chợ Lớn Lanterns", "Đèn Lồng Chợ Lớn", tet, "t_cholon", 25, "lk:t_cholon", 54, 61, sound = 5, bar = "#EF4444"),
            L("t_aodai", "Áo Dài Spring Outing", "Áo Dài Du Xuân", tet, "t_aodai", 24, "lk:t_aodai", 58, 39, sound = 5, bar = "#EF4444"),
        )
        // 0.9.12: Tom removed 8 looks
        l.removeAll { it.id in REMOVED }
        // the 70 Bộ Chủ Đề stay as whole looks too
        Motifs.list.indices.filter { it !in VizStyles.removed }.forEach { i ->
            l += Look("m:$i", VizStyles.names[i].first, VizStyles.names[i].second, Motifs.groups(i), "pack", -1, "pack", -1, i, pack = i)
        }
        l
    }

    /** Looks Tom removed in 0.9.12 (anyone using one goes back to Mặc Định). */
    val REMOVED = setOf("lk:double", "lk:woodradio", "lk:winamp", "lk:sonmai", "lk:gold", "lk:hud", "lk:dash", "lk:gachbong")
    /** Their skins, no longer offered on their own either. */
    val REMOVED_SKINS = setOf("radio", "winamp", "lacquer", "gold", "hud", "dash", "gachbong")

    fun byId(id: String) = list.firstOrNull { it.id == id }
    fun current(): Look? = byId(Prefs.look.value)

    /** 0.9.17: Samsung One UI dark – black background, dark grey cards, white words, Tom's orange for switches and selected things. */
    val ONEUI = JTheme("lk:oneui", "Samsung One UI", "Samsung One UI", Color(0xFF0A0A0B), Color(0xFF000000), Color(0xFF1C1C1E), Color.White, Color(0xFFA1A1A6),
        ORANGE, ON_ORANGE, Color(0xFF0E0E10))

    fun theme(key: String): JTheme? {
        val k = key.removePrefix("lk:"); if (k == "oneui") return ONEUI
        val c = COLS[k] ?: return null
        val top = Color(c[0]); val bot = Color(c[1]); val acc = Color(c[2]); val light = c[3] == 1L
        val nm = byId("lk:$k")
        return if (light) JTheme(key, nm?.en ?: k, nm?.vi ?: k, top, bot, Color(0xFFFFFFFF), Color(0xFF231A14), Color(0xFF6B5A50), acc,
            if (acc.lum() > 0.5f) ON_ORANGE else Color.White, Color(0xFFFFFFFF), light = true)
        else JTheme(key, nm?.en ?: k, nm?.vi ?: k, top, bot, Color(0x1FFFFFFF), Color.White, Motifs.lighten(acc, 0.55f), acc,
            if (acc.lum() > 0.5f) ON_ORANGE else Color.White, bot.darken(0.8f))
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
        } catch (_: Exception) { }
    }
}

object Migrate0913 {
    fun run() {
        try { if (!Prefs.migrated0913.value) { Prefs.playerStyle.value = "nowbar"; Prefs.migrated0913.value = true } } catch (_: Exception) { }
    }
}
