package com.tomstechsolutions.jukebox.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.App
import com.tomstechsolutions.jukebox.L
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Backup
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.t
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Hue picker used for every "custom colour". */
@Composable
fun HuePicker(current: Int, th: JTheme, onPick: (Int) -> Unit) {
    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(current, hsv)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(current)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient(List(7) { Color.hsv(it * 60f % 360f, 0.8f, 1f) })))
            SliderRow(t("Colour", "Màu"), th, hsv[0], 0f..359f) { onPick(Color.hsv(it, 0.75f, 1f).toArgb()) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(act: MainActivity, th: JTheme) {
    val ctx = LocalContext.current
    var facePick by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    var playLog by remember { mutableStateOf(false) }
    var mailFail by remember { mutableStateOf(false) }
    var showMsgs by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u: Uri? ->
        if (u != null) toast = if (Backup.write(ctx, u)) t("Backup saved.", "Đã sao lưu.") else t("Backup failed.", "Sao lưu bị lỗi.")
    }
    val kitSave = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u: Uri? ->
        if (u != null) toast = if (com.tomstechsolutions.jukebox.data.MoveKit.write(ctx, u)) t("Saved. Open this file on the new phone with \"Restore Everything\".", "Đã lưu. Trên máy mới mở file này bằng \"Khôi Phục Tất Cả\".") else t("Couldn't save.", "Không lưu được.")
    }
    val kitOpen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? ->
        if (u != null && !com.tomstechsolutions.jukebox.data.MoveKit.restore(ctx, u)) toast = t("This file isn't a Tom's Jukebox move file.", "File này không phải file chuyển máy của Tom's Jukebox.")
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? ->
        if (u != null) {
            toast = if (Backup.read(ctx, u)) { L.vi.value = Prefs.lang.value == "vi"; t("Restored. Settings are back.", "Đã khôi phục cài đặt.") } else t("This file isn't a Tom's Jukebox backup.", "File này không phải bản sao lưu Tom's Jukebox.")
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Text(t("More", "Thêm"), color = th.text, fontSize = 28.sp, fontFamily = AppFonts.title(), fontWeight = FontWeight.Bold)
        if (toast.isNotBlank()) Card(th) { Text(toast, color = th.accent) }

        // ---------- one Giao Diện for everything (0.9.10) ----------
        SectionTitle(t("Look", "Giao Diện"), th)
        Text(t("One choice changes everything: skin, player bar and buttons (also on the lock screen, widgets and Driving mode), colours, time bar, edge lighting, visualisation and the opening sound.",
            "Chọn một lần là đổi hết: skin, thanh phát nhạc và nút bấm (cả màn hình khoá, widget, chế độ Lái Xe), màu, thanh thời gian, ánh sáng chạy viền, sóng nhạc và tiếng mở app."), color = th.muted, fontSize = 12.sp)
        StyleRow("look", th) { c -> act.picker.value = c }
        if (!NowPane.visible.value) Pill(Modifier.padding(vertical = 8.dp), big = true)   // Now Playing is already beside the list
        Text(t("Time Bar Knob", "Chấm Thời Gian"), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        KnobPicker(th)
        Card(th) {
            SwitchRow(t("Christmas And Tết Looks By The Calendar", "Tự Đổi Giao Diện Giáng Sinh Và Tết"), th, Prefs.lookSeasonAuto.value,
                t("1–26 December: Christmas look. 23rd of the last lunar month to the 10th of Tết: Tết look. Afterwards your own look comes back.",
                  "1–26/12: giao diện Giáng Sinh. 23 tháng Chạp tới mùng 10 Tết: giao diện Tết. Hết dịp thì tự trở lại giao diện của Tom.")) {
                Prefs.lookSeasonAuto.value = it
                if (!it && Prefs.lookSeasonApplied.value.isNotEmpty()) { if (!Prefs.lookSeasonApplied.value.startsWith("manual:")) Looks.restoreBefore(); Prefs.lookSeasonApplied.value = "" }
                else Looks.checkSeason()
            }
            if (Prefs.lookSeasonAuto.value) {
                StyleRow("lookxmas", th) { c -> act.picker.value = c }
                StyleRow("looktet", th) { c -> act.picker.value = c }
            }
        }
        var more by remember { mutableStateOf(false) }
        Row { Btn(if (more) t("Hide Extra Tweaks ▲", "Ẩn Tuỳ Chỉnh Thêm ▲") else t("Extra Tweaks ▼", "Tuỳ Chỉnh Thêm ▼"), th) { more = !more } }
        if (more) {
            Text(t("Change single parts of the look here. Choosing another look puts them back.", "Đổi riêng từng phần của giao diện ở đây. Chọn giao diện khác thì các chỉnh này trở lại như của giao diện đó."), color = th.muted, fontSize = 12.sp)
            listOf("theme", "skin", "edge", "bar", "viz").forEach { StyleRow(it, th) { c -> act.picker.value = c } }
            if (Prefs.theme.value == "custom") HuePicker(Prefs.customAccent.value, th) { Prefs.customAccent.value = it }
            Row { Btn(t("Custom Theme Colour", "Màu Giao Diện Tự Chọn"), th) { Prefs.theme.value = "custom" } }
            when (Prefs.skin.value) {
                "xp" -> FlowRow { Skins.xpColours.forEach { (k, n) -> Chip(n, Prefs.xpColour.value == k, th) { Prefs.xpColour.value = k } } }
                "grain" -> FlowRow { SkinList.woodTypes.forEachIndexed { i, (en, vi) -> Chip(t(en, vi), Prefs.woodType.value == i, th) { Prefs.woodType.value = i } } }
                "marble" -> FlowRow { SkinList.marbleTypes.forEachIndexed { i, (en, vi) -> Chip(t(en, vi), Prefs.marbleType.value == i, th) { Prefs.marbleType.value = i } } }
                "pill", "slim" -> FlowRow { PillColours.list.indices.forEach { i -> Chip(PillColours.name(i), Prefs.pillColour.value == i, th) { Prefs.pillColour.value = i } } }
                "titan" -> FlowRow { listOf(t("Titanium", "Titan"), t("Granite", "Đá Granite")).forEachIndexed { i, n -> Chip(n, Prefs.titanType.value == i, th) { Prefs.titanType.value = i } } }
            }
            SkinExtras(act, th)
            SliderRow(t("Player Bar Background Strength", "Độ Đậm Nền Thanh Phát"), th, Prefs.pillAlpha.value.coerceIn(0.4f, 1f), 0.4f..1f, label = "${(Prefs.pillAlpha.value.coerceIn(0.4f, 1f) * 100).toInt()}%") { Prefs.pillAlpha.value = it }   // 0.9.16 (Tom's Car #476): 40–100 %, chữ không mờ theo
            SliderRow(t("Wave Strength", "Độ Đậm Sóng Nhạc"), th, Prefs.waveStrength.value, 0f..1.6f, label = "${(Prefs.waveStrength.value * 100).toInt()}%") { Prefs.waveStrength.value = it }
            SliderRow(t("Wave Height", "Độ Cao Sóng"), th, Prefs.waveHeight.value, 0.2f..0.95f, label = "${(Prefs.waveHeight.value * 100).toInt()}%") { Prefs.waveHeight.value = it }
            SwitchRow(t("Double-Tap The Pill To Change Colour", "Nhấp 2 Lần Để Đổi Màu"), th, Prefs.dblTapColour.value,
                t("Off = the small pill opens Now Playing a little faster.", "Tắt thì viên thuốc nhỏ mở trang Đang Phát nhanh hơn một chút.")) { Prefs.dblTapColour.value = it }
        }

        if (Prefs.barColour.value == "custom") HuePicker(Prefs.customBar.value, th) { Prefs.customBar.value = it }

        // ---------- Galaxy Z Fold ----------
        SectionTitle(t("Foldable Phones (Galaxy Z Fold)", "Điện Thoại Gập (Galaxy Z Fold)"), th)
        Card(th) {
            if (!Prefs.foldable.value) Text(t("These work once the app has seen the phone fold. Other phones are not affected.", "Các mục này chạy khi app nhận ra máy gập. Máy thường không bị ảnh hưởng."), color = th.muted, fontSize = 12.sp)
            SwitchRow(t("Two Columns Split At The Fold", "Chia 2 Cột Đúng Chỗ Gập"), th, Prefs.foldSplit.value,
                t("Unfolded: Now Playing on the left, your lists on the right, nothing under the fold.", "Mở máy ra: Đang Phát bên trái, danh sách bên phải, không có gì nằm trên nếp gập.")) { Prefs.foldSplit.value = it }
            SwitchRow(t("Flex Mode On The Table", "Chế Độ Flex Khi Dựng Trên Bàn"), th, Prefs.foldTabletop.value,
                t("Half-folded like a laptop: cover and title on top, big buttons below.", "Gập nửa chừng như laptop: ảnh bìa và tên bài ở trên, nút to ở dưới.")) { Prefs.foldTabletop.value = it }
            SwitchRow(t("Compact Cover Screen", "Gọn Cho Màn Hình Ngoài"), th, Prefs.coverCompact.value,
                t("Folded: smaller header and the slim player bar, more room for lists.", "Gập máy: đầu trang nhỏ, thanh phát mỏng, danh sách rộng hơn.")) { Prefs.coverCompact.value = it }
            Row { Btn(t("Cover Screen Edge Lighting…", "Viền Sáng Màn Hình Ngoài…"), th, primary = true) { act.coverEditor.value = true } }
        }

        // ---------- standby on the charger ----------
        SectionTitle(t("Standby While Charging", "Màn Hình Chờ Khi Sạc"), th)
        Card(th) {
            SwitchRow(t("Show Standby On The Charger", "Hiện Màn Hình Chờ Khi Sạc"), th, Prefs.standbyOn.value,
                t("Lying sideways or half-folded on the table while charging: big clock, cover, title and big buttons.", "Đặt nằm ngang hoặc gập dựng trên bàn khi đang sạc: đồng hồ to, ảnh bìa, tên bài và nút to.")) { Prefs.standbyOn.value = it }
            SwitchRow(t("Dim Red At Night", "Ban Đêm Tối Màu Đỏ"), th, Prefs.standbyNight.value, t("10 pm – 6 am, easy on the eyes.", "22 giờ – 6 giờ sáng, đỡ chói mắt.")) { Prefs.standbyNight.value = it }
            Text(t("Also in Android Settings › Display › Screen Saver › Tom's Jukebox.", "Cũng có trong Cài Đặt Android › Màn Hình › Trình Bảo Vệ Màn Hình › Tom's Jukebox."), color = th.muted, fontSize = 12.sp)
            Row { Btn(t("Clock Face", "Mặt Đồng Hồ") + ": " + AodFaces.name(AodFaces.current()) + "…", th, primary = true) { facePick = true } }
            if (facePick) AodFacePicker(th) { facePick = false }
            Row { Btn(t("Try It", "Xem Thử"), th) { act.forceStandby.value = true; Charging.dismissed.value = false } }
        }

        SectionTitle(t("Text Size And Language", "Cỡ Chữ Và Ngôn Ngữ"), th)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            listOf(1.0f to "A", 1.15f to "A+", 1.3f to "A++").forEach { (v, s) -> Chip(s, Prefs.textScale.value == v, th) { Prefs.textScale.value = v } }
            Spacer(Modifier.width(12.dp))
            Chip("EN", Prefs.lang.value == "en", th) { Prefs.lang.value = "en"; L.vi.value = false }
            Chip("VI", Prefs.lang.value == "vi", th) { Prefs.lang.value = "vi"; L.vi.value = true }
        }

        // ---------- edge lighting ----------
        SectionTitle(t("Edge Lighting", "Ánh Sáng Chạy Viền"), th)
        Card(th) {
            SwitchRow(t("Edge Lighting On", "Bật Ánh Sáng Chạy Viền"), th, Prefs.edgeOn.value, t("${EdgeEffects.names.size} effects – choose with \"Look › Extra Tweaks › Edge Lighting\".", "${EdgeEffects.names.size} kiểu – chọn ở mục \"Giao Diện › Tuỳ Chỉnh Thêm › Ánh Sáng Chạy Viền\".")) { Prefs.edgeOn.value = it }
            Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(14.dp))) { EdgePreview(Motifs.edgeStyle().first, Modifier.fillMaxSize()) }
            Text(t("Change the effect with \"Look › Extra Tweaks › Edge Lighting\".", "Đổi kiểu bằng mục \"Giao Diện › Tuỳ Chỉnh Thêm › Ánh Sáng Chạy Viền\"."), color = th.muted, fontSize = 12.sp)
            SliderRow(t("Speed", "Tốc Độ") + "  ( [ ] )", th, Prefs.edgeSpeed.value.toFloat(), 0f..4f, 3, EdgeEffects.speedName(Prefs.edgeSpeed.value)) { Prefs.edgeSpeed.value = it.toInt() }
            Text(t("Colour", "Màu"), color = th.text)
            FlowRow {
                listOf("cover" to t("From Cover", "Theo Ảnh Bìa"), "rainbow" to t("Rainbow", "Cầu Vồng"), "brand" to t("Tom's Colours", "Màu Tom's"),
                    "skin" to t("Follow Skin", "Theo Skin"), "multi" to t("Multicolour", "Đa Sắc"), "custom" to t("Custom", "Tự Chọn"))
                    .forEach { (k, s) -> Chip(s, Prefs.edgeColour.value == k, th) { Prefs.edgeColour.value = k } }
            }
            if (Prefs.edgeColour.value == "custom") HuePicker(Prefs.edgeCustom.value, th) { Prefs.edgeCustom.value = it }
            SliderRow(t("Thickness", "Độ Dày"), th, Prefs.edgeThick.value, 2f..10f, label = "${Prefs.edgeThick.value.toInt()}") { Prefs.edgeThick.value = it }
            SliderRow(t("Brightness", "Độ Sáng"), th, Prefs.edgeBright.value, 0.2f..1f, label = "${(Prefs.edgeBright.value * 100).toInt()}%") { Prefs.edgeBright.value = it }
            SliderRow(t("Opacity", "Độ Trong Suốt"), th, Prefs.edgeAlpha.value, 0.15f..1f, label = "${(Prefs.edgeAlpha.value * 100).toInt()}%") { Prefs.edgeAlpha.value = it }
            SliderRow(t("Trail Length", "Độ Dài Vệt Sáng"), th, Prefs.edgeLen.value, 0.4f..2.5f, label = String.format(Locale.US, "%.1f×", Prefs.edgeLen.value)) { Prefs.edgeLen.value = it }
            EdgeParticleSettings(th)
            Text(t("When", "Lúc Chạy"), color = th.text)
            FlowRow {
                listOf("always" to t("Always", "Luôn Luôn"), "playing" to t("While Playing", "Khi Đang Phát"), "change" to t("Flash On Song Change", "Lóe Lên Khi Đổi Bài"))
                    .forEach { (k, s) -> Chip(s, Prefs.edgeWhen.value == k, th) { Prefs.edgeWhen.value = k } }
            }
            Text(t("Where", "Chạy Ở Đâu"), color = th.text)
            FlowRow {
                listOf("window" to t("Screen Edge", "Viền Màn Hình"), "pill" to t("Around The Pill", "Quanh Thanh Viên Thuốc"), "both" to t("Both", "Cả Hai"))
                    .forEach { (k, s) -> Chip(s, Prefs.edgeWhere.value == k, th) { Prefs.edgeWhere.value = k } }
            }
            SwitchRow(t("Pulse With The Beat", "Nhấp Nháy Theo Nhịp"), th, Prefs.edgeBeat.value) { Prefs.edgeBeat.value = it }
            SwitchRow(t("Change Effect Automatically", "Tự Đổi Hiệu Ứng"), th, Prefs.edgeAuto.value, t("A new effect every 30 seconds.", "Mỗi 30 giây đổi một kiểu.")) { Prefs.edgeAuto.value = it }
            SwitchRow(t("Random For Each Song", "Ngẫu Nhiên Mỗi Bài"), th, Prefs.edgeRandom.value) { Prefs.edgeRandom.value = it; if (it) Prefs.edgeAuto.value = false }
            SwitchRow(t("Rotate My ★ Favourites (one per song)", "Xoay Vòng Kiểu ★ Yêu Thích (mỗi bài một kiểu)"), th, Prefs.edgeFavRotate.value,
                t("Long-press an effect in the picker to mark it ★.", "Nhấn giữ một kiểu trong ô chọn để đánh dấu ★.")) { Prefs.edgeFavRotate.value = it }
            SwitchRow(t("Light The Screen Edge", "Chạy Viền Màn Hình"), th, Prefs.edgeScreen.value) { Prefs.edgeScreen.value = it }
            val auto = Prefs.edgeCorner.value < 0f
            SwitchRow(t("Match The Screen Corners Automatically", "Tự Khớp Góc Màn Hình"), th, auto, t("Turn off to set the corner yourself.", "Tắt để tự chỉnh độ bo góc.")) { Prefs.edgeCorner.value = if (it) -1f else 40f }
            if (!auto) SliderRow(t("Corner Roundness", "Độ Bo Góc"), th, Prefs.edgeCorner.value, 0f..80f, label = "${Prefs.edgeCorner.value.toInt()} dp") { Prefs.edgeCorner.value = it }
        }

        MoreExtras(act, th)
        Extras097(act, th)

        // ---------- sleep, driving ----------
        // ---------- 0.9.11: edge for other music apps ----------
        SectionTitle(t("Edge Lighting For Other Music Apps", "Viền Theo Nhạc App Khác"), th)
        Card(th) {
            val om = com.tomstechsolutions.jukebox.system.OtherMusic
            SwitchRow(t("Light The Edge When Another App Plays", "Bật Viền Khi App Khác Phát Nhạc"), th, Prefs.otherEdge.value,
                t("Spotify, YouTube Music, Samsung Music… The edge runs over that app while it plays and turns off when the music stops.",
                    "Spotify, YouTube Music, Samsung Music… Viền chạy trên app đó khi đang phát nhạc, nhạc dừng thì tự tắt.")) { Prefs.otherEdge.value = it; om.refresh() }
            if (Prefs.otherEdge.value) {
                val access = om.hasAccess(ctx)
                Text((if (access) "✓ " else "✗ ") + t("Notification access – to know which app plays what.", "Truy cập thông báo – để biết app nào đang phát bài gì."), color = if (access) th.text else th.accent, fontSize = 13.sp)
                if (!access) Btn(t("Open Notification Access", "Mở Quyền Truy Cập Thông Báo"), th) { om.askAccess(ctx) }
                val mic = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                Text((if (mic) "✓ " else "✗ ") + t("Microphone – Android asks for it to measure the sound going to the speaker. Nothing is recorded, saved or sent. Without it the edge follows a made-up beat.",
                    "Micro – Android bắt xin quyền này mới đo được sóng nhạc đang phát ra loa. App không thâu âm, không lưu, không gửi đi đâu. Không cho thì viền chạy nhịp giả."), color = if (mic) th.text else th.muted, fontSize = 13.sp)
                if (!mic) Btn(t("Allow Microphone", "Cho Phép Micro"), th) { act.ask(android.Manifest.permission.RECORD_AUDIO) }
                val draw = com.tomstechsolutions.jukebox.system.OtherEdgeOverlay.canDraw(ctx)
                Text((if (draw) "✓ " else "✗ ") + t("Display over other apps – to draw the edge on top.", "Hiển thị trên ứng dụng khác – để vẽ viền lên trên."), color = if (draw) th.text else th.accent, fontSize = 13.sp)
                if (!draw) Btn(t("Open Permission", "Mở Quyền"), th) { com.tomstechsolutions.jukebox.system.OtherEdgeOverlay.askDraw(ctx) }
                val apps = om.seenApps.value
                if (apps.isNotEmpty()) {
                    Text(t("Apps (tap to leave one out)", "Các app (bấm để bỏ ra / bật lại)"), color = th.text, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        apps.forEach { pkg -> val off = pkg in Prefs.otherEdgeOff.value.split('\n')
                            Chip(om.appName(ctx, pkg), !off, th) { val l = Prefs.otherEdgeOff.value.split('\n').filter { it.isNotBlank() }
                                Prefs.otherEdgeOff.value = (if (off) l - pkg else l + pkg).joinToString("\n"); om.refresh() } }
                    }
                }
                if (om.playing.value) Text("♪ " + om.appName(ctx, om.app.value) + (if (om.title.value.isNotBlank()) " · " + om.title.value else ""), color = th.accent, fontSize = 13.sp)
            }
        }

        SectionTitle(t("Sleep Timer And Driving", "Hẹn Giờ Và Lái Xe"), th)
        Row { Btn(t("Sleep Timer…", "Hẹn Giờ Tắt Nhạc…"), th, Gl.timer, primary = true) { act.showSleep.value = true } }

        // ---------- phone ----------
        SectionTitle(t("Gestures And Phone", "Cử Chỉ Và Điện Thoại"), th)
        Card(th) {
            SwitchRow(t("Vibrate On Touch", "Rung Nhẹ Khi Bấm"), th, Prefs.haptics.value) { Prefs.haptics.value = it }
            SwitchRow(t("Swipe The Pill To Change Song", "Vuốt Thanh Viên Thuốc Để Đổi Bài"), th, Prefs.swipePill.value) { Prefs.swipePill.value = it }
            SwitchRow(t("Shake To Skip", "Lắc Máy Để Qua Bài"), th, Prefs.shakeSkip.value) { Prefs.shakeSkip.value = it }
            SwitchRow(t("Headset Button: 1 Play · 2 Next · 3 Previous", "Nút Tai Nghe: 1 Phát · 2 Bài Sau · 3 Bài Trước"), th, Prefs.headsetTriple.value) { Prefs.headsetTriple.value = it }
            SwitchRow(t("Play When Headphones / Bluetooth Connect", "Tự Phát Khi Cắm Tai Nghe / Nối Bluetooth"), th, Prefs.autoPlayHeadset.value) { Prefs.autoPlayHeadset.value = it }
            SwitchRow(t("Disc Spins With The Beat", "Đĩa Quay Theo Nhịp"), th, Prefs.spinBeat.value) { Prefs.spinBeat.value = it }
            SwitchRow(t("Blurred Cover Background", "Nền Mờ Theo Ảnh Bìa"), th, Prefs.blurBg.value) { Prefs.blurBg.value = it }
            SwitchRow(t("Battery Saver Below 20 %", "Tiết Kiệm Pin Dưới 20 %"), th, Prefs.batterySaver.value, t("Slows animations, turns edge lighting off.", "Giảm hiệu ứng, tắt ánh sáng chạy viền.")) { Prefs.batterySaver.value = it }
        }

        SectionTitle(t("Lock Screen", "Màn Hình Khoá"), th)
        Card(th) {
            SwitchRow(t("Tom's Jukebox Lock Screen", "Màn Hình Khoá Tom's Jukebox"), th, Prefs.customLock.value,
                t("Pill, edge lighting and a big clock when the screen wakes while music plays.", "Thanh viên thuốc, ánh sáng chạy viền và đồng hồ lớn khi mở màn hình lúc đang nghe nhạc.")) { Prefs.customLock.value = it }
            if (Prefs.customLock.value && Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(ctx)) {
                Text(t("Android needs \"Display over other apps\" for this.", "Android cần quyền \"Hiển thị trên ứng dụng khác\" cho việc này."), color = th.accent, fontSize = 13.sp)
                Btn(t("Open Permission", "Mở Quyền"), th, Gl.lock) {
                    try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName))) } catch (_: Exception) { }
                }
            }
            if (Prefs.customLock.value) {
                Text(t("Background", "Nền Màn Hình Khoá"), color = th.text, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("art" to t("Blurred Cover", "Ảnh Bìa Mờ"), "face" to t("Clock Face", "Mặt Đồng Hồ"), "nativity" to t("Bethlehem Pictures", "Hình Hang Đá Bê-lem"))
                        .forEach { (k, n) -> Chip(n, Prefs.lockBg.value == k, th) { Prefs.lockBg.value = k } }
                }
                if (Prefs.lockBg.value == "face") Btn(t("Clock Face", "Mặt Đồng Hồ") + ": " + AodFaces.name(AodFaces.current()) + "…", th) { facePick = true }
                if (Prefs.lockBg.value == "nativity") Text(t("The two pictures take turns, one a day.", "2 hình đổi qua lại, mỗi ngày một hình."), color = th.muted, fontSize = 12.sp)
            }
            SwitchRow(t("Hide Song Names On The Lock Screen", "Ẩn Chữ Trên Màn Hình Khoá"), th, Prefs.lockHideText.value,
                t("Now Bar and the lock screen card show only \"Tom's Jukebox\" and the buttons.", "Now Bar và thẻ nhạc trên màn hình khoá chỉ hiện \"Tom's Jukebox\" và nút bấm.")) { Prefs.lockHideText.value = it }
            SwitchRow(t("Classic Music Card", "Thẻ Nhạc Kiểu Cũ"), th, Prefs.lockClassic.value,
                t("Plain card without the new picture and buttons. Turns on by itself if the new card fails. Takes effect after the music stops and starts again.",
                  "Thẻ đơn giản, không hình tự vẽ và nút riêng. Tự bật nếu thẻ mới bị lỗi. Có hiệu lực sau khi tắt nhạc rồi phát lại.")) { Prefs.lockClassic.value = it }
            Text(t("Samsung Now Bar and the lock screen controls show Tom's Jukebox automatically (Settings › Lock screen and AOD › Now bar). Always On Display can't be drawn by other apps.",
                "Samsung Now Bar và nút điều khiển trên màn hình khoá tự hiện Tom's Jukebox (Cài đặt › Màn hình khoá và AOD › Now bar). Màn hình Always On Display thì ứng dụng khác không vẽ được."),
                color = th.muted, fontSize = 12.sp)
        }

        // ---------- hidden songs ----------
        val hid = Prefs.hiddenSet()
        if (hid.isNotEmpty()) {
            SectionTitle(t("Hidden Songs", "Bài Đã Ẩn") + " (${hid.size})", th)
            Card(th) {
                hid.take(50).forEach { u ->
                    val tr = com.tomstechsolutions.jukebox.data.Library.all.value.firstOrNull { it.uri == u }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr?.title ?: u.substringAfterLast('/'), color = th.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        Btn(t("Show Again", "Hiện Lại"), th) { Prefs.unhide(u); com.tomstechsolutions.jukebox.data.Library.refilter() }
                    }
                }
            }
        }

        // ---------- data ----------
        SectionTitle(t("Data", "Dữ Liệu"), th)
        Row {
            Btn(t("Backup…", "Sao Lưu…"), th, Gl.up) { backup.launch("TomsJukebox-backup-$stamp.json") }
            Btn(t("Restore…", "Khôi Phục…"), th, Gl.down) { restore.launch(arrayOf("application/json", "*/*")) }
        }
        Text(t("The same backup file opens in Tom's Jukebox for Windows.", "File sao lưu này mở được trong Tom's Jukebox bản Windows."), color = th.muted, fontSize = 12.sp)
        SectionTitle(t("Share With A QR Code", "Chia Sẻ Bằng Mã QR"), th)
        Card(th) {
            Text(t("Show a code on this phone and scan it with Tom's Jukebox on another phone. Playlists: open the playlist and tap QR.",
                "Hiện mã trên máy này rồi quét bằng Tom's Jukebox trên máy kia. Danh sách phát: mở danh sách rồi bấm QR."), color = th.muted, fontSize = 12.sp)
            FlowRow {
                Btn(t("Scan QR Code…", "Quét Mã QR…"), th, primary = true) { QrShare.scan(ctx) { toast = it } }
                Btn(t("My Look", "Giao Diện Của Tom"), th) { QrShare.showing.value = t("My Look", "Giao Diện") to QrShare.look() }
                if (com.tomstechsolutions.jukebox.data.Stations.custom().isNotEmpty()) Btn(t("My Stations", "Đài Tự Thêm"), th) { QrShare.showing.value = t("My Stations", "Đài Tự Thêm") to QrShare.stations() }
            }
        }

        SectionTitle(t("Hymns & Prayer Times", "Thánh Ca & Giờ Kinh"), th)
        Card(th) {
            SwitchRow(t("Angelus Bell At 12:00 And 18:00", "Chuông Truyền Tin Lúc 12 Giờ Và 18 Giờ"), th, Prefs.angelus.value,
                t("A church bell; music turns down while it rings.", "Tiếng chuông nhà thờ; nhạc tự nhỏ lại khi chuông đổ.")) { Prefs.angelus.value = it; Angelus.schedule(ctx) }
            if (Prefs.angelus.value) {
                SliderRow(t("Bell Volume", "Âm Lượng Chuông"), th, Prefs.angelusVol.value, 0.1f..1f, label = "${(Prefs.angelusVol.value * 100).toInt()}%") { Prefs.angelusVol.value = it }
                Row { Btn(t("Hear It", "Nghe Thử"), th) { Angelus.ring(ctx, 12) } }
            }
            Text(t("Hymn stations: Radio › Hymns & Prayer. Hymn and prayer podcasts: Podcast › Hymns & Prayer.",
                "Đài thánh ca: Radio › Thánh Ca & Giờ Kinh. Podcast thánh ca, giờ kinh: Podcast › Thánh Ca & Giờ Kinh."), color = th.muted, fontSize = 12.sp)
        }
        SwitchRow(t("Music For The Time Of Day", "Gợi Ý Nhạc Theo Giờ"), th, Prefs.dayMusic.value,
            t("A suggestion at the top of Songs: what you usually play in the morning, evening or late at night.", "Gợi ý ở đầu trang Bài Hát: nhạc Tom hay nghe buổi sáng, buổi tối hay đêm khuya.")) { Prefs.dayMusic.value = it }

        SectionTitle(t("Moving To A New Phone", "Chuyển Máy Dễ Dàng"), th)
        Card(th) {
            Text(t("One file with everything: settings, look, edge styles, playlists, favourites, history, own stations, podcasts, lyrics and your own pictures. Save it to the phone, a USB stick or Google Drive (choose Drive in the file picker). The music files themselves stay where they are.",
                "Một file chứa tất cả: cài đặt, giao diện, kiểu viền, danh sách phát, yêu thích, lịch sử, đài tự thêm, podcast, lời bài hát và hình của Tom. Lưu vào máy, USB hay Google Drive (chọn Drive trong khung chọn file). Riêng các file nhạc vẫn nằm nguyên chỗ cũ."), color = th.muted, fontSize = 12.sp)
            Row {
                Btn(t("Save Everything…", "Lưu Tất Cả…"), th, Gl.up, primary = true) { kitSave.launch("TomsJukebox-chuyen-may-$stamp.zip") }
                Btn(t("Restore Everything…", "Khôi Phục Tất Cả…"), th, Gl.down) { kitOpen.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
            }
            Text(t("Restoring keeps a safety copy of what is on this phone now, then the app restarts.", "Khi khôi phục, app giữ một bản an toàn của dữ liệu hiện tại rồi tự mở lại."), color = th.muted, fontSize = 12.sp)
        }

        // ---------- shortcuts ----------
        SectionTitle(t("Keyboard Shortcuts (DeX / Keyboard)", "Phím Tắt (DeX / Bàn Phím)"), th)
        Card(th) {
            listOf("Space / X / C" to t("Play / Pause", "Phát / Tạm Dừng"), "Z / B" to t("Previous / Next", "Bài Trước / Bài Sau"), "V" to t("Stop", "Dừng"),
                "← →" to t("Back / forward 5 s (Shift: 30 s)", "Lùi / tới 5 giây (Shift: 30 giây)"), "↑ ↓" to t("Volume", "Âm Lượng"),
                "S / R" to t("Shuffle / Repeat", "Trộn Bài / Lặp Lại"), "[ ]" to t("Edge lighting slower / faster", "Ánh sáng chạy viền chậm / nhanh hơn"),
                "E" to t("Next edge effect", "Hiệu ứng viền kế tiếp"), "G" to t("Next visualisation", "Hiệu ứng sóng kế tiếp"), "L" to t("Lyrics", "Lời Bài Hát"),
                "F" to t("Favourite ★", "Yêu Thích ★"), "Ctrl+Shift+T" to t("Sleep timer", "Hẹn giờ tắt nhạc"), "1 – 5" to t("Pages", "Các trang"), "Esc" to t("Close", "Đóng"))
                .forEach { (k, v) -> Row(Modifier.padding(vertical = 3.dp)) { Text(k, color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp)); Text(v, color = th.text, fontSize = 13.sp) } }
        }

        // ---------- messages ----------
        if (showMsgs) {
            SectionTitle(t("Messages", "Tin Nhắn"), th)
            Card(th) {
                if (Messages.list.isEmpty()) Text(t("No messages.", "Chưa có tin nhắn."), color = th.muted)
                Messages.list.take(30).forEach { m ->
                    Text(SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(m.time)) + "  " + m.text, color = th.text, fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 3.dp).clickable { if ("Recordings" in m.text) { act.openRecordings.value = true; act.tab.intValue = 1 } })
                }
            }
        }
        Row {
            Btn(t("About", "Giới Thiệu"), th, Gl.info) { about = true }
            Spacer(Modifier.width(8.dp))
            Btn(t("Playback Log", "Nhật Ký Phát Nhạc"), th) { playLog = true }
        }
        // status row: Messages | Feedback | Version
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Messages", "Tin Nhắn") + (if (Messages.unread() > 0) " (${Messages.unread()})" else ""), color = th.accent, fontSize = 13.sp,
                modifier = Modifier.clickable { showMsgs = !showMsgs; Messages.markRead() })
            Text("  |  ", color = th.muted, fontSize = 13.sp)
            Text(t("Feedback", "Góp Ý"), color = th.accent, fontSize = 13.sp, modifier = Modifier.clickable { if (!sendFeedback(ctx)) mailFail = true })
            Text("  |  ", color = th.muted, fontSize = 13.sp)
            Text(t("Version ", "Phiên Bản ") + App.VERSION, color = th.muted, fontSize = 13.sp)
        }
        Text("One of Tom's Technology Solutions Products", color = th.muted, fontSize = 11.sp)
        Spacer(Modifier.height(30.dp))
    }
    if (about) AboutDialog(th) { about = false }
    if (playLog) PlayLogDialog(th) { playLog = false }
    if (mailFail) FeedbackFallback(th) { mailFail = false }
}
