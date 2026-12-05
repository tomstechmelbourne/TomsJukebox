package com.tomstechsolutions.jukebox.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.GeoState
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.data.RadioApi
import com.tomstechsolutions.jukebox.data.Station
import com.tomstechsolutions.jukebox.data.Stations
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.launch

@Composable
fun RadioScreen(act: MainActivity, th: JTheme) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf("NEAR") }
    RadioNav.filter.value?.let { filter = it; RadioNav.filter.value = null }
    var query by rememberSaveable { mutableStateOf("") }
    var online by remember { mutableStateOf<List<Station>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    if (addOpen) AddStationDialog(th) { addOpen = false; filter = "MINE" }
    var note by remember { mutableStateOf("") }

    // follow Tom when he travels to another state
    LaunchedEffect(Unit) {
        if (Prefs.radioAutoState.value) {
            val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (ok) GeoState.current(ctx)?.let { s ->
                if (s != Prefs.radioState.value) {
                    Prefs.radioState.value = s
                    Messages.add(t("Local radio changed to $s.", "Đã đổi đài địa phương sang bang $s."))
                }
            }
        }
    }

    if (act.openRecordings.value) { RecordingsScreen(act, th) { act.openRecordings.value = false }; return }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text("Radio", color = th.text, fontSize = 28.sp, fontFamily = AppFonts.title(), fontWeight = FontWeight.Bold)
        // SBS Tiếng Việt card
        Card(th) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                G(Gl.radio, th.accent, 30.dp)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 10.dp))
                Column(Modifier.weight(1f)) {
                    Text("SBS Tiếng Việt", color = th.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(t("Daily programme (about 2 hours) on SBS Radio 1", "Chương trình mỗi ngày (khoảng 2 tiếng) trên SBS Radio 1"), color = th.muted, fontSize = 12.sp)
                }
            }
            Row(Modifier.padding(top = 8.dp)) {
                Btn(t("Listen Live", "Nghe Trực Tiếp"), th, Gl.play, primary = true) { Core.radioList = Stations.all; Core.playStation(Stations.sbsViet) }
                Btn(t("Catch Up", "Nghe Lại"), th, Gl.podcast) { PodcastNav.openQuery.value = "SBS Vietnamese"; act.tab.intValue = 2 }
            }
        }
        SearchBox(query, t("Search any station worldwide", "Tìm đài bất kỳ trên thế giới"), th) { query = it }
        if (query.length >= 3) Btn(t("Search", "Tìm") + " \"$query\"", th, Gl.search, primary = true) {
            busy = true; filter = "ONLINE"
            scope.launch { online = try { RadioApi.search(query) } catch (_: Exception) { note = t("Can't reach the station list right now.", "Hiện không kết nối được danh sách đài."); emptyList() }; busy = false }
        }
        val chips = listOf("FAV" to "★ " + t("Favourites", "Yêu Thích"), "VNHOURS" to "🕖 " + t("Vietnamese Hours", "Giờ Tiếng Việt"), "NEAR" to t("Near Me", "Gần Tôi") + " (${Prefs.radioState.value})", "AUVN" to t("Vietnamese In Australia", "Tiếng Việt Ở Úc"), "NAT" to t("Australia-Wide", "Toàn Úc")) +
            Stations.auStates.map { it to it } +
            listOf("VN" to t("Vietnam", "Việt Nam"), "VIET" to t("Vietnamese Overseas", "Tiếng Việt Hải Ngoại"), "MUSIC" to t("Music Channels", "Kênh Nhạc"), "HIFI" to t("Hi-Fi", "Kênh Nhạc · Hi-Fi"), "HYMN" to t("Hymns & Prayer", "Thánh Ca & Giờ Kinh"), "GENRE" to t("Genres", "Thể Loại")) +
            (if (Stations.custom().isNotEmpty()) listOf("MINE" to t("Added By Me", "Đài Tự Thêm")) else emptyList())
        Row(Modifier.horizontalScroll(rememberScrollState())) { chips.forEach { (k, s) -> Chip(s, filter == k, th) { filter = k; online = emptyList() } } }
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            Chip("● " + t("Recordings", "Bản Thâu Âm"), false, th) { act.openRecordings.value = true }
            Chip("＋ " + t("Add A Station", "Tự Thêm Đài"), false, th) { addOpen = true }
            Chip("≥128 kbps", Prefs.radioHq.value, th) { Prefs.radioHq.value = !Prefs.radioHq.value }
            Chip(t("Follow My Location", "Theo Vị Trí"), Prefs.radioAutoState.value, th) {
                Prefs.radioAutoState.value = !Prefs.radioAutoState.value
                if (Prefs.radioAutoState.value) act.ask(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (filter in Stations.auStates || filter == "NEAR") Chip(t("More Online", "Thêm Đài Online"), false, th) {
                busy = true
                val st = if (filter == "NEAR") Prefs.radioState.value else filter
                scope.launch { online = try { RadioApi.byState(st) } catch (_: Exception) { emptyList() }; busy = false; filter = "ONLINE" }
            }
            if (filter == "VIET") Chip(t("Find More", "Tìm Thêm"), false, th) {
                busy = true
                scope.launch { online = try { RadioApi.vietnamese() } catch (_: Exception) { emptyList() }; busy = false; filter = "ONLINE" }
            }
        }
        if (busy) Text(t("Loading…", "Đang tải…"), color = th.muted)
        if (note.isNotBlank()) Text(note, color = th.muted, fontSize = 12.sp)
        val list: List<Station> = when (filter) {
            "ONLINE" -> online
            "FAV" -> Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }.mapNotNull { n -> Stations.all.firstOrNull { it.name == n } }
            "NEAR" -> Stations.all.filter { it.group == Prefs.radioState.value || it.group == "NAT" || it.group == "AUVN" }
            "VN" -> Stations.all.filter { it.country == "VN" }
            "VIET" -> Stations.all.filter { it.country == "OS" }
            "GENRE" -> Stations.all.sortedBy { it.genre }
            else -> Stations.all.filter { it.group == filter }
        }
        if (filter == "VNHOURS") { VnHoursList(th, Modifier.weight(1f)); return@Column }
        LazyColumn(verticalArrangement = Rows, modifier = Modifier.weight(1f)) {
            items(list) { s ->
                val playing = Core.kind.value == "radio" && Core.station.value?.name == s.name
                val sub = buildString {
                    append(if (s.country == "AU" && s.group != "NAT") s.group else Stations.groupName(s.group).ifBlank { s.group })
                    if (s.genre.isNotBlank()) append(" · ").append(Stations.genreName(s.genre))
                    if (s.bitrate > 0) append(" · ${s.bitrate} kbps")
                    if (s.paused) append(" · ").append(t("Paused", "Tạm Ngưng"))
                }
                Row2(s.name, sub, th, selected = playing,
                    leading = { G(Gl.radio, if (s.paused) th.muted else th.accent, 36.dp) },
                    trailing = {
                        if (playing) Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (Core.recording.value) Color(0xFFE53935) else Color(0x33FF5252))
                            .clickable { if (Core.recording.value) Core.stopRecording() else Core.startRecording() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(if (Core.recording.value) "■ " + t("Stop", "Dừng") else "● " + t("Record", "Thâu"), color = if (Core.recording.value) Color.White else Color(0xFFFF6B6B),
                                fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        val fav = s.name in Prefs.radioFavs.value.split('\n')
                        IconBtn(if (fav) Gl.starFull else Gl.star, if (fav) th.accent else th.muted, 20.dp, pad = 6.dp) {
                            val l = Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }
                            Prefs.radioFavs.value = (if (fav) l - s.name else l + s.name).joinToString("\n")
                            com.tomstechsolutions.jukebox.system.Widgets.refresh(com.tomstechsolutions.jukebox.App.ctx)
                        }
                        IconBtn(if (playing && Core.playing.value) Gl.pause else Gl.play, th.text, 24.dp) { if (playing) Core.toggle() else { Core.radioList = list; Core.playStation(s) } }
                    }) { if (playing) act.openNow.value = true else { Core.radioList = list; Core.playStation(s) } }
            }
        }
    }
}

/** "Tự Thêm Đài": paste any stream link (mp3 / aac / m3u8 / pls) with a name. */
@Composable
private fun AddStationDialog(th: JTheme, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose,
        title = { Text(t("Add A Station", "Tự Thêm Đài"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(t("Paste the station's stream link (ends in .mp3, .aac, .m3u8, .pls or /stream…).", "Dán link phát của đài (thường tận cùng .mp3, .aac, .m3u8, .pls hoặc /stream…)."), fontSize = 13.sp)
                androidx.compose.material3.OutlinedTextField(name, { name = it }, label = { Text(t("Name", "Tên Đài")) }, singleLine = true)
                androidx.compose.material3.OutlinedTextField(url, { url = it.trim() }, label = { Text(t("Stream link", "Link Phát")) }, singleLine = true)
                Stations.custom().forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Text(c.name, Modifier.weight(1f), fontSize = 13.sp)
                        androidx.compose.material3.TextButton(onClick = { Stations.removeCustom(c.name) }) { Text(t("Remove", "Xoá")) }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(enabled = name.isNotBlank() && url.startsWith("http"), onClick = {
            Stations.addCustom(name.trim().replace('\t', ' '), url); Messages.add(t("Added ${name.trim()}.", "Đã thêm đài ${name.trim()}.")); onClose() }) { Text(t("Add", "Thêm"), color = th.accent) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onClose) { Text(t("Close", "Đóng")) } })
}

object RadioNav { val filter = mutableStateOf<String?>(null) }

/** Giờ Tiếng Việt: the next 7 days, a red dot on what is on air now, the bell reminds 5 minutes before. */
@Composable
private fun VnHoursList(th: JTheme, modifier: Modifier) {
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); tick++ } }
    val now = remember(tick) { System.currentTimeMillis() }
    val slots = remember(tick) { com.tomstechsolutions.jukebox.playback.VnHours.upcoming(7, now) }
    val days = listOf(t("Sunday", "Chủ Nhật"), t("Monday", "Thứ Hai"), t("Tuesday", "Thứ Ba"), t("Wednesday", "Thứ Tư"), t("Thursday", "Thứ Năm"), t("Friday", "Thứ Sáu"), t("Saturday", "Thứ Bảy"))
    LazyColumn(modifier, verticalArrangement = Rows) {
        item { Text(t("Times are your phone's time. Community stations change their schedules now and then.", "Giờ theo giờ trên máy Tom. Các đài cộng đồng thỉnh thoảng đổi lịch."), color = th.muted, fontSize = 12.sp) }
        var lastDay = ""
        slots.forEach { s ->
            val c = java.util.Calendar.getInstance().apply { timeInMillis = s.start }
            val today = java.util.Calendar.getInstance()
            val dname = if (c.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)) t("Today", "Hôm Nay") + " · " + days[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] else days[c.get(java.util.Calendar.DAY_OF_WEEK) - 1]
            if (dname != lastDay) { lastDay = dname; item(key = "d" + s.start + s.p.name) { Text(dname, color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) } }
            item(key = "s" + s.start + s.p.name) {
                val live = now in s.start until s.end
                val st = Stations.all.firstOrNull { it.name == s.p.station }
                Row2(s.p.name, com.tomstechsolutions.jukebox.playback.VnHours.time(s.start) + " – " + com.tomstechsolutions.jukebox.playback.VnHours.time(s.end) + " · " + s.p.where +
                    (if (s.p.unsure) " · " + t("time may change", "giờ có thể thay đổi") else ""), th, selected = live,
                    leading = { if (live) Text("●", color = Color(0xFFFF4B4B), fontSize = 22.sp) else G(Gl.radio, th.accent, 30.dp) },
                    trailing = {
                        if (live) Text(t("ON AIR", "ĐANG PHÁT"), color = Color(0xFFFF6B6B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
                        val on = com.tomstechsolutions.jukebox.playback.VnHours.reminded(s.p.name)
                        Text(if (on) "🔔" else "🔕", fontSize = 20.sp, modifier = Modifier.clickable { com.tomstechsolutions.jukebox.playback.VnHours.toggleRemind(ctx, s.p.name); tick++ }.padding(8.dp))
                        if (st != null) IconBtn(Gl.play, th.text, 24.dp) { Core.radioList = Stations.all; Core.playStation(st) }
                    }) { st?.let { Core.radioList = Stations.all; Core.playStation(it) } }
            }
        }
        item { Text(t("🔔 = remind me 5 minutes before (a notification; tap it to listen).", "🔔 = nhắc trước 5 phút (hiện thông báo, bấm vô là nghe)."), color = th.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp)) }
    }
}
