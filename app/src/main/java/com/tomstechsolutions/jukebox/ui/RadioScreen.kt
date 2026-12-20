package com.tomstechsolutions.jukebox.ui

import androidx.compose.material.icons.rounded.*
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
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
    var filter by rememberSaveable { mutableStateOf("HOME") }   // 0.9.13: grouped page first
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
            // 0.9.16 (Tom's Car #464): only suggest the stations of where Tom is now – nothing changes until he taps
            if (ok) GeoState.current(ctx)?.let { s -> if (s != Prefs.radioState.value) RadioNav.suggest.value = s }
        }
    }

    if (act.openRecordings.value) { RecordingsScreen(act, th) { act.openRecordings.value = false }; return }
    val collapse = remember { Collapse() }
    var filterOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        // 0.9.13: slim header – the title and the SBS strip slide away while the list scrolls
        BigTitle("Radio", th, collapse.hidden)
        androidx.compose.animation.AnimatedVisibility(!collapse.hidden) { Column {
            val sbsLive = com.tomstechsolutions.jukebox.playback.VnHours.onAirNow(Stations.sbsViet.name) || com.tomstechsolutions.jukebox.playback.VnHours.onAirNow("SBS Radio 1")
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(th.accent.copy(alpha = if (sbsLive) 0.18f else 0.08f))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("SBS Tiếng Việt · " + if (sbsLive) t("on air now", "đang phát tiếng Việt") else t("7–9 pm daily", "7–9 giờ tối mỗi ngày"),
                    color = th.text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f))
                Text(t("Catch Up", "Nghe Lại"), color = th.muted, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { PodcastNav.openQuery.value = "SBS Vietnamese"; act.tab.intValue = 2 }.padding(horizontal = 8.dp, vertical = 6.dp))
                Text("▶ " + t("Listen", "Nghe"), color = th.onAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(th.accent)
                    .clickable { Core.radioList = Stations.all; Core.playStation(Stations.sbsViet) }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        } }
        RadioNav.suggest.value?.let { s ->
            val nm = Stations.groupName(s).let { if (it == s) t("stations in $s", "đài bang $s") else it }
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFBB040).copy(alpha = 0.22f))
                .clickable { Prefs.radioState.value = s; filter = s; RadioNav.suggest.value = null }.padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("You're in $s · listen to $nm ›", "Đang ở bang $s · nghe $nm ›"), color = th.text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f))
                Text("✕", color = th.muted, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { RadioNav.suggest.value = null }.padding(horizontal = 8.dp, vertical = 2.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SearchBox(query, t("Search stations worldwide", "Tìm đài trên thế giới"), th) { query = it } }
            Box(Modifier.padding(start = 6.dp)) { ViewToggle(Prefs.radioGrid.value, th) { Prefs.radioGrid.value = it } }
        }
        if (query.length >= 3) Btn(t("Search online", "Tìm trên mạng") + " \"$query\"", th, Gl.search, primary = true) {
            busy = true; filter = "ONLINE"
            scope.launch { online = try { RadioApi.search(query) } catch (_: Exception) { note = t("Can't reach the station list right now.", "Hiện không kết nối được danh sách đài."); emptyList() }; busy = false }
        }
        // 0.9.16 (như Tom's Car #467): Yêu Thích, Đài Tự Thêm, đài vùng đang ở (Melbourne / Adelaide) lên đầu, Việt Nam, Việt Hải Ngoại, Toàn Úc…
        val here = Prefs.radioState.value
        val mel = "VIC" to t("Melbourne Stations", "Đài Melbourne"); val adl = "SA" to t("Adelaide Stations", "Đài Adelaide")
        val chips = listOf("HOME" to t("For You", "Tổng Hợp"), "FAV" to "★ " + t("Favourites", "Yêu Thích")) +
            (if (Stations.custom().isNotEmpty()) listOf("MINE" to t("Added By Me", "Đài Tự Thêm")) else emptyList()) +
            (if (here == "SA") listOf(adl, mel) else listOf(mel, adl)) +
            listOf("VN" to t("Vietnam", "Việt Nam"), "VIET" to t("Vietnamese Overseas", "Việt Hải Ngoại"), "VNHOURS" to t("Vietnamese Hours", "Giờ Tiếng Việt"),
                "NAT" to t("Australia-Wide", "Toàn Úc"), "HYMN" to t("Hymns & Prayer", "Thánh Ca & Giờ Kinh"), "CALM" to t("Easy Listening", "Nhạc Nhẹ & Hòa Tấu"),
                "HIFI" to t("Hi-Fi", "Kênh Nhạc · Hi-Fi"), "MUSIC" to t("Music Channels", "Kênh Nhạc"), "GENRE" to t("Genres", "Thể Loại")) +
            Stations.auStates.filter { it != "VIC" && it != "SA" }.map { it to it } +
            listOf("NEAR" to t("Near Me", "Gần Tôi") + " ($here)")
        val nFilters = (if (Prefs.radioHq.value) 1 else 0) + (if (Prefs.radioSort.value != "default") 1 else 0)
        Box(Modifier.padding(bottom = 4.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                FilterButton(nFilters, th) { filterOpen = true }
                chips.forEach { (k, n) -> SubTab(n, filter == k, th) { filter = k; online = emptyList() } }
                Spacer(Modifier.width(24.dp))
            }
            Box(Modifier.align(Alignment.CenterEnd).width(28.dp).height(32.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, th.top))))
        }
        if (filterOpen) RadioFilterDialog(act, th, filter, onOnline = { st ->
            busy = true; scope.launch { online = try { if (st == "VIET") RadioApi.vietnamese() else RadioApi.byState(st) } catch (_: Exception) { emptyList() }; busy = false; filter = "ONLINE" } },
            onAdd = { addOpen = true }) { filterOpen = false }
        if (busy) Text(t("Loading…", "Đang tải…"), color = th.muted)
        if (note.isNotBlank()) Text(note, color = th.muted, fontSize = 12.sp)
        if (filter == "VNHOURS") { VnHoursList(th, Modifier.weight(1f)); return@Column }
        val base: List<Station> = when (filter) {
            "ONLINE" -> online
            "HOME" -> Stations.all
            "FAV" -> Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }.mapNotNull { n -> Stations.all.firstOrNull { it.name == n } }
            "NEAR" -> Stations.all.filter { it.group == Prefs.radioState.value || it.group == "NAT" || it.group == "AUVN" }
            "VN" -> Stations.all.filter { it.country == "VN" }
            "VIET" -> Stations.all.filter { (it.country == "OS" && it.group != "CALM") || it.group == "AUVN" }
            "GENRE" -> Stations.all.sortedBy { it.genre }
            else -> Stations.all.filter { it.group == filter }
        }
        val list0 = base.filter { (filter == "ONLINE" || matches(query, it.name, it.search, Stations.groupName(it.group))) && (!Prefs.radioHq.value || it.bitrate == 0 || it.bitrate >= 128) }
        val list = when (Prefs.radioSort.value) { "name" -> list0.sortedBy { norm(it.name) }; "quality" -> list0.sortedByDescending { it.bitrate }; else -> list0 }
        val conds = listOfNotNull(chips.firstOrNull { it.first == filter && filter != "HOME" }?.second, if (Prefs.radioHq.value) "≥128 kbps" else null,
            if (Prefs.radioAutoState.value && filter == "NEAR") t("Follow My Location", "Theo Vị Trí") else null)
        if (filter != "HOME" && filter != "ONLINE" && list.size < 5 && conds.isNotEmpty())
            FilterNote(t("Filtering by ${conds.size}: ", "Đang lọc ${conds.size} điều kiện: ") + conds.joinToString(" · "), th) { Prefs.radioHq.value = false; Prefs.radioSort.value = "default"; filter = "HOME"; query = "" }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).nestedScroll(collapseConnection(collapse))) {
            val cols = if (Prefs.radioGrid.value) GridCells.Adaptive(92.dp) else GridCells.Adaptive(if (maxWidth >= 600.dp) 300.dp else maxWidth)   // 0.9.16: 2–3 cột khi rộng
            LazyVerticalGrid(cols, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(if (Prefs.radioGrid.value) 10.dp else 0.dp)) {
                fun section(title: String, l: List<Station>, more: String? = null, count: Int = l.size) {
                    if (l.isEmpty()) return
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h_$title") { GroupBand(title, count, th, if (more != null) ({ filter = more }) else null) }
                    items(l, key = { "$title|" + it.name }) { st -> StationItem(act, st, list = l, th = th, addable = filter == "ONLINE") }
                }
                if (filter == "HOME" && query.isBlank()) {
                    val viet = Stations.all.filter { com.tomstechsolutions.jukebox.playback.VnHours.onAirNow(it.name) || (it.genre == "viet" && it.group == "AUVN") }.take(6)
                    section(t("Vietnamese Now", "Tiếng Việt Bây Giờ"), viet, "VIET")
                    section(t("Favourites", "Yêu Thích"), Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }.mapNotNull { n -> Stations.all.firstOrNull { it.name == n } }, "FAV")
                    section(t("Recently Played", "Nghe Gần Đây"), Prefs.radioRecent.value.split('\n').filter { it.isNotBlank() }.mapNotNull { n -> Stations.all.firstOrNull { it.name == n } })
                    Stations.all.filter { it.group == Prefs.radioState.value }.let { l -> section(Stations.groupName(Prefs.radioState.value).let { if (it == Prefs.radioState.value) t("Near Me", "Gần Tôi") + " ($it)" else it }, l.take(12), Prefs.radioState.value, l.size) }
                    Stations.all.filter { it.group == "NAT" }.let { l -> section(t("Australia-Wide", "Toàn Úc"), l.take(8), "NAT", l.size) }
                } else if (filter == "VN" && query.isBlank()) {   // 0.9.16 (#485): Việt Nam trong nước, chia nhóm
                    listOf("VOV", "HN", "PROV", "VNET").forEach { g -> section(Stations.groupName(g), list.filter { it.group == g }) }
                } else if (filter == "VIET" && query.isBlank()) {   // 0.9.16 (#485): Việt Hải Ngoại – Úc / Mỹ / Đài quốc tế
                    val intl = setOf("RFI Tiếng Việt", "RVA Tiếng Việt (Vatican)", "Chân Lý Á Châu (Radio Veritas Asia)")
                    section(t("Australia", "Úc"), list.filter { it.group == "AUVN" })
                    section(t("USA", "Mỹ"), list.filter { it.group != "AUVN" && it.name !in intl })
                    section(t("International", "Đài Quốc Tế"), list.filter { it.name in intl } + Stations.all.filter { it.name in intl && it !in list })
                } else if (filter != "ONLINE" && filter != "GENRE" && filter != "FAV" && query.isBlank()) {   // 0.9.16 (#486): tiêu đề nhóm dải cam có số đài
                    section(chips.firstOrNull { it.first == filter }?.second ?: Stations.groupName(filter), list)
                    if (list.size < 5) {
                        val like = Stations.all.filter { s0 -> s0 !in list && (list.any { it.genre == s0.genre } || s0.genre == "viet") }.take(5)
                        section(t("Similar Stations", "Đài Gần Giống"), like)
                    }
                } else {
                    if (filter == "ONLINE") item(span = { GridItemSpan(maxLineSpan) }, key = "h_online") { GroupBand(t("Found Online", "Tìm Trên Mạng"), list.size, th, null) }
                    items(list, key = { it.name + it.url }) { st -> StationItem(act, st, list = list, th = th, addable = filter == "ONLINE") }
                    if (list.size < 5 && filter != "ONLINE") {
                        val like = Stations.all.filter { s0 -> s0 !in list && (list.any { it.genre == s0.genre } || s0.genre == "viet") }.take(5)
                        section(t("Similar Stations", "Đài Gần Giống"), like)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
/** One station: logo (real or drawn, red dot while it plays), name + quality, the song on air, ☆ and ▶. Swipe right = ★. */
@Composable
private fun StationItem(act: MainActivity, s: Station, list: List<Station>, th: JTheme, addable: Boolean = false) {
    val playing = Core.kind.value == "radio" && Core.station.value?.name == s.name
    val fav = s.name in Prefs.radioFavs.value.split('\n')
    fun toggleFav() {
        val l = Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }
        Prefs.radioFavs.value = (if (fav) l - s.name else l + s.name).joinToString("\n")
        com.tomstechsolutions.jukebox.system.Widgets.refresh(com.tomstechsolutions.jukebox.App.ctx)
    }
    fun play() { if (playing) act.openNow.value = true else { Core.radioList = list; Core.playStation(s) } }
    if (Prefs.radioGrid.value) {
        Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable { play() }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) { StationLogo(s.name, maxWidth, live = playing) }
            Text(s.name, color = if (playing) th.accent else th.text, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        return
    }
    var menu by remember { mutableStateOf(false) }
    val quality = listOf(s.codec.uppercase().ifBlank { "" }, if (s.bitrate > 0) "${s.bitrate}" else "").filter { it.isNotBlank() }.joinToString(" ")
    val where = if (s.country == "AU" && s.group != "NAT") s.group else Stations.groupName(s.group).ifBlank { s.group }
    val second = if (playing && Core.radioSong.value.isNotBlank()) "♪ " + Core.radioSong.value + " · " + where
        else listOf(where, Stations.genreName(s.genre), if (s.paused) t("Paused", "Tạm Ngưng") else "").filter { it.isNotBlank() }.joinToString(" · ")
    SwipeRow("", onRight = { toggleFav() }, onLeft = null) {
    Box {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (playing) th.accent.copy(alpha = 0.18f) else Color.Transparent)
            .combinedClickable(onClick = { play() }, onLongClick = { menu = true }).padding(horizontal = 6.dp, vertical = RowSize.pad()), verticalAlignment = Alignment.CenterVertically) {
            StationLogo(s.name, RowSize.cover() - 6.dp, live = playing)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.name, color = if (playing) th.accent else th.text, fontSize = RowSize.title(), lineHeight = (RowSize.title().value + 4).sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
                    if (quality.isNotBlank()) Text(quality, color = if (s.bitrate >= 256 || s.codec.contains("FLAC", true)) Color(0xFFE3C06A) else th.muted, fontSize = 9.sp,
                        modifier = Modifier.padding(start = 6.dp).border(1.dp, th.muted.copy(alpha = 0.5f), RoundedCornerShape(5.dp)).padding(horizontal = 4.dp))
                }
                Text(second, color = if (playing) th.text else th.muted, fontSize = RowSize.sub(), lineHeight = (RowSize.sub().value + 4).sp, maxLines = 2)
            }
            if (playing) Text(if (Core.recording.value) "■" else "●", color = Color(0xFFFF6B6B), fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp))
                .clickable { if (Core.recording.value) Core.stopRecording() else Core.startRecording() }.padding(horizontal = 8.dp, vertical = 4.dp))
            // 0.9.16 (#461): station found online → ＋ adds it to "Đài Tự Thêm" (no link to type)
            if (addable) { val have = Stations.custom().any { it.name == s.name }
                Text(if (have) "✓" else "＋", color = if (have) th.muted else th.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !have) { Stations.addCustom(s.name.replace('\t', ' '), s.url); StationLogos.get(s.name); Messages.add(t("Added ${s.name} to Added By Me.", "Đã thêm ${s.name} vào Đài Tự Thêm.")) }.padding(horizontal = 8.dp, vertical = 4.dp)) }
            else IconBtn(if (fav) Gl.starFull else Gl.star, if (fav) th.accent else th.muted, 20.dp, pad = 6.dp) { toggleFav() }
            IconBtn(if (playing && Core.playing.value) Gl.pause else Gl.play, th.text, 24.dp, pad = 6.dp) { if (playing) Core.toggle() else { Core.radioList = list; Core.playStation(s) } }
        }
        androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
            androidx.compose.material3.DropdownMenuItem({ Text("▶ " + t("Play", "Phát")) }, { menu = false; Core.radioList = list; Core.playStation(s) })
            androidx.compose.material3.DropdownMenuItem({ Text(if (fav) t("Remove From Favourites", "Bỏ Yêu Thích") else "★ " + t("Add To Favourites", "Thêm Vào Yêu Thích")) }, { menu = false; toggleFav() })
            androidx.compose.material3.DropdownMenuItem({ Text(t("Station Info", "Thông Tin Đài") + (if (quality.isNotBlank()) " · $quality" else "")) }, { menu = false; Messages.add(s.name + " · " + where + (if (quality.isNotBlank()) " · $quality kbps" else "") + (if (s.url.isNotBlank()) "\n" + s.url else "")) })
        }
    }
    }
}

/** Radio › Lọc: quality, location, sort, recordings, add a station, more stations online. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RadioFilterDialog(act: MainActivity, th: JTheme, filter: String, onOnline: (String) -> Unit, onAdd: () -> Unit, onClose: () -> Unit) {
    OneSheet(t("Filter & Sort", "Lọc & Sắp Xếp"), th, onClose) { Column {
            SwitchRow("≥128 kbps", th, Prefs.radioHq.value, t("Only good-quality streams.", "Chỉ đài phát chất lượng tốt.")) { Prefs.radioHq.value = it; if (it) Prefs.radioSaver.value = false }
            // 0.9.16 (Tom's Car #465)
            SwitchRow(t("Save Mobile Data", "Tiết Kiệm 4G"), th, Prefs.radioSaver.value,
                t("On mobile data, pick the lighter stream of a station. Radio used %.1f MB today.", "Khi xài 4G/5G thì chọn luồng nhẹ của đài. Hôm nay radio dùng %.1f MB.").format(com.tomstechsolutions.jukebox.playback.DataUse.mbToday())) {
                Prefs.radioSaver.value = it; if (it) Prefs.radioHq.value = false }
            SwitchRow(t("Follow My Location", "Theo Vị Trí"), th, Prefs.radioAutoState.value, t("When you travel, suggests the stations of the state you are in (nothing changes until you tap).", "Khi đi xa, gợi ý đài của bang Tom đang ở (không tự đổi khi Tom chưa bấm).")) {
                Prefs.radioAutoState.value = it; if (it) act.ask(Manifest.permission.ACCESS_COARSE_LOCATION) }
            Text(t("Sort", "Sắp Xếp"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
            androidx.compose.foundation.layout.FlowRow { listOf("default" to t("Default", "Mặc Định"), "name" to t("Name", "Tên"), "quality" to t("Best Quality", "Chất Lượng Cao"))
                .forEach { (k, n) -> Chip(n, Prefs.radioSort.value == k, th) { Prefs.radioSort.value = k } } }
            Text(t("Row size", "Cỡ dòng"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
            androidx.compose.foundation.layout.FlowRow { listOf("compact" to t("Compact", "Gọn"), "medium" to t("Medium", "Vừa"), "wide" to t("Roomy", "Rộng")).forEach { (k, n) -> Chip(n, Prefs.rowSize.value == k, th) { Prefs.rowSize.value = k } } }
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 6.dp)) {
                Chip("● " + t("Recordings", "Bản Thâu Âm"), false, th) { onClose(); act.openRecordings.value = true }
                Chip("＋ " + t("Add A Station", "Tự Thêm Đài"), false, th) { onClose(); onAdd() }
                if (filter in Stations.auStates || filter == "NEAR") Chip(t("More Online", "Thêm Đài Online"), false, th) { onClose(); onOnline(if (filter == "NEAR") Prefs.radioState.value else filter) }
                if (filter == "VIET") Chip(t("Find More", "Tìm Thêm"), false, th) { onClose(); onOnline("VIET") }
            }
        } }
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

object RadioNav { val filter = mutableStateOf<String?>(null); val suggest = mutableStateOf<String?>(null) }

/** 0.9.16 (Tom's Car #486): a group title as an orange band across the list, with the number of stations on the right. */
@Composable
fun GroupBand(title: String, count: Int, th: JTheme, onMore: (() -> Unit)?, unit: String = t("stations", "đài")) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFBB040))
        .then(if (onMore != null) Modifier.clickable { onMore() } else Modifier).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color(0xFF2A1A00), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, modifier = Modifier.weight(1f))
        Text("$count $unit" + if (onMore != null) "  ›" else "", color = Color(0xFF2A1A00), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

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
                        androidx.compose.material3.Icon(if (on) androidx.compose.material.icons.Icons.Rounded.NotificationsActive else androidx.compose.material.icons.Icons.Rounded.NotificationsNone,
                            t("Remind me", "Nhắc"), Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable { com.tomstechsolutions.jukebox.playback.VnHours.toggleRemind(ctx, s.p.name); tick++ }.padding(8.dp).size(24.dp),
                            tint = if (on) th.accent else th.muted)
                        if (st != null) IconBtn(Gl.play, th.text, 24.dp) { Core.radioList = Stations.all; Core.playStation(st) }
                    }) { st?.let { Core.radioList = Stations.all; Core.playStation(it) } }
            }
        }
        item { Text(t("Bell = remind me 5 minutes before (a notification; tap it to listen).", "Hình chuông = nhắc trước 5 phút (hiện thông báo, bấm vô là nghe)."), color = th.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp)) }
    }
}
