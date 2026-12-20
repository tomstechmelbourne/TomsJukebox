package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t

/** New settings in 0.9.3: bottom pill size, library chips, navigation effects, opening animation, lock-screen pill, widgets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreExtras(act: MainActivity, th: JTheme) {
    val ctxS = androidx.compose.ui.platform.LocalContext.current
    Sec(t("Bottom Bar Effects", "Hiệu Ứng Thanh Điều Hướng"), th, "Hiệu Ứng Thanh Điều Hướng") {
        Card(th) {
            Text(t("Pick one or more – they can be combined.", "Chọn một hay nhiều kiểu – kết hợp được với nhau."), color = th.muted, fontSize = 12.sp)
            FlowRow { NavFx.list.forEach { (k, n) -> Chip((if (NavFx.on(k)) "✓ " else "") + t(n.first, n.second), NavFx.on(k), th) { NavFx.toggle(k) } } }
            SwitchRow(t("Vibrate When Changing Page", "Rung Nhẹ Khi Đổi Mục"), th, Prefs.navHaptic.value) { Prefs.navHaptic.value = it }
            SliderRow(t("Effect Speed", "Tốc Độ Hiệu Ứng"), th, Prefs.fxSpeed.value, 0.5f..2f, label = "${(Prefs.fxSpeed.value * 100).toInt()}%") { Prefs.fxSpeed.value = it }
        }

        // 0.9.15 – giao diện 3D (tab K của trang demo)
    }
    Sec(t("Lists", "Danh Sách"), th, "Danh Sách") {
        Card(th) {
            Text(t("Row size", "Cỡ dòng"), color = th.text, fontSize = 14.sp)
            FlowRow { listOf("compact" to t("Compact", "Gọn"), "medium" to t("Medium", "Vừa"), "wide" to t("Roomy", "Rộng")).forEach { (k, n) -> Chip(n, Prefs.rowSize.value == k, th) { Prefs.rowSize.value = k } } }
            SwitchRow(t("Swipe On A Row", "Vuốt Trên Dòng"), th, Prefs.rowSwipe.value,
                t("Swipe right = ♥ Favourite, swipe left = Play Next (songs) / Played (podcasts).", "Vuốt phải = ♥ Yêu Thích, vuốt trái = Phát Kế Tiếp (bài hát) / Đã Nghe (podcast).")) { Prefs.rowSwipe.value = it }
            Text(t("Hold a Library chip or a bottom tab, then drag it to move it. The first one opens when the app starts.",
                "Nhấn giữ một ô trong Thư Viện hoặc một tab ở dưới rồi kéo để đổi chỗ. Ô / tab đầu tiên là chỗ mở ra khi vô app."), color = th.muted, fontSize = 12.sp)
            SwitchRow(t("Hide The Library Chips While Scrolling", "Ẩn Hàng Chọn Mục Khi Cuộn Thư Viện"), th, Prefs.chipsAutoHide.value) { Prefs.chipsAutoHide.value = it }
            Btn(t("Reset Chips & Tabs", "Trở Về Như Cũ"), th) { Prefs.libOrder.value = "6,0,1,2,3,4,5,7"; Prefs.navOrder.value = "0,1,2,3" }
        }

    }
    Sec("Podcast", th, "Podcast") {
        Card(th) {
            SwitchRow(t("Download The Highest Quality", "Tải Bản Chất Lượng Cao"), th, Prefs.podHQ.value,
                t("Always the original file, never re-compressed; the higher-bitrate version when a channel offers one.", "Luôn tải file gốc, không nén lại; kênh nào có bản bitrate cao hơn thì tải bản đó.")) { Prefs.podHQ.value = it }
            Text(t("Auto download keeps the newest:", "Tải tự động giữ số tập mới nhất:"), color = th.text, fontSize = 14.sp)
            FlowRow { listOf(3, 5, 10, 20).forEach { n -> Chip(t("$n episodes", "$n tập"), Prefs.podKeep.value == n, th) { Prefs.podKeep.value = n } } }
            Text(t("Recording a podcast: ● next to Play records from now until you stop; [A B] ✂ on Now Playing cuts a part; long-press an episode › Save Whole Episode. Files go to Recordings › Podcast.",
                "Thâu podcast: ● bên trái Play thâu từ lúc bấm tới lúc dừng; [A B] ✂ ở Đang Phát để cắt một đoạn; nhấn giữ một tập › Lưu Cả Tập. File nằm trong Bản Thâu Âm › Podcast."), color = th.muted, fontSize = 12.sp)
        }

    }
    Sec(t("Home Screen Widgets", "Widget Màn Hình Chính"), th, "Widget Màn Hình Chính") {
        Card(th) {
            Text(t("Hold an empty spot on the home screen › Widgets › Tom's Jukebox. Pill, Radio, Podcast, Sleep Timer and Album Cover widgets; stretch them to any size.",
                "Nhấn giữ chỗ trống trên màn hình chính › Tiện ích (Widgets) › Tom's Jukebox. Có widget Viên Thuốc, Radio, Podcast, Hẹn Giờ và Ảnh Bìa; kéo giãn cỡ nào cũng được. Widget Radio dùng các đài ★ Yêu Thích (nhấn ☆ trong mục Radio)."), color = th.muted, fontSize = 12.sp)
            FlowRow {
                listOf("skin" to t("Same As Skin", "Theo Skin"), "cover" to t("Cover Colour", "Theo Ảnh Bìa"), "clear" to t("Transparent", "Trong Suốt"), "frost" to t("Frosted", "Kính Mờ"), "you" to t("Wallpaper Colours", "Theo Hình Nền"))
                    .forEach { (k, n) -> Chip(n, Prefs.widgetBg.value == k, th) { Prefs.widgetBg.value = k; com.tomstechsolutions.jukebox.system.Widgets.refresh(act) } }
            }
            SliderRow(t("Widget Opacity", "Độ Đậm Widget"), th, Prefs.widgetAlpha.value, 0.2f..1f, label = "${(Prefs.widgetAlpha.value * 100).toInt()}%") {
                Prefs.widgetAlpha.value = it; com.tomstechsolutions.jukebox.system.Widgets.refresh(act) }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.androidx_combined(onClick: () -> Unit, onLong: () -> Unit): Modifier = this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLong))
