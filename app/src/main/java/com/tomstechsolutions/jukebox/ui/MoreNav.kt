package com.tomstechsolutions.jukebox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.App
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.t

/**
 * 0.9.17: Thêm made like Samsung Settings (demo tab L, Tom approved 19/12): the page is a list of 7 groups,
 * each opens its own page with ‹ to go back; a search box finds a setting without knowing its group;
 * Fold8 unfolded shows the groups on the left and the open group on the right.
 */
object MoreNav {
    data class Group(val id: String, val en: String, val vi: String, val subEn: String, val subVi: String, val icon: ImageVector, val colour: Color, val keys: List<String>)

    val groups = listOf(
        Group("look", "Look", "Giao Diện", "4 One UI looks, music bar colour, waves", "4 giao diện One UI, màu thanh nhạc, sóng nhạc", Icons.Rounded.Palette, Color(0xFFF28C38),
            listOf("Giao Diện", "Hiệu Ứng Thanh Điều Hướng")),
        Group("lock", "Lock Screen & Standby", "Màn Hình Khoá & Màn Hình Chờ", "Lock screen, standby, Moon & Sun, widgets", "Màn hình khoá, màn hình chờ, Trăng & Mặt Trời, widget",
            Icons.Rounded.Lock, Color(0xFF4F8EF7), listOf("Màn Hình Khoá", "Màn Hình Chờ Khi Sạc", "Trăng & Mặt Trời", "Widget Màn Hình Chính")),
        Group("edge", "Edge Lighting", "Ánh Sáng Viền", "Edge lighting, edge for other apps", "Viền chạy theo nhạc, viền theo app khác", Icons.Rounded.AutoAwesome, Color(0xFFA06CF0),
            listOf("Ánh Sáng Chạy Viền", "Viền Theo Nhạc App Khác")),
        Group("play", "Listening & Playback", "Nghe & Phát", "Sleep timer, gestures, lists, sound output, prayer times", "Hẹn giờ, cử chỉ, danh sách, loa, Giờ Kinh",
            Icons.Rounded.PlayCircle, Color(0xFF2DB87A), listOf("Hẹn Giờ Và Lái Xe", "Cử Chỉ Và Điện Thoại", "Âm Thanh Ra", "Danh Sách", "Tiện Ích Thư Viện", "Bài Đã Ẩn",
                "Lời Bài Hát Nổi", "Podcast", "Thánh Ca & Giờ Kinh")),
        Group("fold", "Foldable & DeX", "Điện Thoại Gập & DeX", "Galaxy Z Fold, keyboard shortcuts", "Galaxy Z Fold, phím tắt bàn phím", Icons.Rounded.Devices, Color(0xFF14A3B8),
            listOf("Điện Thoại Gập (Galaxy Z Fold)", "Phím Tắt (DeX / Bàn Phím)")),
        Group("text", "Text Size & Language", "Cỡ Chữ & Ngôn Ngữ", "Bigger or smaller words, English / Tiếng Việt", "Chữ to nhỏ, Tiếng Việt / English", Icons.Rounded.TextFields, Color(0xFFE5577A),
            listOf("Cỡ Chữ Và Ngôn Ngữ")),
        Group("data", "Data & New Phone", "Dữ Liệu & Chuyển Máy", "Backup, moving phone, QR code, messages", "Sao lưu, chuyển máy, mã QR, tin nhắn", Icons.Rounded.Storage, Color(0xFF7A8FA0),
            listOf("Dữ Liệu", "Chuyển Máy Dễ Dàng", "Chia Sẻ Bằng Mã QR", "Đồng Bộ Và Tổng Kết Năm", "Tin Nhắn")),
    )

    /** English names and extra search words for each section (searched without accents). */
    private val words = mapOf(
        "Giao Diện" to "look theme one ui toi sang kinh mo den tuyen colour mau thanh nhac song wave",
        "Trăng & Mặt Trời" to "moon sun trang mat troi nasa 3d tuan trang moc lan", "Giao Diện 3D" to "3d cover bia dia than cd album lat bia chuyen trang",
        "Hiệu Ứng Mở App" to "opening animation splash sound am thanh", "Hiệu Ứng Thanh Điều Hướng" to "bottom bar effects tab",
        "Màn Hình Khoá" to "lock screen now bar khoa", "Thanh Phát Màn Hình Khoá" to "lock screen bar trong suot", "Màn Hình Chờ Khi Sạc" to "standby charging clock face dong ho sac",
        "Widget Màn Hình Chính" to "home screen widgets", "Ánh Sáng Chạy Viền" to "edge lighting vien sang", "Viền Theo Nhạc App Khác" to "edge other apps spotify youtube",
        "Hẹn Giờ Và Lái Xe" to "sleep timer driving ngu tat nhac", "Cử Chỉ Và Điện Thoại" to "gestures vibrate rung lac tai nghe headset bluetooth pin battery",
        "Âm Thanh Ra" to "sound output speaker loa", "Danh Sách" to "lists row size co dong vuot", "Tiện Ích Thư Viện" to "library helpers", "Bài Đã Ẩn" to "hidden songs an",
        "Lời Bài Hát Nổi" to "floating lyrics loi", "Podcast" to "podcast download tai", "Thánh Ca & Giờ Kinh" to "hymns prayer angelus chuong kinh",
        "Điện Thoại Gập (Galaxy Z Fold)" to "fold foldable flex man hinh ngoai", "Phím Tắt (DeX / Bàn Phím)" to "keyboard shortcuts dex phim",
        "Cỡ Chữ Và Ngôn Ngữ" to "text size language chu ngon ngu english", "Dữ Liệu" to "data backup restore sao luu khoi phuc",
        "Chuyển Máy Dễ Dàng" to "move new phone chuyen may", "Chia Sẻ Bằng Mã QR" to "share qr code", "Đồng Bộ Và Tổng Kết Năm" to "sync year in music dong bo", "Tin Nhắn" to "messages tin nhan",
    )

    val group = mutableStateOf<String?>(null)
    val wide = mutableStateOf(false)

    fun groupOf(key: String): String? = groups.firstOrNull { g -> key in g.keys }?.id
    fun byId(id: String?) = groups.firstOrNull { it.id == id }

    fun strip(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd').replace('Đ', 'D').lowercase()

    /** Sections matching the search: (group, section name). */
    fun search(q: String): List<Pair<Group, String>> {
        val n = strip(q.trim()); if (n.isEmpty()) return emptyList()
        return groups.flatMap { g -> g.keys.map { g to it } }.filter { (g, k) -> strip(k + " " + (words[k] ?: "") + " " + g.vi + " " + g.en).contains(n) }
    }
}

/** One section of Thêm; shown only on the page of its group. */
@Composable
fun Sec(title: String, th: JTheme, key: String, content: @Composable () -> Unit) {
    if (MoreNav.groupOf(key) != MoreNav.group.value) return
    Text(title, color = th.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 6.dp))
    content()
}

/** Group page header: ‹ back and the group's big name (no ‹ when the list is beside it). */
@Composable
fun MoreGroupHeader(th: JTheme) {
    val g = MoreNav.byId(MoreNav.group.value) ?: return
    if (!MoreNav.wide.value) Box(Modifier.padding(top = 4.dp).size(42.dp).clip(RoundedCornerShape(21.dp)).clickable { MoreNav.group.value = null }, contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.ChevronLeft, t("Back", "Quay Lại"), Modifier.size(30.dp), tint = th.text)
    }
    Text(t(g.en, g.vi), color = th.text, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = if (MoreNav.wide.value) 18.dp else 6.dp, bottom = 4.dp))
}

/** Decides what Thêm shows: the group list, an open group, or both side by side on a wide screen. */
@Composable
fun MoreFrame(act: MainActivity, th: JTheme, onAbout: () -> Unit, onLog: () -> Unit, onMail: () -> Unit, groupPage: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 560.dp
        MoreNav.wide.value = wide
        val g = MoreNav.group.value
        BackHandler(g != null && !wide) { MoreNav.group.value = null }
        if (wide) {
            LaunchedEffect(Unit) { if (MoreNav.group.value == null) MoreNav.group.value = "look" }
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(0.42f).fillMaxHeight()) { MoreList(act, th, onAbout, onLog, onMail) }
                Box(Modifier.width(1.dp).fillMaxHeight().background(th.muted.copy(alpha = 0.18f)))
                Box(Modifier.weight(0.58f).fillMaxHeight()) { if (g != null) groupPage() }
            }
        } else if (g == null) MoreList(act, th, onAbout, onLog, onMail) else groupPage()
    }
}

@Composable
private fun MoreList(act: MainActivity, th: JTheme, onAbout: () -> Unit, onLog: () -> Unit, onMail: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        BigTitle(t("More", "Thêm"), th, false)
        SearchBox(q, t("Search in More", "Tìm trong Thêm"), th) { q = it }
        Spacer(Modifier.height(8.dp))
        if (q.isNotBlank()) {
            val hits = MoreNav.search(q)
            if (hits.isEmpty()) Text(t("Nothing found. Try another word.", "Không thấy mục nào. Thử chữ khác."), color = th.muted, fontSize = 14.sp, modifier = Modifier.padding(8.dp))
            else GroupCard(th) { hits.take(10).forEachIndexed { i, (g, k) ->
                MoreRow(g.icon, g.colour, sectionName(k), t(g.en, g.vi), th, i > 0, MoreNav.group.value == g.id && MoreNav.wide.value) { MoreNav.group.value = g.id } } }
        } else {
            GroupCard(th) { MoreNav.groups.forEachIndexed { i, g ->
                MoreRow(g.icon, g.colour, t(g.en, g.vi), t(g.subEn, g.subVi), th, i > 0, MoreNav.group.value == g.id && MoreNav.wide.value) { MoreNav.group.value = g.id } } }
        }
        GroupCard(th) {
            MoreRow(Icons.Rounded.Info, ORANGE, t("About Tom's Jukebox", "Giới Thiệu Tom's Jukebox"), t("Version, feedback", "Phiên bản, góp ý"), th, false, false, onAbout)
            MoreRow(Icons.Rounded.History, Color(0xFF6C7A89), t("Playback Log", "Nhật Ký Phát Nhạc"), t("What played and when", "Bài nào phát lúc nào"), th, true, false, onLog)
        }
        // status row: Messages | Feedback | Version
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Messages", "Tin Nhắn") + (if (Messages.unread() > 0) " (${Messages.unread()})" else ""), color = th.accent, fontSize = 13.sp, maxLines = 1,
                modifier = Modifier.clickable { MoreNav.group.value = "data" })
            Text("  |  ", color = th.muted, fontSize = 13.sp)
            Text(t("Feedback", "Góp Ý"), color = th.accent, fontSize = 13.sp, maxLines = 1, modifier = Modifier.clickable { onMail() })
            Text("  |  ", color = th.muted, fontSize = 13.sp)
            Text(t("Version ", "Phiên Bản ") + App.VERSION, color = th.muted, fontSize = 13.sp, maxLines = 1)
        }
        Text("One of Tom's Technology Solutions Products", color = th.muted, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
        Spacer(Modifier.height(30.dp))
    }
}

private fun sectionName(vi: String): String {
    val en = mapOf("Giao Diện" to "Look", "Giao Diện 3D" to "3D Looks", "Hiệu Ứng Mở App" to "Opening Animation", "Hiệu Ứng Thanh Điều Hướng" to "Bottom Bar Effects",
        "Màn Hình Khoá" to "Lock Screen", "Trăng & Mặt Trời" to "Moon & Sun", "Thanh Phát Màn Hình Khoá" to "Lock Screen Bar", "Màn Hình Chờ Khi Sạc" to "Standby While Charging", "Widget Màn Hình Chính" to "Home Screen Widgets",
        "Ánh Sáng Chạy Viền" to "Edge Lighting", "Viền Theo Nhạc App Khác" to "Edge Lighting For Other Music Apps", "Hẹn Giờ Và Lái Xe" to "Sleep Timer And Driving",
        "Cử Chỉ Và Điện Thoại" to "Gestures And Phone", "Âm Thanh Ra" to "Sound Output", "Danh Sách" to "Lists", "Tiện Ích Thư Viện" to "Library Helpers", "Bài Đã Ẩn" to "Hidden Songs",
        "Lời Bài Hát Nổi" to "Floating Lyrics", "Podcast" to "Podcast", "Thánh Ca & Giờ Kinh" to "Hymns & Prayer Times", "Điện Thoại Gập (Galaxy Z Fold)" to "Foldable Phones (Galaxy Z Fold)",
        "Phím Tắt (DeX / Bàn Phím)" to "Keyboard Shortcuts (DeX / Keyboard)", "Cỡ Chữ Và Ngôn Ngữ" to "Text Size And Language", "Dữ Liệu" to "Data", "Chuyển Máy Dễ Dàng" to "Moving To A New Phone",
        "Chia Sẻ Bằng Mã QR" to "Share With A QR Code", "Đồng Bộ Và Tổng Kết Năm" to "Sync And Year In Music", "Tin Nhắn" to "Messages")
    return t(en[vi] ?: vi, vi)
}

/** Rounded One UI card that holds rows separated by thin lines. */
@Composable
fun GroupCard(th: JTheme, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(26.dp)).background(th.card)) { content() }
}

@Composable
fun MoreRow(icon: ImageVector, colour: Color, title: String, sub: String, th: JTheme, divider: Boolean, selected: Boolean, onClick: () -> Unit) {
    val hp = haptic()
    Column {
        if (divider) Box(Modifier.padding(start = 66.dp, end = 16.dp).fillMaxWidth().height(1.dp).background(th.muted.copy(alpha = 0.16f)))
        Row(Modifier.fillMaxWidth().background(if (selected) th.accent.copy(alpha = 0.14f) else Color.Transparent).clickable { hp(); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(colour), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), tint = Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = th.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (sub.isNotBlank()) Text(sub, color = th.muted, fontSize = 12.5.sp, lineHeight = 16.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = th.muted)
        }
    }
}
