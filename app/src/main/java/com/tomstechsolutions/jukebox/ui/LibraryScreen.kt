package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.data.Playlists
import com.tomstechsolutions.jukebox.data.Track
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.launch

@Composable
fun SearchBox(value: String, hint: String, th: JTheme, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(24.dp)).background(th.card).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        G(Gl.search, th.muted, 20.dp); Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = th.text.copy(alpha = 0.72f), fontSize = 15.sp)
            BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = th.text, fontSize = 15.sp),
                cursorBrush = SolidColor(th.accent), modifier = Modifier.fillMaxWidth())
        }
        if (value.isNotEmpty()) IconBtn(Gl.close, th.muted, 16.dp, pad = 4.dp) { onChange("") }
    }
}

@Composable
fun LibraryScreen(act: MainActivity, th: JTheme) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // 0.9.13: the first chip in Tom's order opens when the app starts (Đang Phát by default)
    val order = orderOf(Prefs.libOrder.value, listOf(6, 0, 1, 2, 3, 4, 5, 7))
    var view by rememberSaveable { mutableIntStateOf(order.first()) }
    val collapse = remember { Collapse() }
    var filterOpen by remember { mutableStateOf(false) }
    var qual by rememberSaveable { mutableStateOf("all") }
    val chipsShown = remember { mutableStateOf(true) }
    val nested = remember { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (Prefs.chipsAutoHide.value) { if (available.y < -6f) chipsShown.value = false else if (available.y > 6f) chipsShown.value = true }
            return androidx.compose.ui.geometry.Offset.Zero
        }
    } }
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    val addFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val lines = Prefs.folders.value.split('\n').filter { it.isNotBlank() }.toMutableList()
        uris.forEach { u ->
            try { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            if ("doc:$u" !in lines) lines += "doc:$u"
        }
        Prefs.folders.value = lines.joinToString("\n")
        scope.launch { Library.scan(ctx) }
    }
    val addFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u: Uri? ->
        if (u == null) return@rememberLauncherForActivityResult
        try { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
        val lines = Prefs.folders.value.split('\n').filter { it.isNotBlank() }.toMutableList()
        if (u.toString() !in lines) lines += u.toString()
        Prefs.folders.value = lines.joinToString("\n")
        scope.launch { Library.scan(ctx) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        BigTitle(t("Library", "Thư Viện"), th, collapse.hidden)
        if (!act.audioAllowed.value) {
            Card(th) {
                Text(t("Tom's Jukebox needs permission to see the music on this phone.", "Tom's Jukebox cần quyền để xem nhạc trên điện thoại."), color = th.text)
                Btn(t("Allow Music Access", "Cho Phép Truy Cập Nhạc"), th, Gl.check, primary = true) { act.askAudio() }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SearchBox(query, t("Search songs, artists, albums", "Tìm bài hát, ca sĩ, album"), th) { query = it } }
            if (view == 1 || view == 2 || view == 0) Box(Modifier.padding(start = 6.dp)) { ViewToggle(Prefs.libGrid.value && !(view == 1 && Prefs.albumFlow.value), th) { Prefs.libGrid.value = it; Prefs.albumFlow.value = false } }
            // 0.9.15: Album kiểu "Lật Bìa" (kệ đĩa 3D)
            if (view == 1) Text("◫", color = if (Prefs.albumFlow.value) Color(0xFF04202C) else th.text, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp).clip(RoundedCornerShape(12.dp))
                .background(if (Prefs.albumFlow.value) SKY else Color(0x1FFFFFFF)).clickable { Prefs.albumFlow.value = !Prefs.albumFlow.value }.padding(horizontal = 10.dp, vertical = 5.dp))
            Box {
                var more by remember { mutableStateOf(false) }
                IconBtn(Gl.more, th.text, 22.dp) { more = true }
                DropdownMenu(more, { more = false }) {
                    DropdownMenuItem({ Text(t("+ Add Songs…", "+ Thêm Bài Hát…")) }, { more = false; addFiles.launch(arrayOf("audio/*")) })
                    DropdownMenuItem({ Text(t("+ Add Folder…", "+ Thêm Thư Mục…")) }, { more = false; addFolder.launch(null) })
                    DropdownMenuItem({ Text(if (Library.scanning.value) t("Scanning…", "Đang Quét…") else t("⟳ Rescan", "⟳ Quét Lại")) }, { more = false; scope.launch { Library.scan(ctx) } })
                }
            }
        }
        val names = mapOf(0 to t("Songs", "Bài Hát"), 1 to "Album", 2 to t("Artists", "Nghệ Sĩ"), 3 to t("Folders", "Thư Mục"), 4 to t("Playlists", "Danh Sách"),
            5 to t("Favourites", "Yêu Thích"), 6 to t("Now Playing", "Đang Phát"), 7 to "● " + t("Recordings", "Bản Thâu Âm"))
        val filters = (if (qual != "all") 1 else 0)
        AnimatedVisibility(chipsShown.value || !Prefs.chipsAutoHide.value) { Column {
        // 0.9.13: one row – "Lọc" first, then the chips; hold a chip and drag it to move it
        Box(Modifier.padding(bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterButton(filters, th) { filterOpen = true }
                ReorderRow(order, { it }, { f, to -> Prefs.libOrder.value = moved(order, f, to).joinToString(",") }) { i, _ ->
                    SubTab(names[i] ?: "", view == i, th) { view = i; group = null; Prefs.libChip.value = i }
                }
            }
            Box(Modifier.align(Alignment.CenterEnd).width(28.dp).height(32.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, th.top))))
        }
        } }
        if (filterOpen) LibFilterDialog(th, qual, { qual = it; if (it == "hires") scope.launch { com.tomstechsolutions.jukebox.data.HiRes.scanLibrary(ctx) } }) { filterOpen = false }
        if (query.isBlank() && !collapse.hidden) ListenAgainRow(act, th)
        val all = Library.tracks.value
        val q = query.trim()
        fun match(t: Track) = matches(q, t.title, t.artist, t.album)
        if (filters > 0) FilterNote(t("Filtered: ", "Đang lọc: ") + (if (qual == "hires") "Hi-Res" else "Lossless"), th) { qual = "all" }
        Box(Modifier.weight(1f).nestedScroll(nested).nestedScroll(collapseConnection(collapse))) {
            when {
                view == 7 -> RecordingsScreen(act, th) { view = 0 }
                view == 6 -> QueueView(th.copy(), Modifier.fillMaxSize())
                group != null -> {
                    val list = when (view) {
                        1 -> all.filter { it.album.ifBlank { "—" } == group }.sortedBy { it.trackNo }
                        2 -> all.filter { it.artist.ifBlank { "—" } == group }
                        3 -> all.filter { it.folder.ifBlank { "—" } == group }
                        4 -> (Playlists.all()[group] ?: emptyList()).mapNotNull { Library.byUri(it) }
                        else -> emptyList()
                    }.filter(::match)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBtn(Gl.back, th.text) { group = null }
                            Text(group ?: "", color = th.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (view == 4) Text("QR", color = th.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                .combinedClickableCompat { QrShare.showing.value = (group ?: "") to QrShare.playlist(group ?: "") }.padding(10.dp))
                            if (view == 4) IconBtn(Gl.trash, th.muted) { Playlists.delete(group ?: ""); group = null }
                        }
                        TrackList(list, th)
                    }
                }
                view == 0 -> Column {
                    if (query.isBlank()) DayMusicCard(th)
                    val HR = com.tomstechsolutions.jukebox.data.HiRes
                    val tick = HR.scanned.value
                    val songs = all.filter(::match).filter { tr -> when (qual) {
                        "lossless" -> HR.kind(ctx, tr).let { it == "H" || it == "L" || it == "L?" }
                        "hires" -> tick >= 0 && HR.kind(ctx, tr) == "H"
                        else -> true } }
                    if (query.isNotBlank()) AlsoIn(act, query, th)
                    if (Prefs.libGrid.value) SongGrid(sortTracks(songs, Prefs.libSort.value), th) else TrackList(songs, th, sortable = true)
                }
                view == 5 -> { val fav = Prefs.favSet(); TrackList(all.filter { it.uri in fav && match(it) }, th, sortable = true) }
                view == 4 -> {
                    val pls = Playlists.all()
                    LazyColumn {
                        item { Text(t("Long-press a song's ⋯ menu to add it to a playlist.", "Bấm ⋯ ở bài hát để thêm vào danh sách."), color = th.muted, fontSize = 12.sp) }
                        items(pls.keys.toList()) { name -> Row2(name, "${pls[name]?.size ?: 0} " + t("songs", "bài"), th, leading = { G(Gl.list, th.accent, 36.dp) }) { group = name } }
                    }
                }
                else -> {
                    val groups = when (view) { 1 -> Library.albums(); 2 -> Library.artists(); else -> Library.folders() }
                        .filter { (name, l) -> q.isEmpty() || name.lowercase().contains(q) || l.any(::match) }
                    if (view == 1 && Prefs.albumFlow.value && group == null) CoverFlow(groups, th) { group = it }
                    else if (view == 1 || (view == 2 && Prefs.libGrid.value)) LazyVerticalGrid(GridCells.Adaptive(if (Prefs.libGrid.value) 104.dp else 150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(groups, key = { it.first }) { (name, l) ->
                            Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable { group = name }.padding(4.dp)) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f)) { if (view == 2) ArtistTile(name) else CoverFill(l.first(), th) }
                                Text(name, color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (view == 2) "${l.size} " + t("songs", "bài") else l.first().artist, color = th.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else LazyColumn {
                        items(groups, key = { it.first }) { (name, l) ->
                            Row2(name, "${l.size} " + t("songs", "bài"), th, leading = { if (view == 3) G(Gl.folder, th.accent, 44.dp) else Cover(l.first().uri, l.first().albumId, 48.dp, th, 24.dp) }) { group = name }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverFill(tr: Track, th: JTheme) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { Cover(tr.uri, tr.albumId, maxWidth, th, 14.dp) }
}

/** Sort by Tên / Mới Thêm / Nghe Nhiều / Thời Lượng (0.9.13). */
fun sortTracks(list: List<Track>, by: String): List<Track> = when (by) {
    "added" -> list.sortedByDescending { it.dateAdded }
    "plays" -> list.sortedByDescending { PlayStats.count(it.uri) }
    "length" -> list.sortedByDescending { it.durationMs }
    "none" -> list
    else -> list.sortedBy { norm(it.title) }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TrackList(list: List<Track>, th: JTheme, sortable: Boolean = false) {
    if (list.isEmpty()) {
        Text(if (Library.scanning.value) t("Looking for music…", "Đang tìm nhạc…") else t("No songs here yet.", "Chưa có bài nào."), color = th.muted, modifier = Modifier.padding(16.dp))
        return
    }
    val act = LocalContext.current as? MainActivity
    val fav = Prefs.favSet()
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selecting = selected.isNotEmpty()
    val shown = if (sortable) sortTracks(list, Prefs.libSort.value) else list
    val scope = rememberCoroutineScope()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val twoCols = maxWidth >= 600.dp                        // Fold opened: two columns
    val handles = NowPane.visible.value && !selecting       // Now Playing beside the list: drag ⠿ onto it
    Column {
        // 0.9.17 One UI: "All" tick + count at the top while choosing, the actions in a bar at the bottom
        androidx.activity.compose.BackHandler(selecting) { selected = emptySet() }
        if (selecting) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val all = selected.size == shown.size
            Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { selected = if (all) emptySet() else shown.map { it.uri }.toSet() }.padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                OneCheck(all, th); Text(t("All", "Tất Cả"), color = th.muted, fontSize = 11.sp)
            }
            Text(t("${selected.size} selected", "Đã chọn ${selected.size}"), color = th.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 10.dp))
            Text(t("Cancel", "Huỷ"), color = th.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { selected = emptySet() }.padding(horizontal = 12.dp, vertical = 8.dp))
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            SmallChip("▶ " + t("Play All", "Phát Tất Cả"), false, th) { Core.playTracks(shown) }
            SmallChip("⇄ " + t("Shuffle", "Trộn Bài"), false, th) { Core.playTracks(shown, (shown.indices).random(), shuffled = true) }
            Text("${shown.size} " + t("songs", "bài"), color = th.muted, fontSize = 12.sp)
        }
        val listState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        Box(Modifier.weight(1f)) {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(if (twoCols) 2 else 1), state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = if (sortable && Prefs.libSort.value == "name" && shown.size > 30) 22.dp else 0.dp)) {
                itemsIndexed(shown, key = { _, it -> it.uri }) { i, tr ->
                    var menu by remember { mutableStateOf(false) }
                    val isSel = tr.uri in selected
                    fun toggleSel() { selected = if (isSel) selected - tr.uri else selected + tr.uri }
                    SwipeRow(t("Play Next", "Phát Kế Tiếp"), onRight = if (selecting) null else ({ Prefs.toggleFav(tr.uri) }),
                        onLeft = if (selecting) null else ({ Core.addToQueue(listOf(tr), next = true); Toasts.show(t("Plays next: ", "Phát kế tiếp: ") + tr.title) })) {
                    Box {
                    Row2(tr.title, listOf(tr.artist, tr.album).filter { it.isNotBlank() }.distinct().joinToString(" · "), th, selected = isSel || (!selecting && tr.uri == Core.uri.value),
                        leading = { if (selecting) Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { OneCheck(isSel, th) } else Cover(tr.uri, tr.albumId, RowSize.cover(), th) },
                        trailing = {
                            Column(horizontalAlignment = Alignment.End) {
                                val q = qLabel(tr)
                                if (q.isNotBlank()) Text(q, color = if (q.contains("FLAC") || q.contains("Hi") || q.contains("ALAC")) GOLD_LABEL else th.muted, fontSize = 10.sp,
                                    modifier = Modifier.border(1.dp, if (q.contains("FLAC") || q.contains("Hi") || q.contains("ALAC")) GOLD_LABEL else th.muted.copy(alpha = 0.5f), RoundedCornerShape(5.dp)).padding(horizontal = 4.dp))
                                if (tr.durationMs > 0) Text(fmtTime(tr.durationMs), color = th.muted, fontSize = 12.sp)
                            }
                            if (tr.uri in fav) Text("♥", color = Color(0xFFFF4D6D), fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                            if (handles) DragHandle(tr, th)
                            if (!selecting && !handles) IconBtn(Gl.more, th.muted, 18.dp, pad = 6.dp) { menu = true }   // ⋮ quick menu (long-press now chooses several, One UI)
                        }, onLong = { toggleSel() }) { if (selecting) toggleSel() else Core.playTracks(shown, i) }
                    // nhấn giữ: menu nhanh
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text(t("Play Next", "Phát Kế Tiếp")) }, { Core.addToQueue(listOf(tr), next = true); menu = false })
                        DropdownMenuItem({ Text(t("Add To Queue", "Thêm Vào Hàng Chờ")) }, { Core.addToQueue(listOf(tr)); menu = false })
                        DropdownMenuItem({ Text(if (tr.uri in fav) t("Remove From Favourites", "Bỏ Khỏi Yêu Thích") else "♥ " + t("Add To Favourites", "Thêm Vào Yêu Thích")) }, { Prefs.toggleFav(tr.uri); menu = false })
                        Playlists.all().keys.forEach { pl -> DropdownMenuItem({ Text(t("Add to: ", "Thêm vào: ") + pl) }, { Playlists.add(pl, listOf(tr.uri)); menu = false }) }
                        DropdownMenuItem({ Text(t("New Playlist With This Song", "Danh Sách Mới Với Bài Này")) }, {
                            var n = 1; while (Playlists.all().containsKey(t("Playlist ", "Danh Sách ") + n)) n++
                            Playlists.add(t("Playlist ", "Danh Sách ") + n, listOf(tr.uri)); menu = false
                        })
                        DropdownMenuItem({ Text(t("Share With QR", "Chia Sẻ QR")) }, { menu = false; QrShare.showing.value = tr.title to QrShare.playlistOf(listOf(tr.uri)) })
                        DropdownMenuItem({ Text(t("Song Info", "Thông Tin Bài")) }, { menu = false; X97.batch.value = listOf(tr.uri) })
                        DropdownMenuItem({ Text(t("Select Several…", "Chọn Nhiều Bài…")) }, { menu = false; selected = setOf(tr.uri) })
                        DropdownMenuItem({ Text(t("Hide From Library", "Bỏ Khỏi Thư Viện")) }, { menu = false; act?.hideSongs(listOf(tr.uri)) })
                        DropdownMenuItem({ Text(t("Delete From Phone", "Xoá Khỏi Máy"), color = androidx.compose.ui.graphics.Color(0xFFE53935)) }, { menu = false; act?.deleteSongs(listOf(tr.uri)) })
                    }
                    }
                    }
                }
            }
            if (sortable && Prefs.libSort.value == "name" && shown.size > 30) AzBar(th, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 6.dp)) { l ->
                val idx = shown.indexOfFirst { azKey(it.title) == l || (l == "#" && azKey(it.title) == "#") }.let { if (it < 0) shown.indexOfFirst { azKey(it.title) > l } else it }
                if (idx >= 0) scope.launch { listState.scrollToItem(if (twoCols) idx / 2 * 2 else idx) }
            }
        }
        if (selecting) SelectBar(th, listOf(
            SelAction(androidx.compose.material.icons.Icons.Rounded.PlayArrow, t("Play", "Phát")) { Core.playTracks(shown.filter { it.uri in selected }); selected = emptySet() },
            SelAction(androidx.compose.material.icons.Icons.Rounded.PlaylistAdd, t("Add To List", "Thêm Vào DS")) { PlPick.uris.value = selected.toList() },
            SelAction(androidx.compose.material.icons.Icons.Rounded.QrCode2, t("Share", "Chia Sẻ")) { QrShare.showing.value = t("${selected.size} songs", "${selected.size} bài") to QrShare.playlistOf(selected.toList()) },
            SelAction(androidx.compose.material.icons.Icons.Rounded.VisibilityOff, t("Hide", "Ẩn")) { val l = selected.toList(); act?.hideSongs(l); selected = emptySet()
                Snack.show(t("${l.size} songs hidden", "Đã ẩn ${l.size} bài")) { l.forEach { Prefs.unhide(it) }; Library.refilter() } },
            SelAction(androidx.compose.material.icons.Icons.Rounded.Delete, t("Delete", "Xoá")) { act?.deleteSongs(selected.toList()); selected = emptySet() },
        ), more = listOf(
            t("Batch Edit", "Sửa Hàng Loạt") to { X97.batch.value = selected.toList() },
            t("Copy To USB", "Chép Ra USB") to { X97.usb.value = selected.toList(); X97.usbOpen.value = true },
        ))
        PlaylistPickSheet(th) { selected = emptySet() }
    }
    }
}

private val GOLD_LABEL = Color(0xFFE3C06A)

/** Short format label for a list row, from the file type only (no file reading on the list). */
fun qLabel(tr: Track): String {
    val m = tr.mime.lowercase(); val ext = tr.uri.substringAfterLast('.', "").lowercase()
    return when {
        "flac" in m || ext == "flac" -> "FLAC"
        "alac" in m -> "ALAC"
        "wav" in m || ext == "wav" -> "WAV"
        "dsd" in m || ext == "dsf" || ext == "dff" -> "DSD"
        "mpeg" in m || ext == "mp3" -> "MP3"
        "mp4" in m || "aac" in m || ext == "m4a" -> "AAC"
        "ogg" in m || "opus" in m -> "OGG"
        else -> ""
    }
}
