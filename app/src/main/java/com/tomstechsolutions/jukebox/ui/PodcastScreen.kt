package com.tomstechsolutions.jukebox.ui

import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.data.Episode
import com.tomstechsolutions.jukebox.data.PodSave
import com.tomstechsolutions.jukebox.data.PodStore
import com.tomstechsolutions.jukebox.data.Podcast
import com.tomstechsolutions.jukebox.data.PodcastGroups
import com.tomstechsolutions.jukebox.data.Podcasts
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.launch

object PodcastNav {
    val openQuery = mutableStateOf("")
    val openPodcast = mutableStateOf<Podcast?>(null)       // from a pinned shortcut or a "new episode" alert
    val openBook = mutableStateOf(-1)                        // emulator test: open the n-th channel of "Sách Nói Trọn Bộ" once it has loaded
}

private val topics = listOf(
    Triple("Technology", "Công Nghệ", "technology"), Triple("Business & Money", "Kinh Doanh & Tài Chính", "business finance"),
    Triple("Health", "Sức Khoẻ", "health"), Triple("Learn English", "Học Tiếng Anh", "learn english"),
    Triple("Sport", "Thể Thao", "AFL football"), Triple("Comedy", "Hài & Giải Trí", "comedy"),
)

/** A row of podcast covers you can swipe sideways. Long-press for the channel menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoverRow(title: String, items: List<Podcast>, th: JTheme, selected: Set<String>, onLong: (Podcast) -> Unit, onOpen: (Podcast) -> Unit) {
    val shown = items.filter { !PodStore.hidden(it) }
    if (shown.isEmpty()) return
    if (title.isNotBlank()) SectionTitle(title, th)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(shown) { p ->
            val sel = p.feed in selected && p.feed.isNotBlank() || (p.id.isNotBlank() && p.id in selected)
            Column(Modifier.width(118.dp).clip(RoundedCornerShape(14.dp)).border(if (sel) 3.dp else 0.dp, if (sel) th.accent else Color.Transparent, RoundedCornerShape(14.dp))
                .combinedClickable(onClick = { onOpen(p) }, onLongClick = { onLong(p) })) {
                Cover(p.image, 0, 118.dp, th, 14.dp)
                Text(p.title, color = th.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(p.author, color = th.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun key(p: Podcast) = p.feed.ifBlank { p.id.ifBlank { p.title } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PodcastScreen(th: JTheme) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Podcast>>(emptyList()) }
    var open by remember { mutableStateOf<Podcast?>(null) }
    var eps by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<Podcast?>(null) }
    var epMenu by remember { mutableStateOf<Episode?>(null) }
    var speedFor by remember { mutableStateOf<Podcast?>(null) }
    var skipFor by remember { mutableStateOf<Podcast?>(null) }
    var infoFor by remember { mutableStateOf<Podcast?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Map<String, Podcast>>(emptyMap()) }
    var tick by remember { mutableStateOf(0) }
    var filter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("HOME") }
    var filterOpen by remember { mutableStateOf(false) }
    var onlyNew by remember { mutableStateOf(false) }
    var sortAz by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val subsKey = Prefs.podcasts.state.value + Prefs.podHidden.state.value + Prefs.podNotify.state.value + Prefs.podAutoDl.state.value + tick
    val subs = Podcasts.subscribed()

    var topAu by remember { mutableStateOf<List<Podcast>>(emptyList()) }
    var topVn by remember { mutableStateOf<List<Podcast>>(emptyList()) }
    var groups by remember { mutableStateOf<Map<String, List<Podcast>>>(emptyMap()) }
    var byTopic by remember { mutableStateOf<Map<String, List<Podcast>>>(emptyMap()) }
    var mayLike by remember { mutableStateOf<List<Podcast>>(emptyList()) }
    LaunchedEffect(Unit) {
        launch { PodcastGroups.load(ctx) { k, l -> groups = groups + (k to l) } }
        topAu = try { Podcasts.chart("au") } catch (_: Exception) { emptyList() }
        topVn = try { Podcasts.chart("vn") } catch (_: Exception) { emptyList() }
        val subs0 = Podcasts.subscribed()
        if (subs0.isNotEmpty()) mayLike = try {
            Podcasts.searchIn(subs0.first().title.split(' ').take(2).joinToString(" "), "au", 20).filter { p -> subs0.none { it.feed == p.feed } }
        } catch (_: Exception) { emptyList() }
        val m = LinkedHashMap<String, List<Podcast>>()
        for ((en, vi, q) in topics) { m[t(en, vi)] = try { Podcasts.searchIn(q, "au") } catch (_: Exception) { emptyList() }; byTopic = LinkedHashMap(m) }
    }
    LaunchedEffect(PodcastNav.openQuery.value) {
        val q = PodcastNav.openQuery.value
        if (q.isNotBlank()) {
            PodcastNav.openQuery.value = ""
            busy = true
            val r = try { Podcasts.search(q) } catch (_: Exception) { emptyList() }
            results = r; busy = false; filter = "RESULTS"
            r.firstOrNull { it.title.contains("SBS", true) && it.title.contains("Viet", true) }?.let { open = it }
        }
    }
    LaunchedEffect(PodcastNav.openBook.value, groups["books"]) { val n = PodcastNav.openBook.value; val l = groups["books"]
        if (n >= 0 && !l.isNullOrEmpty()) { open = l[n.coerceAtMost(l.size - 1)]; PodcastNav.openBook.value = -1 } }
    LaunchedEffect(PodcastNav.openPodcast.value) { PodcastNav.openPodcast.value?.let { open = it; PodcastNav.openPodcast.value = null } }
    LaunchedEffect(open) {
        val p0 = open ?: return@LaunchedEffect
        if (p0.feed.isBlank()) { val r = try { Podcasts.resolve(p0) } catch (_: Exception) { p0 }; if (r.feed.isNotBlank()) { open = r; return@LaunchedEffect } }
        busy = true; eps = emptyList(); msg = ""
        if (p0.feed in Prefs.podNew.value) Prefs.podNew.value = Prefs.podNew.value.split('\n').filter { it.isNotBlank() && it != p0.feed }.joinToString("\n")
        eps = try { Podcasts.episodes(p0, com.tomstechsolutions.jukebox.data.Books.isBook(p0.feed)) } catch (_: Exception) { msg = t("Couldn't load this podcast.", "Không tải được podcast này."); emptyList() }
        busy = false
    }
    // 0.9.14: switching "Nghe Theo Thứ Tự" reloads the list in the new order
    val bookTick = com.tomstechsolutions.jukebox.data.Books.tick.intValue
    LaunchedEffect(bookTick) { val p0 = open; if (bookTick > 0 && p0 != null && p0.feed.isNotBlank()) {
        eps = try { Podcasts.episodes(p0, com.tomstechsolutions.jukebox.data.Books.isBook(p0.feed)) } catch (_: Exception) { eps } } }
    BackHandler(open != null) { open = null }
    BackHandler(selecting) { selecting = false; selected = emptyMap() }

    fun latest(p: Podcast, then: (Episode) -> Unit) { scope.launch { val l = try { Podcasts.episodes(p) } catch (_: Exception) { emptyList() }; l.firstOrNull()?.let(then) ?: run { msg = t("No episodes found.", "Không có tập nào.") } } }
    fun longPress(p: Podcast) { if (selecting) selected = if (key(p) in selected) selected - key(p) else selected + (key(p) to p) else menuFor = p }
    fun tap(p: Podcast) {
        if (!selecting && p.feed.startsWith("https://soundcloud.com/")) {   // Radio Chân Trời Mới with no RSS: open SoundCloud
            try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(p.feed)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
            return
        }
        if (selecting) longPress(p) else open = p
    }

    val collapse = remember { Collapse() }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        val p = open
        if (p != null) { ChannelPage(p, eps, busy, msg, th, onBack = { open = null }, onMenu = { menuFor = p }, onEpLong = { epMenu = it },
            onLatest = { if (com.tomstechsolutions.jukebox.data.Books.isBook(p.feed)) bookPlay(eps, bookResume(eps))
                else eps.firstOrNull()?.let { Core.playEpisode(it) } }); return@Column }

        if (selecting) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(th.accent.copy(alpha = 0.18f)).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(t("Selected: ", "Đã chọn: ") + selected.size, color = th.text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            Btn(t("Follow", "Theo Dõi"), th) { scope.launch { selected.values.forEach { val r = try { Podcasts.resolve(it) } catch (_: Exception) { it }; if (r.feed.isNotBlank() && Podcasts.subscribed().none { s -> s.feed == r.feed }) Podcasts.toggle(r) }; selecting = false; selected = emptyMap() } }
            Btn(t("Hide", "Ẩn"), th) { selected.values.forEach { PodStore.hide(it) }; selecting = false; selected = emptyMap() }
            Btn("⬇", th) { scope.launch { selected.values.forEach { val r = try { Podcasts.resolve(it) } catch (_: Exception) { it }; if (r.feed.isNotBlank() && !PodStore.autoDlOn(r)) PodStore.toggleAutoDl(ctx, r) }; selecting = false; selected = emptyMap() } }
            IconBtn(Gl.close, th.text) { selecting = false; selected = emptyMap() }
        } else BigTitle("Podcast", th, collapse.hidden)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SearchBox(query, t("Search podcasts", "Tìm podcast"), th) { query = it } }
            Box(Modifier.padding(start = 6.dp)) { ViewToggle(Prefs.podGrid.value, th) { Prefs.podGrid.value = it } }
        }
        if (query.length >= 2) Btn(t("Search", "Tìm") + " \"$query\"", th, Gl.search, primary = true) {
            busy = true; filter = "RESULTS"
            scope.launch { results = try { Podcasts.search(query) } catch (_: Exception) { msg = t("Can't search right now.", "Hiện chưa tìm được."); emptyList() }; busy = false }
        }
        // 0.9.18 (Tom 21/12): laid out like Radio – a row of chips, orange group bands "group · N kênh", one channel per row with ☆ and ▶
        val chips = listOf("HOME" to t("For You", "Tổng Hợp"), "FOLLOW" to "★ " + t("Following", "Đang Theo Dõi")) +
            PodcastGroups.list.map { g -> g.key to g.name } +
            listOf("TOPAU" to t("Top In Australia", "Top Úc"), "TOPVN" to t("Top In Vietnam", "Top Việt Nam")) +
            topics.map { (en, vi, _) -> "T:" + t(en, vi) to t(en, vi) }
        Box(Modifier.padding(bottom = 4.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                FilterButton((if (onlyNew) 1 else 0) + (if (sortAz) 1 else 0), th) { filterOpen = true }
                chips.forEach { (k, n) -> SubTab(n, filter == k, th) { filter = k } }
                if (results.isNotEmpty()) SubTab(t("Results", "Kết Quả"), filter == "RESULTS", th) { filter = "RESULTS" }
                Spacer(Modifier.width(24.dp))
            }
            Box(Modifier.align(Alignment.CenterEnd).width(28.dp).height(32.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, th.top))))
        }
        if (busy) Text(t("Searching…", "Đang tìm…"), color = th.muted)
        if (msg.isNotBlank()) Text(msg, color = th.muted, fontSize = 12.sp)
        val selKeys = selected.keys
        val newFeeds = Prefs.podNew.value.split('\n').filter { it.isNotBlank() }.toSet()
        fun shape(l: List<Podcast>): List<Podcast> = l.filter { !PodStore.hidden(it) && matches(if (filter == "RESULTS") "" else query, it.title, it.author) && (!onlyNew || it.feed in newFeeds) }
            .let { if (sortAz) it.sortedBy { p0 -> norm(p0.title) } else it }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).nestedScroll(collapseConnection(collapse))) {
            val grid = Prefs.podGrid.value
            val cols = if (grid) GridCells.Adaptive(if (maxWidth >= 600.dp) 120.dp else 100.dp) else GridCells.Adaptive(if (maxWidth >= 600.dp) 300.dp else maxWidth)
            LazyVerticalGrid(cols, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(if (grid) 10.dp else 0.dp)) {
                fun section(title: String, l0: List<Podcast>, more: String? = null, max: Int = Int.MAX_VALUE) {
                    val l = shape(l0); if (l.isEmpty()) return
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h_$title") { GroupBand(title, l.size, th, if (more != null && l.size > max) ({ filter = more }) else null, t("channels", "kênh")) }
                    items(l.take(max), key = { "$title|" + key(it) }) { c ->
                        ChannelItem(c, th, grid, key(c) in selKeys, c.feed in newFeeds, subs.any { it.feed == c.feed && c.feed.isNotBlank() },
                            onTap = { tap(c) }, onLong = { longPress(c) },
                            onFollow = { scope.launch { val r = try { Podcasts.resolve(c) } catch (_: Exception) { c }; if (r.feed.isNotBlank()) { val was = subs.any { it.feed == r.feed }; Podcasts.toggle(r)
                                Snack.show(if (was) t("Unfollowed", "Đã bỏ theo dõi") else t("Following", "Đã theo dõi")) { scope.launch { Podcasts.toggle(r) } } } } },
                            onPlay = { latest(c) { Core.playEpisode(it) } })
                    }
                }
                when {
                    filter == "RESULTS" -> section(t("Results", "Kết Quả"), results)
                    filter == "FOLLOW" -> {
                        if (subs.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(t("Search above or tap ☆ on a channel to follow it.", "Tìm ở trên hoặc bấm ☆ trên một kênh để theo dõi."), color = th.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
                        section(t("Following", "Đang Theo Dõi"), subs)
                    }
                    filter == "TOPAU" -> section(t("Top In Australia", "Top Úc"), topAu)
                    filter == "TOPVN" -> section(t("Top In Vietnam", "Top Việt Nam"), topVn)
                    filter.startsWith("T:") -> section(filter.removePrefix("T:"), byTopic[filter.removePrefix("T:")] ?: emptyList())
                    filter != "HOME" -> PodcastGroups.list.firstOrNull { it.key == filter }?.let { g -> section(g.name, groups[g.key] ?: emptyList()) }
                    else -> {
                        // Tổng Hợp: everything stacked downwards, no sideways rows
                        val resume = Core.resumeEpisodes().filter { e -> PodStore.pos(e.url) > 0 && !PodStore.played(e.url) && matches(query, e.title, e.podcast) }.take(5)
                        if (resume.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "h_resume") { GroupBand(t("In Progress", "Đang Nghe Dở"), resume.size, th, null, t("episodes", "tập")) }
                            items(resume, key = { "r_" + it.url }, span = { GridItemSpan(maxLineSpan) }) { e -> ResumeRow(e, th) { PodStore.setPlayed(e.url, true); tick++ } }
                        }
                        section(t("New Episodes", "Tập Mới"), subs.filter { it.feed in newFeeds })
                        section(t("Following", "Đang Theo Dõi"), subs, "FOLLOW", 6)
                        PodcastGroups.list.forEach { g -> section(g.name, groups[g.key] ?: emptyList(), g.key, 4) }
                        section(t("You Might Like", "Có Thể Tom Thích"), mayLike, null, 4)
                        section(t("Top In Australia", "Top Úc"), topAu, "TOPAU", 4)
                        section(t("Top In Vietnam", "Top Việt Nam"), topVn, "TOPVN", 4)
                        byTopic.forEach { (name, l) -> section(name, l, "T:$name", 4) }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(30.dp)) }
            }
        }
    }
    if (filterOpen) OneSheet(t("Filter & Sort", "Lọc & Sắp Xếp"), th, { filterOpen = false }) {
        SwitchRow(t("Only Channels With New Episodes", "Chỉ Kênh Có Tập Mới"), th, onlyNew) { onlyNew = it }
        SwitchRow(t("Sort A–Z", "Xếp Theo Tên A–Z"), th, sortAz) { sortAz = it }
        val hid = PodStore.hiddenList()
        if (hid.isNotEmpty()) {
            Text(t("Hidden Channels", "Kênh Đã Ẩn") + " (${hid.size})", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { hid.forEach { h -> Chip("↺ " + h.title, false, th) { PodStore.unhide(h.title); tick++ } } }
        }
    }

    // ---------- channel menu (long-press or ⋯) ----------
    menuFor?.let { mp ->
        val sub = subs.any { it.feed == mp.feed && mp.feed.isNotBlank() }
        MenuDialog(mp.title, th, { menuFor = null }, listOf(
            "▶  " + t("Play Latest Episode", "Phát Tập Mới Nhất") to { latest(mp) { Core.playEpisode(it) } },
            (if (sub) "★  " + t("Unfollow", "Bỏ Theo Dõi") else "☆  " + t("Follow", "Theo Dõi")) to { scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; if (r.feed.isNotBlank()) Podcasts.toggle(r) } },
            (if (PodStore.notifyOn(mp)) "🔔  " + t("New Episode Alerts: On", "Báo Tập Mới: Đang Bật") else "🔕  " + t("Alert Me About New Episodes", "Báo Tập Mới")) to { scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; if (r.feed.isNotBlank()) PodStore.toggleNotify(ctx, r) } },
            (if (PodStore.autoDlOn(mp)) "⬇  " + t("Auto Download (Wi-Fi): On", "Tải Tự Động (Wi-Fi): Đang Bật") else "⬇  " + t("Auto Download New Episodes (Wi-Fi)", "Tải Tự Động Tập Mới (Wi-Fi)")) to {
                scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; if (r.feed.isNotBlank()) PodStore.toggleAutoDl(ctx, r) } },
            (if (com.tomstechsolutions.jukebox.data.Books.isBook(mp.feed)) "📖  " + t("Play In Order (Audiobook): On", "Nghe Theo Thứ Tự (Sách Nói): Đang Bật")
                else "📖  " + t("Play In Order From Part 1 (Audiobook)", "Nghe Theo Thứ Tự Từ Phần 1 (Sách Nói)")) to {
                scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; if (r.feed.isNotBlank()) com.tomstechsolutions.jukebox.data.Books.toggle(r) } },
            "➕  " + t("Add Latest To Queue", "Thêm Vào Danh Sách Chờ") to { latest(mp) { Core.queueEpisode(it) } },
            (if (PodSave.autoSaveOn(mp)) "⏰  " + t("Auto-Save New Episodes: On", "Tự Lưu Tập Mới Vào Bản Thâu: Đang Bật") else "⏰  " + t("Auto-Save Each New Episode To Recordings", "Tự Lưu Tập Mới Mỗi Ngày Vào Bản Thâu Âm")) to {
                scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; if (r.feed.isNotBlank()) { val was = PodSave.autoSaveOn(r); PodSave.toggleAutoSave(ctx, r)
                    if (!was) latest(r) { e -> scope.launch { if (!PodSave.alreadySaved(e.url) && PodSave.saveWhole(ctx, e)) PodSave.markSaved(e.url) } } } } },
            "💾  " + t("Save Latest Episode To Recordings", "Lưu Tập Mới Nhất Vào Bản Thâu Âm") to { latest(mp) { e -> scope.launch { PodSave.saveWhole(ctx, e) } } },
            "📌  " + t("Pin To Home Screen", "Ghim Ra Màn Hình Chính") to { scope.launch { val r = try { Podcasts.resolve(mp) } catch (_: Exception) { mp }; pin(ctx, r) } },
            "⏩  " + t("Speed For This Channel", "Tốc Độ Riêng Cho Kênh") + " (${fmtSpeed(PodStore.speed(mp.title))})" to { speedFor = mp },
            "⏭  " + t("Skip The Intro", "Bỏ Qua Phần Đầu") + (PodStore.skip(mp.title).let { if (it > 0) " (${it}s)" else "" }) to { skipFor = mp },
            "ℹ  " + t("Channel Info", "Thông Tin Kênh") to { infoFor = mp },
            "📤  " + t("Share Channel", "Chia Sẻ Kênh") to { share(ctx, mp) },
            "🚫  " + t("Hide This Channel", "Ẩn Kênh Này") to { PodStore.hide(mp); if (open == mp) open = null },
            "☑  " + t("Select Several Channels", "Chọn Nhiều Kênh") to { selecting = true; selected = mapOf(key(mp) to mp) },
        ))
    }
    epMenu?.let { e ->
        val played = PodStore.played(e.url); val local = PodStore.localFile(ctx, e) != null; val pos = PodStore.pos(e.url)
        MenuDialog(e.title, th, { epMenu = null }, listOfNotNull(
            (if (pos > 0) "▶  " + t("Resume From ", "Nghe Tiếp Từ ") + fmtTime(pos) else "▶  " + t("Play", "Phát")) to { Core.playEpisode(e) },
            if (pos > 0) "⏮  " + t("Play From The Start", "Nghe Từ Đầu") to { Core.playEpisode(e, fromStart = true) } else null,
            (if (played) "○  " + t("Mark As Not Played", "Đánh Dấu Chưa Nghe") else "✓  " + t("Mark As Played", "Đánh Dấu Đã Nghe")) to { PodStore.setPlayed(e.url, !played); tick++ },
            if (local) "🗑  " + t("Delete Download", "Xoá Bản Tải") to { PodStore.localFile(ctx, e)?.delete(); tick++ }
            else "⬇  " + t("Download", "Tải Về") to { msg = t("Downloading…", "Đang tải…"); scope.launch { msg = if (PodStore.download(ctx, e)) t("Downloaded.", "Đã tải xong.") else t("Download failed.", "Tải không được."); tick++ } },
            "💾  " + t("Save Whole Episode To Recordings", "Lưu Cả Tập Vào Bản Thâu Âm") to { scope.launch { PodSave.saveWhole(ctx, e) } },
            "➕  " + t("Add To Queue", "Thêm Vào Danh Sách Chờ") to { Core.queueEpisode(e) },
        ))
    }
    speedFor?.let { sp ->
        MenuDialog(t("Speed: ", "Tốc độ: ") + sp.title, th, { speedFor = null }, listOf(0.8f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f).map { v ->
            ((if (PodStore.speed(sp.title) == v) "● " else "○ ") + fmtSpeed(v)) to { PodStore.setSpeed(sp.title, v); if (Core.kind.value == "podcast" && Core.artist.value == sp.title) Core.controller?.setPlaybackSpeed(v) } })
    }
    skipFor?.let { sp ->
        MenuDialog(t("Skip the first…", "Bỏ qua phần đầu…"), th, { skipFor = null }, listOf(0, 10, 15, 30, 45, 60, 90, 120).map { v ->
            ((if (PodStore.skip(sp.title) == v) "● " else "○ ") + if (v == 0) t("Don't skip", "Không bỏ qua") else t("$v seconds", "$v giây")) to { PodStore.setSkip(sp.title, v) } })
    }
    infoFor?.let { ip ->
        var info by remember(ip) { mutableStateOf(Podcasts.info[ip.feed]) }
        LaunchedEffect(ip) { if (info == null) { val r = try { Podcasts.resolve(ip) } catch (_: Exception) { ip }; try { Podcasts.episodes(r) } catch (_: Exception) { }; info = Podcasts.info[r.feed] } }
        Dialog(onDismissRequest = { infoFor = null }) {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(if (th.light) Color.White else Color(0xFF16242E)).padding(18.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) { Cover(ip.image, 0, 72.dp, th, 12.dp); Spacer(Modifier.width(12.dp))
                    Column { Text(ip.title, color = th.text, fontSize = 17.sp, fontWeight = FontWeight.Bold); Text(ip.author, color = th.muted, fontSize = 13.sp) } }
                Spacer(Modifier.height(10.dp))
                val i = info
                if (i == null) Text(t("Loading…", "Đang tải…"), color = th.muted)
                else {
                    Text(t("Episodes: ", "Số tập: ") + i.count + (if (i.language.isNotBlank()) "  ·  " + t("Language: ", "Ngôn ngữ: ") + i.language else ""), color = th.accent, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(i.description.ifBlank { t("No description.", "Không có mô tả.") }, color = th.text, fontSize = 14.sp)
                    if (i.link.isNotBlank()) Text(i.link, color = th.accent, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp).clickable {
                        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(i.link))) } catch (_: Exception) { } })
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) { Btn(t("Close", "Đóng"), th) { infoFor = null } }
            }
        }
    }
}

private fun fmtSpeed(v: Float) = (if (v == v.toInt().toFloat()) "${v.toInt()}" else "$v").replace(".0", "") + "x"

/** Trang một kênh: ← luôn ở góc trái, ⋯ góc phải, nút Phát Mới Nhất và Theo Dõi cỡ vừa ở dưới phần đầu. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelPage(p: Podcast, eps: List<Episode>, busy: Boolean, msg: String, th: JTheme, onBack: () -> Unit, onMenu: () -> Unit, onEpLong: (Episode) -> Unit, onLatest: () -> Unit) {
    val ctx = LocalContext.current
    val list = rememberLazyListState()
    @Suppress("UNUSED_VARIABLE") val k = Prefs.podcasts.state.value + Prefs.podPlayed.state.value
    val sub = Podcasts.subscribed().any { it.feed == p.feed }
    val collapsed = list.firstVisibleItemIndex > 0
    @Suppress("UNUSED_VARIABLE") val bt = com.tomstechsolutions.jukebox.data.Books.tick.intValue
    val book = com.tomstechsolutions.jukebox.data.Books.isBook(p.feed)
    Column {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Gl.back, th.text, pad = 12.dp) { onBack() }
            Text(p.title, color = th.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (collapsed) IconBtn(if (sub) Gl.starFull else Gl.star, if (sub) th.accent else th.muted) { Podcasts.toggle(p) }
            IconBtn(Gl.more, th.text) { onMenu() }
        }
        LazyColumn(state = list, verticalArrangement = Rows) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    Cover(p.image, 0, 96.dp, th, 16.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, color = th.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (p.author.isNotBlank()) Text(p.author, color = th.muted, fontSize = 13.sp, maxLines = 1)
                        val total = Podcasts.info[p.feed]?.count ?: eps.size
                        if (eps.isNotEmpty()) Text(if (book) t("Audiobook · ${eps.size} parts, part 1 first", "Sách nói · ${eps.size} phần, phần 1 nằm đầu")
                            else t("$total episodes", "$total tập") + if (total > eps.size) t(" (newest ${eps.size} shown)", " (hiện ${eps.size} tập mới nhất)") else "", color = th.muted, fontSize = 12.sp)
                    }
                }
                FlowRow {
                    if (book) { val r = bookResume(eps); Btn("▶ " + (if (r <= 0 && PodStore.pos(eps.getOrNull(0)?.url ?: "") <= 0) t("Start From Part 1", "Nghe Từ Phần 1")
                        else t("Continue Part ${r + 1}", "Nghe Tiếp Phần ${r + 1}")), th, primary = true) { onLatest() } }
                    else Btn("▶ " + t("Play Latest", "Phát Mới Nhất"), th, primary = true) { onLatest() }
                    Btn(if (sub) "★ " + t("Following", "Đang Theo Dõi") else "☆ " + t("Follow", "Theo Dõi"), th) { Podcasts.toggle(p) }
                }
                val newest = Podcasts.info[p.feed]?.newest ?: 0L
                if (!busy && newest > 0 && System.currentTimeMillis() - newest > 60L * 24 * 3600_000) Text(
                    t("This channel stopped publishing – last episode ", "Kênh này đã ngưng cập nhật – tập mới nhất ngày ") +
                        java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(newest)),
                    color = Color(0xFFFFB74D), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                if (busy) Text(t("Loading episodes…", "Đang tải các tập…"), color = th.muted)
                if (msg.isNotBlank()) Text(msg, color = th.muted, fontSize = 12.sp)
            }
            itemsIndexed(eps) { idx, e ->
                val played = PodStore.played(e.url); val local = PodStore.localFile(ctx, e) != null; val pos = PodStore.pos(e.url)
                val info = listOfNotNull(if (book) t("Part ${idx + 1}/${eps.size}", "Phần ${idx + 1}/${eps.size}") else null, e.date.ifBlank { null }, if (e.durationS > 0) fmtTime(e.durationS * 1000) else null,
                    if (pos > 0) "⏸ " + fmtTime(pos) else null, if (local) "⬇" else null, if (played) "✓" else null).joinToString(" · ")
                Row2((if (played) "✓ " else "") + e.title, info, th, selected = Core.uri.value == e.url, leading = { Cover(e.image, 0, 48.dp, th) },
                    trailing = { IconBtn(Gl.play, th.text, 22.dp) { if (book) bookPlay(eps, idx) else Core.playEpisode(e) } }, onLong = { onEpLong(e) }) { if (book) bookPlay(eps, idx) else Core.playEpisode(e) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun MenuDialog(title: String, th: JTheme, onDismiss: () -> Unit, items: List<Pair<String, () -> Any?>>) {
    val hp = haptic()
    // 0.9.17 One UI: menus pop up from the bottom, "Huỷ" at the bottom
    OneSheet(title, th, onDismiss, cancel = t("Cancel", "Huỷ"), done = null) {
        items.forEach { (label, action) ->
            val (icon, text) = menuIcon(label)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { hp(); onDismiss(); action() }.padding(horizontal = 6.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { androidx.compose.material3.Icon(icon, null, Modifier.size(22.dp), tint = th.text); Spacer(Modifier.width(14.dp)) }
                Text(text, color = th.text, fontSize = 16.sp)
            }
        }
    }
}

private fun pin(ctx: android.content.Context, p: Podcast) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) return
    val i = Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("open_podcast", p.feed).putExtra("open_podcast_title", p.title).putExtra("open_podcast_image", p.image)
    val sc = ShortcutInfoCompat.Builder(ctx, "pod_" + p.feed.hashCode()).setShortLabel(p.title.take(24).ifBlank { "Podcast" }).setLongLabel(p.title.take(60).ifBlank { "Podcast" })
        .setIcon(IconCompat.createWithResource(ctx, R.mipmap.ic_launcher)).setIntent(i).build()
    try { ShortcutManagerCompat.requestPinShortcut(ctx, sc, null) } catch (_: Exception) { }
}

private fun share(ctx: android.content.Context, p: Podcast) {
    val link = if (p.id.isNotBlank()) "https://podcasts.apple.com/podcast/id${p.id}" else p.feed
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${p.title}\n$link")
    try { ctx.startActivity(Intent.createChooser(i, t("Share Channel", "Chia Sẻ Kênh")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
}

@Composable
private fun GroupTitle(s: String, th: JTheme) = Text(s, color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))

/** 0.9.14 Sách Nói: plays part [idx] and puts the following parts in the queue so the book plays on by itself. */
fun bookPlay(eps: List<Episode>, idx: Int) { val e = eps.getOrNull(idx) ?: return; Core.playEpisode(e, next = eps.drop(idx + 1)) }
/** Where to carry on: the first part not finished (part 1 for a new book). */
fun bookResume(eps: List<Episode>): Int = eps.indexOfFirst { !PodStore.played(it.url) }.let { if (it < 0) 0 else it }

/** 0.9.17: menu words that started with an emoji get a thin One UI icon instead. */
private fun menuIcon(label: String): Pair<androidx.compose.ui.graphics.vector.ImageVector?, String> {
    val I = androidx.compose.material.icons.Icons.Rounded
    val map = listOf("🔔" to I.NotificationsActive, "🔕" to I.NotificationsNone, "📖" to I.MenuBook, "➕" to I.PlaylistAdd, "💾" to I.Save, "📌" to I.PushPin,
        "📤" to I.Share, "🚫" to I.Block, "🗑" to I.Delete, "⬇" to I.Download, "✓" to I.Check, "★" to I.Star, "☆" to I.StarBorder, "♥" to I.Favorite, "▶" to I.PlayArrow, "✂" to I.ContentCut, "⏭" to I.SkipNext)
    val t0 = label.trimStart()
    for ((e, ic) in map) if (t0.startsWith(e)) return ic to t0.removePrefix(e).trimStart()
    return null to label
}

/** 0.9.18: one channel like a station row – cover, name, a small line, ☆ follow, ▶ newest episode. Grid: a cover tile with the name under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelItem(p: Podcast, th: JTheme, grid: Boolean, sel: Boolean, isNew: Boolean, following: Boolean,
                        onTap: () -> Unit, onLong: () -> Unit, onFollow: () -> Unit, onPlay: () -> Unit) {
    if (grid) {
        Column(Modifier.clip(RoundedCornerShape(14.dp)).border(if (sel) 3.dp else 0.dp, if (sel) th.accent else Color.Transparent, RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onTap, onLongClick = onLong).padding(4.dp)) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
                Cover(p.image, 0, maxWidth, th, 14.dp)
                if (isNew) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(10.dp).clip(RoundedCornerShape(5.dp)).background(SKY))
            }
            Text(p.title, color = th.text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
        }
        return
    }
    val sub = listOfNotNull(p.author.ifBlank { null }, if (isNew) t("new episode", "có tập mới") else null,
        if (PodStore.notifyOn(p)) t("alerts on", "báo tập mới") else null, if (PodStore.autoDlOn(p)) t("auto download", "tự tải") else null).joinToString(" · ")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (sel) th.accent.copy(alpha = 0.18f) else Color.Transparent)
        .combinedClickable(onClick = onTap, onLongClick = onLong).padding(horizontal = 6.dp, vertical = RowSize.pad()), verticalAlignment = Alignment.CenterVertically) {
        Cover(p.image, 0, RowSize.cover(), th)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(p.title, color = th.text, fontSize = RowSize.title(), lineHeight = (RowSize.title().value + 4).sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            if (sub.isNotBlank()) Text(sub, color = if (isNew) SKY else th.muted, fontSize = RowSize.sub(), lineHeight = (RowSize.sub().value + 4).sp, maxLines = 2)
        }
        IconBtn(if (following) Gl.starFull else Gl.star, if (following) th.accent else th.muted, 20.dp, pad = 6.dp) { onFollow() }
        IconBtn(Gl.play, th.text, 24.dp, pad = 6.dp) { onPlay() }
    }
}

/** Đang Nghe Dở: how far, "còn 16 phút", swipe left = played. */
@Composable
private fun ResumeRow(e: Episode, th: JTheme, onPlayed: () -> Unit) {
    val pos = PodStore.pos(e.url); val total = e.durationS * 1000
    SwipeRow(t("Played", "Đã Nghe"), onRight = null, onLeft = onPlayed) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { Core.playEpisode(e) }.padding(horizontal = 6.dp, vertical = RowSize.pad()), verticalAlignment = Alignment.CenterVertically) {
            Cover(e.image, 0, RowSize.cover(), th)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(e.title, color = th.text, fontSize = RowSize.title(), lineHeight = (RowSize.title().value + 4).sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(e.podcast, color = th.muted, fontSize = RowSize.sub(), maxLines = 1, modifier = Modifier.basicMarquee())
                if (total > 0) Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(th.muted.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth((pos.toFloat() / total).coerceIn(0f, 1f)).height(3.dp).background(th.accent)) }
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 6.dp)) {
                if (total > pos) Text(t("${(total - pos) / 60000} min left", "còn ${(total - pos) / 60000}'"), color = th.muted, fontSize = 11.sp, maxLines = 1, softWrap = false)
                IconBtn(Gl.play, th.text, 22.dp, pad = 4.dp) { Core.playEpisode(e) }
            }
        }
    }
}
