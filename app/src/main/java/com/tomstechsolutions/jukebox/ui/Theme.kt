package com.tomstechsolutions.jukebox.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t

val NAVY = Color(0xFF0D2C40)
val NAVY_D = Color(0xFF071A26)
val NAVY_L = Color(0xFF1E4A63)
val TEAL = Color(0xFF0E88AA)
val SKY = Color(0xFF48B0C8)
val ORANGE = Color(0xFFFBB040)
val ON_ORANGE = Color(0xFF2A1A00)
val SPLASH_TEXT = Color(0xFFCFE6EE)

data class JTheme(
    val key: String, val en: String, val vi: String,
    val top: Color, val bottom: Color, val card: Color, val text: Color, val muted: Color,
    val accent: Color, val onAccent: Color, val nav: Color, val light: Boolean = false,
) {
    val name get() = t(en, vi)
    val bg get() = Brush.verticalGradient(listOf(top, bottom))
}

/** 11 colour themes (High Contrast removed on Tom's request) + one custom colour. */
object Themes {
    val list = listOf(
        JTheme("toms", "Tom's Technology Solutions", "Tom's Technology Solutions", NAVY, NAVY_D, Color(0x1FFFFFFF), Color.White, Color(0xFF9FC3D3), ORANGE, ON_ORANGE, Color(0xFF06141E)),
        JTheme("dark", "Dark", "Tối", Color(0xFF1A1A1C), Color(0xFF000000), Color(0x1AFFFFFF), Color.White, Color(0xFFA8A8AE), ORANGE, ON_ORANGE, Color(0xFF0B0B0C)),
        JTheme("soft", "Soft", "Mềm Mại", Color(0xFFF4F8FA), Color(0xFFE6EEF2), Color(0xFFFFFFFF), Color(0xFF0F2A38), Color(0xFF4F6B79), TEAL, Color.White, Color(0xFFFFFFFF), true),
        JTheme("frosted", "Frosted Glass", "Kính Mờ", Color(0xFF203A4C), Color(0xFF0E1C26), Color(0x26FFFFFF), Color.White, Color(0xFFBFD8E3), SKY, NAVY_D, Color(0x99101C24)),
        JTheme("ocean", "Ocean", "Đại Dương", Color(0xFF0B3954), Color(0xFF04151F), Color(0x1FFFFFFF), Color.White, Color(0xFF9CC9D6), Color(0xFF2BC4C4), Color(0xFF00211F), Color(0xFF03111A)),
        JTheme("sunset", "Sunset", "Hoàng Hôn", Color(0xFF4A2335), Color(0xFF160A10), Color(0x1FFFFFFF), Color.White, Color(0xFFE2B5C2), Color(0xFFFB7185), Color(0xFF2A0710), Color(0xFF12080C)),
        JTheme("forest", "Forest", "Rừng Xanh", Color(0xFF12352B), Color(0xFF06140F), Color(0x1FFFFFFF), Color.White, Color(0xFFA6D5C3), Color(0xFF7EE3C1), Color(0xFF032016), Color(0xFF04100C)),
        JTheme("peach", "Peach", "Hồng Đào", Color(0xFFFFF1F2), Color(0xFFFCE4EA), Color(0xFFFFFFFF), Color(0xFF3B1622), Color(0xFF7A4E5B), Color(0xFFE0558F), Color.White, Color(0xFFFFFFFF), true),
        JTheme("plum", "Plum", "Tím Than", Color(0xFF2A1E4A), Color(0xFF0F0A1E), Color(0x1FFFFFFF), Color.White, Color(0xFFC3B6E8), Color(0xFFA78BFA), Color(0xFF16093A), Color(0xFF0C0818)),
        JTheme("coffee", "Coffee", "Cà Phê", Color(0xFF3B2A20), Color(0xFF140D09), Color(0x1FFFFFFF), Color.White, Color(0xFFD9C0A8), Color(0xFFE0A96D), Color(0xFF2A1503), Color(0xFF100A07)),
        JTheme("graphite", "Graphite", "Than Chì", Color(0xFF2B2F33), Color(0xFF121416), Color(0x1FFFFFFF), Color.White, Color(0xFFB4BCC4), Color(0xFFC9D1D9), Color(0xFF15191D), Color(0xFF0D0F11)),
    )

    @Composable
    fun current(): JTheme = now()

    /** Same as current(), usable outside Compose (drawing code). */
    fun now(): JTheme {
        val key = Prefs.theme.state.value
        Motifs.of(key)?.let { return Motifs.theme(it) }
        if (key.startsWith("lk:")) Looks.theme(key)?.let { return it }
        if (key == "custom") {
            val a = Color(Prefs.customAccent.state.value)
            return list[0].copy(key = "custom", en = "Custom Colour", vi = "Màu Tự Chọn", accent = a,
                onAccent = if (a.lum() > 0.5f) ON_ORANGE else Color.White)
        }
        return list.firstOrNull { it.key == key } ?: list[0]
    }
}

fun Color.lum(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

data class Skin(val key: String, val en: String, val vi: String) { val name get() = t(en, vi) }

object Skins {
    val list = listOf(
        Skin("pill", "Pill (Tom's Dock)", "Viên Thuốc (Tom's Dock)"),
        Skin("xp", "XP Classic", "XP Cổ Điển"),
        Skin("metal", "Classic Metal", "Cổ Điển Kim Loại"),
        Skin("wood", "Wooden Amplifier", "Ampli Gỗ"),
        Skin("glass", "Frosted Glass", "Kính Mờ"),
        Skin("slim", "Ultra Slim", "Siêu Gọn"),
        Skin("ipod", "Classic iPod Style", "iPod Cổ Điển"),
    )
    val xpColours = listOf("blue" to t("Blue", "Xanh Dương"), "silver" to t("Silver", "Bạc"), "olive" to t("Olive Green", "Xanh Ô Liu"))
}

/** Time-bar colours: 11 from Tom's Dock + 10 more, 4 gradients, from the album cover, and a custom colour. */
object BarColours {
    val list = listOf(
        Triple("Tom's Orange", "Cam Tom's", "#FBB040"), Triple("Emerald", "Xanh Lục Bảo", "#2ECC8F"),
        Triple("Turquoise", "Xanh Ngọc", "#2BC4C4"), Triple("Sky Blue", "Xanh Trời", "#48B0C8"), Triple("Blue", "Xanh Dương", "#4F8FF0"),
        Triple("Lavender", "Tím Oải Hương", "#A78BFA"), Triple("Peach Pink", "Hồng Đào", "#F472B6"), Triple("Ruby Red", "Đỏ Ruby", "#EF4444"),
        Triple("Lime Yellow", "Vàng Chanh", "#E8D44D"), Triple("Pearl White", "Trắng Ngọc Trai", "#F4F1EA"),
        Triple("Gold", "Vàng Kim", "#F5C542"), Triple("Terracotta", "Cam Đất", "#E07A4B"), Triple("Mint", "Xanh Bạc Hà", "#7EE3C1"),
        Triple("Bright Navy", "Xanh Navy Sáng", "#3F7CC4"), Triple("Plum", "Tím Than", "#8B5CF6"), Triple("Blush", "Hồng Phấn", "#F9A8D4"),
        Triple("Coral", "San Hô", "#FF7F6A"), Triple("Silver", "Bạc", "#C9D1D9"), Triple("Bronze", "Đồng", "#C98B4F"), Triple("Jade", "Xanh Ngọc Bích", "#00A884"),
        Triple("Rainbow", "Cầu Vồng", "grad:rainbow"), Triple("Sunset", "Hoàng Hôn", "grad:sunset"), Triple("Ocean", "Đại Dương", "grad:ocean"),
        Triple("Tom's Brand", "Màu Tom's", "grad:brand"), Triple("From Album Cover", "Theo Ảnh Bìa", "cover"),
    )
    val gradients = mapOf(
        "rainbow" to listOf(0xFFEF4444, 0xFFF59E0B, 0xFFE8D44D, 0xFF2ECC8F, 0xFF4F8FF0, 0xFFA78BFA),
        "sunset" to listOf(0xFFF472B6, 0xFFFB7185, 0xFFFBB040),
        "ocean" to listOf(0xFF0E88AA, 0xFF2BC4C4, 0xFF7EE3C1),
        "brand" to listOf(0xFF48B0C8, 0xFFFBB040),
    ).mapValues { e -> e.value.map { Color(it) } }

    fun hex(s: String): Color = try { Color(android.graphics.Color.parseColor(s)) } catch (_: Exception) { ORANGE }

    /** Colours to paint the bar with (one colour = solid). */
    fun colours(key: String, palette: IntArray): List<Color> = when {
        Motifs.of(key) != null -> Motifs.list[Motifs.of(key)!!].colours.drop(1)
        key == "custom" -> listOf(Color(Prefs.customBar.value))
        key == "cover" -> palette.take(3).map { Color(it) }
        key.startsWith("grad:") -> gradients[key.removePrefix("grad:")] ?: listOf(ORANGE)
        else -> listOf(hex(key))
    }
}

object EdgeEffects {
    val names = listOf(
        "Chasing Streaks" to "Vệt Sáng Đuổi Nhau", "Shooting Star" to "Sao Băng", "Spinning Rainbow" to "Cầu Vồng Xoay",
        "Breathing" to "Nhịp Thở", "Music Beat" to "Nhịp Nhạc", "Colour Wave" to "Sóng Màu", "Two Ends Meet" to "Hai Đầu Gặp Nhau",
        "Neon" to "Neon", "Sparkle" to "Lấp Lánh", "Running Dashes" to "Gạch Đứt Chạy", "Fire" to "Lửa", "Frost" to "Băng Giá",
        "Aurora" to "Cực Quang", "Water Ripples" to "Gợn Sóng Nước", "Stardust" to "Bụi Sao", "Sliding Sunset" to "Hoàng Hôn Trượt",
        "Heartbeat" to "Tim Đập", "Bass Runner" to "Chạy Theo Bass", "Edge Bars" to "Cột Sóng Viền", "Fireworks" to "Pháo Hoa",
        "Opposite Streaks" to "Vệt Ngược Chiều", "Four Corners" to "Bốn Góc Đuổi Nhau", "Falling Stars" to "Mưa Sao Rơi", "Lightning" to "Tia Chớp",
        "Electric" to "Điện Từ", "Diamond Glints" to "Ánh Kim Cương", "Christmas Lights" to "Đèn Giáng Sinh", "Tết Lanterns" to "Đèn Tết",
        "Basic" to "Cơ Bản", "Multicolour" to "Đa Sắc", "Glow" to "Tỏa Sáng", "Glitter" to "Kim Tuyến", "Bubbles" to "Bong Bóng",
        "Hearts" to "Trái Tim", "Spotlight" to "Đèn Rọi", "Echo" to "Tiếng Vọng", "Eclipse" to "Nhật Thực", "Dots" to "Chấm Bi",
        "Boomerang" to "Boomerang", "Celebrate" to "Ăn Mừng", "Galaxy" to "Thiên Hà", "Loop" to "Vòng Lặp", "Black Hole" to "Hố Đen",
        "Sea Waves" to "Sóng Biển", "Silk Ribbon" to "Dải Lụa Viền", "Amp LEDs" to "Đèn LED Ampli", "Moonlight" to "Ánh Trăng",
        "Fireflies" to "Đom Đóm", "Neon Rain" to "Mưa Neon", "Heart Monitor" to "Điện Tâm Đồ", "Liquid Glass Rim" to "Viền Kính Lỏng",
        "Cherry Blossom" to "Hoa Anh Đào Rơi", "Blue Plasma" to "Plasma Xanh", "Matrix Rim" to "Ma Trận", "Hội An Lanterns" to "Đèn Lồng Hội An",
        "Two Cover Colours" to "Hai Màu Ảnh Bìa Nhịp Thở",
        "Fluid" to "Chất Lỏng", "Snowflakes" to "Bông Tuyết", "Petals" to "Cánh Hoa", "Raindrops" to "Giọt Mưa", "Clouds" to "Mây Trôi",
        "Stars" to "Ngôi Sao", "Popcorn" to "Bỏng Ngô", "Alert Flash" to "Lóe Báo", "Edge Wave" to "Sóng Viền", "Corner Fireworks" to "Pháo Hoa Góc",
    ) + CoverFx.names + EdgeFx6.names
    val SAMSUNG = (28..42).toSet() + (56..65)
    fun name(i: Int) = if (i == -2) t("Follow Skin (the effect made for each skin)", "Theo Skin (kiểu đi kèm từng skin)") else names.getOrNull(i)?.let { t(it.first, it.second) } ?: ""
    val speeds = listOf(0.3f, 0.6f, 1f, 1.7f, 2.8f)
    fun speedName(i: Int) = listOf(t("Very Slow", "Rất Chậm"), t("Slow", "Chậm"), t("Normal", "Vừa"), t("Fast", "Nhanh"), t("Very Fast", "Rất Nhanh"))[i.coerceIn(0, 4)]
}

object VizStyles {
    val names = listOf(
        "Glowing Waves" to "Sóng Phát Sáng", "Bars" to "Cột Sóng", "Mirror Bars" to "Cột Đối Xứng", "Dots" to "Chấm Nhảy",
        "Line" to "Đường Sóng", "Circle" to "Vòng Tròn", "Spectrum" to "Phổ Màu", "Flames" to "Ngọn Lửa",
        "Particles" to "Hạt Bay", "Rings" to "Vòng Lan Toả", "Oscilloscope" to "Dao Động Ký", "Starfield" to "Bầu Trời Sao",
        "Ocean Waves" to "Sóng Đại Dương", "Dancing Rainbow" to "Cầu Vồng Nhảy Múa", "Amp LEDs" to "Đèn LED Ampli", "VU Needles" to "Kim Đồng Hồ VU",
        "Glowing Circle" to "Vòng Tròn Phát Sáng", "Blooming Flower" to "Hoa Nở", "Spectrum Waterfall" to "Thác Nước Phổ", "Silk Ribbon" to "Dải Lụa",
        "Music Fireworks" to "Pháo Hoa Nhạc", "Mountains" to "Núi Non", "Light Rain" to "Mưa Ánh Sáng", "Mirror" to "Gương Đối Xứng",
        "Beating Heart" to "Tim Đập Nhịp", "Whirlwind" to "Lốc Xoáy", "Bubbles" to "Bong Bóng", "Neon Grid 3D" to "Lưới Neon 3D",
        "Fireflies" to "Đom Đóm", "Sound Fingerprint" to "Vân Tay Âm Thanh", "Sunburst" to "Mặt Trời Toả Tia", "Butterfly" to "Cánh Bướm",
        "Night City" to "Thành Phố Đêm", "Heart Monitor" to "Điện Tâm Đồ", "Ripples" to "Sóng Tròn Đồng Tâm", "Nebula" to "Tinh Vân",
    ) + vizNamesMore()
    fun name(i: Int) = names.getOrNull(i)?.let { t(it.first, it.second) } ?: ""
    fun speed() = Prefs.vizSpeed.value.coerceIn(0.25f, 3f)
    /** 0.9.15: first of the 3 3D visualisations (the last three names). */
    val d3Start get() = names.size - 3
    /** Kiểu đã bỏ theo yêu cầu (giữ chỗ để số thứ tự các kiểu khác không đổi). */
    val removed = setOf(58)
    /** 0.9.16 (như Tom's Car #444): chỉ giữ 11 kiểu sóng nhạc; kiểu khác ẩn đi (code vẫn còn), kiểu đã lưu bị ẩn → Dải Lụa. */
    private val keepVi = listOf("Dải Lụa", "Sóng Phát Sáng", "Vòng Lan Toả", "Vòng Tròn Phát Sáng", "Sóng Đại Dương", "Màn Cực Quang Gợn Sóng",
        "Sóng Lụa Đa Sắc", "Cực Quang Mềm", "Dòng Chảy Neon", "Lụa Bay Nhiều Lớp", "Quả Cầu Nhịp (3D)")
    val keep: List<Int> by lazy { keepVi.mapNotNull { v -> names.indexOfFirst { it.second == v }.takeIf { it >= 0 } } }
    val silk: Int get() = keep.firstOrNull() ?: 0
    fun shown(i: Int) = i in keep
    fun fix(i: Int) = if (i in keep) i else silk
    /** Auto change every 20 s: among ★ favourites if there are any, else the kept ones. */
    fun autoPick(clock: Float): Int {
        val favs = Motifs.favs("viz").mapNotNull { it.removePrefix("v:").toIntOrNull() }
        val pool = favs.filter { it in keep }.ifEmpty { keep.ifEmpty { listOf(0) } }
        return pool[(clock / 20f).toInt() % pool.size]
    }
}

fun vizNamesMore() = listOf(
    "Lotus On The Lake" to "Sen Nở Trên Hồ", "Hội An Lanterns" to "Đèn Lồng Hội An", "Rice Fields" to "Đồng Lúa", "Apricot Blossom Rain" to "Mưa Hoa Mai",
    "Spinning Vinyl" to "Đĩa Than Quay", "Piano Keys" to "Phím Đàn Piano", "Jumping Drums" to "Trống Nhảy", "Running Cassette" to "Băng Cassette Chạy",
    "Stage Lasers" to "Tia Laser Sân Khấu", "Disco Ball" to "Quả Cầu Disco", "Stage Spotlights" to "Đèn Pha Sân Khấu", "Kaleidoscope" to "Kính Vạn Hoa",
    "Matrix Rain" to "Mưa Chữ Ma Trận", "Rotating 3D Bars" to "Cột Sóng 3D Xoay", "Spiral Galaxy" to "Thiên Hà Xoắn Ốc", "Water Drops" to "Giọt Nước Rơi",
    "Đông Sơn Bronze Drum" to "Trống Đồng Đông Sơn", "Spinning Conical Hats" to "Nón Lá Xoay", "Hạ Long Bay" to "Vịnh Hạ Long", "Tết Peach Blossom" to "Hoa Đào Tết",
    "Flute Kites" to "Diều Sáo", "Lion Dance" to "Múa Lân", "(removed)" to "(đã bỏ)",
    "Dancing Dragon" to "Rồng Múa", "Ink Wash Painting" to "Tranh Thuỷ Mặc", "Red Lanterns" to "Đèn Lồng Đỏ", "Paper Fan" to "Quạt Giấy",
    "Auspicious Clouds" to "Mây Cát Tường", "Carp Leaping The Dragon Gate" to "Cá Chép Vượt Vũ Môn",
    "Prayer Flags In The Wind" to "Cờ Phướn Trong Gió", "Sand Mandala" to "Mandala Cát", "Singing Bowl" to "Bát Hát", "Himalayas" to "Dãy Himalaya", "Butter Lamps" to "Đèn Bơ",
    // 70–75: sóng nhạc nhiều màu
    "Multicolour Silk Waves" to "Sóng Lụa Đa Sắc", "Soft Aurora" to "Cực Quang Mềm", "Glowing Mirror Wave" to "Sóng Đối Xứng Phát Sáng",
    "Rounded Colour Bars" to "Cột Bo Tròn Đa Sắc", "Bouncing Colour Drops" to "Giọt Màu Nhảy", "Neon Streams" to "Dòng Chảy Neon",
    // 76–79: dải lụa · 80–83: bắc cực quang
    "Flying Silk" to "Lụa Bay Nhiều Lớp", "Twisting Pastel Silk" to "Lụa Xoắn Pastel", "Shimmering Sunset Silk" to "Lụa Óng Ánh Hoàng Hôn", "Ocean Silk" to "Lụa Đại Dương",
    "Green Northern Lights" to "Bắc Cực Quang Xanh Lá", "Pink & Violet Aurora" to "Cực Quang Tím Hồng", "Rippling Aurora Curtain" to "Màn Cực Quang Gợn Sóng", "Aurora Over Snowy Mountains" to "Cực Quang Trên Núi Tuyết",
    // 0.9.15: 3 sóng nhạc 3D (tab K) – luôn là 3 kiểu cuối
    "Sound City (3D)" to "Thành Phố Âm Thanh (3D)", "Wave Terrain (3D)" to "Sóng Địa Hình (3D)", "Beat Sphere (3D)" to "Quả Cầu Nhịp (3D)",
)
