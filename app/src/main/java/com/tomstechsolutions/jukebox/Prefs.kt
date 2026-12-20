package com.tomstechsolutions.jukebox

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject

/** A setting that is saved at once and that the screen redraws from. */
class Pref<T>(val key: String, val default: T) {
    val state: MutableState<T> = mutableStateOf(default)
    var value: T
        get() = state.value
        set(v) { state.value = v; Prefs.save(key, v) }

    @Suppress("UNCHECKED_CAST")
    fun load(sp: SharedPreferences) {
        state.value = when (default) {
            is Boolean -> sp.getBoolean(key, default) as T
            is Int -> sp.getInt(key, default) as T
            is Float -> sp.getFloat(key, default) as T
            is Long -> sp.getLong(key, default) as T
            is String -> (sp.getString(key, default) ?: default) as T
            else -> default
        }
    }
}

object Prefs {
    private lateinit var sp: SharedPreferences
    private val all = mutableListOf<Pref<*>>()
    private fun <T> p(key: String, d: T) = Pref(key, d).also { all += it }

    // look
    val lang = p("lang", "vi")
    val theme = p("theme", "toms")
    val customAccent = p("custom_accent", 0xFFFBB040.toInt())
    val skin = p("skin", "pill")
    val xpColour = p("xp_colour", "blue")
    val barColour = p("bar_colour", "#FBB040")
    val customBar = p("custom_bar", 0xFF48B0C8.toInt())
    val textScale = p("text_scale", 1.0f)
    val pillAlpha = p("pill_alpha", 1.0f)        // Độ Trong Suốt Viên Thuốc (1 = đặc)
    val waveStrength = p("wave_strength", 1.0f)  // Độ Đậm Sóng Nhạc
    val waveHeight = p("wave_height", 0.6f)      // Độ Cao Sóng
    val pillColour = p("pill_colour", 0)         // màu nền khi nhấp 2 lần
    val dblTapColour = p("dbl_tap_colour", true)
    val woodType = p("wood_type", 0)
    val marbleType = p("marble_type", 0)
    val btnStyle = p("btn_style", 0)
    val btnColour = p("btn_colour", "white")
    val btnCustom = p("btn_custom", 0xFFFFFFFF.toInt())
    val btnScale = p("btn_scale", 1.0f)
    val pack = p("pack", -1)                      // Bộ Chủ Đề đang chọn (-1 = chưa chọn)
    val favStyles = p("fav_styles", "")           // "picker|id" mỗi dòng
    val recentStyles = p("recent_styles", "")
    val miniSize = p("mini_size", "medium")       // viên thuốc dưới: small / medium / large
    val cardBg = p("card_bg", "cover")      // thẻ Mặc Định: cover (Ảnh Bìa) / skin (Theo Skin) / mix (Ảnh Bìa + Skin)
    val cardViz = p("card_viz", true)        // hiệu ứng sóng nhạc đang chọn chạy mờ sau thẻ
    val playerStyle = p("player_style", "nowbar")   // 0.9.13: Now Bar by default   // trong app: card (Mặc Định (Tom's Tech)) / pill (Viên Thuốc)
    val lockStyle = p("lock_style", "card")       // màn hình khoá: card (Mặc Định (Tom's Tech)) / pill
    val navFx = p("nav_fx", "glow")               // hiệu ứng thanh điều hướng, nhiều kiểu cách nhau dấu phẩy
    val navHaptic = p("nav_haptic", true)
    val fxSpeed = p("fx_speed", 1.0f)
    val splashStyle = p("splash_style3", 4)   // 0.9.14: 0–3 Nhoè Rồi Nét (A/B/C/D), 4 Ngẫu Nhiên (mặc định); các kiểu cũ đã bỏ
    val splashSound = p("splash_sound", 11)       // 0 tắt … 10, 11 = Ngẫu Nhiên (default from 0.9.12)
    val splashVol = p("splash_vol", 0.7f)
    val splashOn = p("splash_on", true)
    val splashFast = p("splash_fast", false)
    val splashHaptic = p("splash_haptic", true)
    val chipsAutoHide = p("chips_auto_hide", true)
    val libChip = p("lib_chip", 0)
    // visualisations
    val viz = p("viz", 0)
    val vizAuto = p("viz_auto", false)
    val vizOn = p("viz_on", true)
    val vizPill = p("viz_pill", true)
    val vizStrip = p("viz_strip", true)
    val vizNav = p("viz_nav", true)
    val realViz = p("real_viz", false)
    val vizSpeed = p("viz_speed", 1.0f)
    // edge lighting
    val edgeOn = p("edge_on", true)
    val edgeEffect = p("edge_effect", 0)
    val edgeSpeed = p("edge_speed", 2)          // 0 very slow .. 4 very fast
    val edgeColour = p("edge_colour", "cover")  // cover / rainbow / brand / custom
    val edgeCustom = p("edge_custom", 0xFF48B0C8.toInt())
    val edgeThick = p("edge_thick", 4f)
    val edgeBright = p("edge_bright", 0.9f)
    val edgeWhere = p("edge_where", "both")     // window / pill / both
    val edgeBeat = p("edge_beat", true)
    val edgeAuto = p("edge_auto", false)
    val edgeScreen = p("edge_screen", true)
    val edgeRandom = p("edge_random", false)
    val edgeCorner = p("edge_corner", -1f)       // -1 = tự lấy theo màn hình
    // 0.9.7
    val edgeAlpha = p("edge_alpha", 1f)
    val edgeLen = p("edge_len", 1f)
    val edgeWhen = p("edge_when", "playing")      // always / playing / change
    val edgeFavRotate = p("edge_fav_rotate", false)
    // 0.9.8: Samsung Edge Lighting+ style particles
    val edgeShape = p("edge_shape", "default")    // default / cover / note / phones / custom
    val edgeMotion = p("edge_motion", "default")  // default / fall / rise / spin / bounce
    val edgeSize = p("edge_size", 1f)
    val edgeAmount = p("edge_amount", 1f)
    val edgeFlower = p("edge_flower", "mai")      // mai / dao / hong
    val titanType = p("titan_type", 0)
    val lcdColour = p("lcd_colour", "auto")
    val skinAuto = p("skin_auto", false)
    // 0.9.10: one "Giao Diện" (look) for everything + Giáng Sinh / Tết by the calendar
    val look = p("look", "")
    val lookSeasonAuto = p("look_season_auto", false)   // 0.9.12: off by default (Tom wants Tom's Tech look)
    val lookXmas = p("look_xmas", "lk:x_holynight")
    val lookTet = p("look_tet", "lk:t_mai")
    val lookBeforeSeason = p("look_before_season", "")
    val lookSeasonApplied = p("look_season_applied", "")
    // 0.9.10: Z Fold cover screen
    val coverEdgeEffect = p("cover_edge_effect", 66)
    val foldable = p("foldable", false)              // set once a fold (hinge) has been seen
    val foldSplit = p("fold_split", true)            // unfolded: two columns split at the fold
    val foldTabletop = p("fold_tabletop", true)      // half-folded flat on a table: Flex Mode screen
    val coverCompact = p("cover_compact", true)      // folded: compact cover-screen layout
    val coverEdgeOn = p("cover_edge_on", true)
    val coverEdgeOverlay = p("cover_edge_overlay", false)   // also over other apps on the cover screen
    val coverEdgeColour = p("cover_edge_colour", "cover")   // cover / skin / rainbow / custom
    val coverEdgeC1 = p("cover_edge_c1", 0xFF48B0C8.toInt())
    val coverEdgeC2 = p("cover_edge_c2", 0xFFFBB040.toInt())
    val coverEdgeC3 = p("cover_edge_c3", 0xFFFF5E7E.toInt())
    val coverEdgeThick = p("cover_edge_thick", 4f)
    val coverEdgeBright = p("cover_edge_bright", 0.9f)
    val coverEdgeAlpha = p("cover_edge_alpha", 1f)
    val coverEdgeGlow = p("cover_edge_glow", 0.5f)
    val coverEdgeSpeed = p("cover_edge_speed", 2)
    val coverEdgeSens = p("cover_edge_sens", 1f)
    val coverEdgeSides = p("cover_edge_sides", "all")       // all / sides / topbottom
    val coverEdgeWhen = p("cover_edge_when", "playing")     // playing / always / change
    val coverEdgeSaver = p("cover_edge_saver", true)
    val coverEdgeParams = p("cover_edge_params", "")        // "67.rings=3;68.bars=12"
    val coverEdgeSlot1 = p("cover_edge_slot1", "")
    val coverEdgeSlot2 = p("cover_edge_slot2", "")
    val coverEdgeSlot3 = p("cover_edge_slot3", "")
    // 0.9.10: Màn Hình Chờ Khi Sạc
    val standbyOn = p("standby_on", true)
    val standbyNight = p("standby_night", true)
    val standbyFace = p("standby_face", "classic")          // 0.9.11: "classic" or an AOD face "b:3", "b2:5", "b3:10", "d:2"
    val standbyFaceSeason = p("standby_face_season", true)  // Đêm Thánh Bê-lem 1–26/12, Lịch Tết around Tết
    val goatStyle = p("goat_style", "side")                 // side / cute / gold / paper
    val lockBg = p("lock_bg", "art")                        // art / face / nativity
    val lockHideText = p("lock_hide_text", false)
    val lockClassic = p("lock_classic", false)
    val migrated0912 = p("migrated_0912", false)
    val migrated0913 = p("migrated_0913", false)
    val migrated0917 = p("migrated_0917", false)   // 0.9.17: Samsung One UI for everyone once
    val migrated0918 = p("migrated_0918", false)   // 0.9.18: 4 One UI looks, 7 Samsung sound styles, Trăng 3D standby
    val barTint = p("bar_tint", "cover")           // 0.9.18 Màu Thanh Nhạc: cover blue teal purple pink orange green light char
    val waveKind = p("wave_kind", "soft")          // 0.9.18 Kiểu Sóng Nhạc: soft (Sóng mềm nhiều lớp) strong (Sóng nhịp mạnh) light (Sóng nhẹ một lớp)
    val lockSky = p("lock_sky", "none")            // 0.9.18 nền màn hình khoá: none, moon (Trăng 3D), sky (Bầu Trời Thật)
    val knobFx = p("knob_fx", 0)
    // 0.9.13: lists
    val rowSize = p("row_size", "medium")              // compact / medium / wide
    val rowSwipe = p("row_swipe", true)
    val libOrder = p("lib_order", "6,0,1,2,3,4,5,7")    // Đang Phát first
    val navOrder = p("nav_order", "0,1,2,3")            // Thêm always last
    val libSort = p("lib_sort", "name")                 // name / added / plays / length
    val libGrid = p("lib_grid", false)
    // 0.9.15 – giao diện 3D
    val coverStyle = p("cover_style", "flat")    // flat / tilt / vinyl / cd / cassette
    val albumFlow = p("album_flow", false)       // Thư Viện › Album kiểu "Lật Bìa"
    val pageFx = p("page_fx", "fade")            // fade / flip / cube
    val radioGrid = p("radio_grid", false)
    val podGrid = p("pod_grid", false)
    val radioSort = p("radio_sort", "default")          // default / name / quality
    val radioRecent = p("radio_recent", "")             // last stations, newest first
    val podResume = p("pod_resume", "")                 // JSON lines of episodes started
    val lockLyrics = p("lock_lyrics", true)                 // lyric line on the lock screen card
    val otherEdge = p("other_edge", false)                  // 0.9.11: edge lighting for other music apps
    val otherEdgeOff = p("other_edge_off", "")              // packages left out, one per line
    val otherEdgeEffect = p("other_edge_effect", -1)        // -1 = same as the app's own edge
    val vnRemind = p("vn_remind", "")                       // Giờ Tiếng Việt: names of programmes to remind 5 minutes before, one per line
    // 0.9.10: Thánh Ca & Giờ Kinh, Nhạc Theo Giờ
    val angelus = p("angelus", false)
    val angelusVol = p("angelus_vol", 0.7f)
    val dayMusic = p("day_music", true)
    val skinDay = p("skin_day", "alu")
    val skinNight = p("skin_night", "neon")
    val skinDayFrom = p("skin_day_from", 6)
    val skinNightFrom = p("skin_night_from", 18)
    val customSkins = p("custom_skins", "[]")
    val deskLyrics = p("desk_lyrics", false)
    val deskLyricsY = p("desk_lyrics_y", 0.7f)
    val deskLyricsSize = p("desk_lyrics_size", 22f)
    val autoScanUsb = p("auto_scan_usb", true)
    val usbDac = p("usb_dac", false)
    val syncHost = p("sync_host", "")
    val syncPin = p("sync_pin", "")
    val syncLast = p("sync_last", 0L)
    val tagOverrides = p("tag_overrides", "{}")
    val radioSplit = p("radio_split", true)
    // sound
    val eqPreset = p("eq_preset", "flat")
    val eqCustom = p("eq_custom", "")          // json name -> 10 gains
    val eqBands = p("eq_bands", "0,0,0,0,0,0,0,0,0,0")
    val eqAutoGenre = p("eq_auto_genre", false)
    val eqOn = p("eq_on", true)
    val eqPerDevice = p("eq_per_device", true)     // 0.9.10: own EQ per headphones / Bluetooth / car / speaker
    val eqRoutes = p("eq_routes", "")
    // 0.9.10 Hi-Res
    val pureMode = p("pure_mode", false)          // Chế Độ Thuần Âm: no EQ, bass, loudness, ReplayGain or speed changes
    val replayGain = p("replay_gain", "off")      // off / track / album
    val replayPreamp = p("replay_preamp", 0f)
    val showFormat = p("show_format", true)       // quality badge under the title
    val cueSplit = p("cue_split", true)           // one long FLAC + CUE → separate songs
    val bass = p("bass", 0)
    val treble = p("treble", 0)
    // sleep timer (last setting)
    val sleepMinutes = p("sleep_minutes", 30)
    val sleepFade = p("sleep_fade", 60)
    val sleepBluetooth = p("sleep_bt", false)
    // gestures and phone things
    val haptics = p("haptics", true)
    val shakeSkip = p("shake_skip", false)
    val swipePill = p("swipe_pill", true)
    val autoPlayHeadset = p("autoplay_headset", false)
    val customLock = p("custom_lock", false)
    val lockY = p("lock_y", -1f)                  // vị trí viên thuốc màn hình khoá (0..1, -1 = dưới cùng)
    val lockX = p("lock_x", 0.5f)
    val lockYLand = p("lock_y_land", -1f)
    val lockXLand = p("lock_x_land", 0.5f)
    val lockLocked = p("lock_locked", false)
    val lockSnap = p("lock_snap", true)
    val lockSize = p("lock_size", "medium")
    val lockAlpha = p("lock_alpha", 1.0f)
    val widgetBg = p("widget_bg", "skin")         // skin / cover / clear / frost / you
    val widgetAlpha = p("widget_alpha", 0.85f)
    val batterySaver = p("battery_saver", true)
    val spinBeat = p("spin_beat", true)
    val blurBg = p("blur_bg", true)
    val headsetTriple = p("headset_triple", true)
    // radio
    val radioState = p("radio_state", "VIC")
    val radioAutoState = p("radio_auto_state", true)
    val radioHq = p("radio_hq", false)
    val radioSaver = p("radio_saver", false)            // 0.9.16 tiết kiệm 4G: luồng nhẹ khi xài dữ liệu di động
    val recFolder = p("rec_folder", "")
    // library
    val folders = p("folders", "")              // tree uris, one per line
    val favourites = p("favourites", "")        // uris, one per line
    val hidden = p("hidden", "")                // songs hidden from the library
    val podcasts = p("podcasts", "[]")
    val podNotify = p("pod_notify", "")           // id kênh báo tập mới, mỗi dòng
    val podAutoDl = p("pod_auto_dl", "")          // id kênh tự tải
    val podKeep = p("pod_keep", 5)
    val podSpeed = p("pod_speed", "{}")           // id -> tốc độ
    val podSkip = p("pod_skip", "{}")             // id -> giây bỏ qua đầu
    val podHidden = p("pod_hidden", "")
    val podPlayed = p("pod_played", "")           // url tập đã nghe
    val podSeen = p("pod_seen", "{}")             // feed -> tập mới nhất đã thấy
    val podNew = p("pod_new", "")                 // feed có tập mới chưa mở (chấm đỏ trên widget)
    val radioFavs = p("radio_favs", "")
    val customStations = p("custom_stations", "")   // "tên\tlink" mỗi dòng (Tự Thêm Đài)
    val podHQ = p("pod_hq", true)
    val fontTitle = p("font_title", "default")    // font tiêu đề + tên bài
    val fontBody = p("font_body", "default")      // font chữ thường
    val recStyle = p("rec_style", 1)              // kiểu nút thâu (0 = theo bộ nút)
    val recColour = p("rec_colour", "red")
    val recCustom = p("rec_custom", 0xFFFF3B3B.toInt())
    val recBlink = p("rec_blink", true)           // nút nhấp nháy khi đang thâu
    val waveCols = p("wave_cols", "vivid")        // màu sóng trên thanh thời gian (giao diện Mặc Định)
    val waveShape = p("wave_shape", 0)            // 0 đồi mềm · 1 dải lụa · 2 đối xứng phát sáng · 3 cột bo tròn                 // tải bản chất lượng cao nhất kênh có
    val podAutoSave = p("pod_auto_save", "")      // ⏰ kênh tự lưu tập mới vào Bản Thâu Âm
    val podSavedUrls = p("pod_saved_urls", "")           // tên đài yêu thích, mỗi dòng
    val playlists = p("playlists", "{}")
    val lastQueue = p("last_queue", "[]")
    val lastIndex = p("last_index", 0)
    val lastPos = p("last_pos", 0L)
    val shortcuts = p("shortcuts", "")
    val lastBackup = p("last_backup", 0L)

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("tomsjukebox", Context.MODE_PRIVATE)
        all.forEach { it.load(sp) }
    }

    fun save(key: String, v: Any?) {
        val e = sp.edit()
        when (v) {
            is Boolean -> e.putBoolean(key, v)
            is Int -> e.putInt(key, v)
            is Float -> e.putFloat(key, v)
            is Long -> e.putLong(key, v)
            is String -> e.putString(key, v)
        }
        e.apply()
    }

    fun toJson(): JSONObject {
        val o = JSONObject()
        all.forEach { o.put(it.key, it.value) }
        return o
    }

    @Suppress("UNCHECKED_CAST")
    fun fromJson(o: JSONObject) {
        all.forEach { pr ->
            if (!o.has(pr.key)) return@forEach
            val p = pr as Pref<Any?>
            p.value = when (p.default) {
                is Boolean -> o.optBoolean(p.key, p.default)
                is Int -> o.optInt(p.key, p.default)
                is Float -> o.optDouble(p.key, (p.default as Float).toDouble()).toFloat()
                is Long -> o.optLong(p.key, p.default)
                is String -> o.optString(p.key, p.default)
                else -> p.default
            }
        }
    }

    fun hiddenSet(): Set<String> = hidden.value.split('\n').filter { it.isNotBlank() }.toSet()
    fun hide(uris: Collection<String>) { hidden.value = (hiddenSet() + uris).joinToString("\n") }
    fun unhide(uri: String) { hidden.value = (hiddenSet() - uri).joinToString("\n") }
    fun removeFav(uris: Collection<String>) { favourites.value = (favSet() - uris.toSet()).joinToString("\n") }

    fun favSet(): Set<String> = favourites.value.split('\n').filter { it.isNotBlank() }.toSet()
    fun toggleFav(uri: String): Boolean {
        val s = favSet().toMutableSet()
        val now = if (uri in s) { s.remove(uri); false } else { s.add(uri); true }
        favourites.value = s.joinToString("\n")
        return now
    }
}
