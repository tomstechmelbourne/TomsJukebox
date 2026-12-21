package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.data.Podcasts
import com.tomstechsolutions.jukebox.data.Stations
import com.tomstechsolutions.jukebox.data.Track
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t

/** Thư Viện › Lọc: quality, sort order and row size (0.9.13). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibFilterDialog(th: JTheme, qual: String, onQual: (String) -> Unit, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, containerColor = dialogSurface(th),
        title = { Text(t("Filter & Sort", "Lọc & Sắp Xếp"), color = th.text, fontWeight = FontWeight.Bold) },
        text = { Column {
            Text(t("Quality", "Chất Lượng"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            FlowRow { listOf("all" to t("All", "Tất Cả"), "lossless" to "Lossless", "hires" to "Hi-Res").forEach { (k, n) -> Chip(n, qual == k, th) { onQual(k) } } }
            Text(t("Sort", "Sắp Xếp"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            FlowRow { listOf("name" to t("Name (A–Z)", "Tên (A–Z)"), "added" to t("Newly Added", "Mới Thêm"), "plays" to t("Most Played", "Nghe Nhiều"), "length" to t("Length", "Thời Lượng"))
                .forEach { (k, n) -> Chip(n, Prefs.libSort.value == k, th) { Prefs.libSort.value = k } } }
            Text(t("Row size", "Cỡ dòng"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            FlowRow { listOf("compact" to t("Compact", "Gọn"), "medium" to t("Medium", "Vừa"), "wide" to t("Roomy", "Rộng")).forEach { (k, n) -> Chip(n, Prefs.rowSize.value == k, th) { Prefs.rowSize.value = k } } }
        } },
        confirmButton = { TextButton(onClick = onClose) { Text(t("Done", "Xong"), color = th.accent) } })
}

/** "Nghe Tiếp": what you were in the middle of – the song, podcast episodes, the last station. One tap to carry on. */
@Composable
fun ListenAgainRow(act: MainActivity, th: JTheme) {
    data class Item(val title: String, val sub: String, val image: String, val albumId: Long, val kind: String, val play: () -> Unit)
    val items = buildList {
        if (Core.title.value.isNotBlank() && Core.kind.value == "track") add(Item(Core.title.value, t("Song", "Bài hát"), Core.uri.value, Library.byUri(Core.uri.value)?.albumId ?: 0, "track") { Core.toggle() })
        Core.resumeEpisodes().take(3).forEach { e ->
            val pos = com.tomstechsolutions.jukebox.data.PodStore.pos(e.url)
            if (pos > 0 && !com.tomstechsolutions.jukebox.data.PodStore.played(e.url))
                add(Item(e.title, t("Podcast · ", "Podcast · ") + fmtTime(pos), e.image, 0, "pod") { Core.playEpisode(e) }) }
        Prefs.radioRecent.value.split('\n').filter { it.isNotBlank() }.take(2).forEach { n ->
            Stations.all.firstOrNull { it.name == n }?.let { st -> add(Item(st.name, "Radio", "", 0, "radio") { Core.radioList = Stations.all; Core.playStation(st) }) } }
    }
    if (items.isEmpty()) return
    Text(t("Pick Up Where You Left Off", "Nghe Tiếp"), color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
        items(items) { it2 ->
            Row(Modifier.width(196.dp).clip(RoundedCornerShape(14.dp)).background(th.card).clickable { it2.play() }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (it2.kind == "radio") StationLogo(it2.title, 40.dp) else Cover(it2.image, it2.albumId, 40.dp, th, 10.dp)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(it2.title, color = th.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(it2.sub, color = th.muted, fontSize = 11.sp, maxLines = 1)
                }
                Text("▶", color = th.text, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 6.dp))
            }
        }
    }
}

/** Searching in Thư Viện also looks in Radio and Podcast (no accents needed). */
@Composable
fun AlsoIn(act: MainActivity, query: String, th: JTheme) {
    val st = Stations.all.filter { matches(query, it.name, it.search) }.take(3)
    val pods = Podcasts.subscribed().filter { matches(query, it.title, it.author) }.take(3)
    if (st.isEmpty() && pods.isEmpty()) return
    Column(Modifier.padding(bottom = 6.dp)) {
        if (st.isNotEmpty()) Text(t("In Radio", "Trong Radio"), color = th.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        st.forEach { s -> Row2(s.name, Stations.groupName(s.group).ifBlank { s.group }, th, leading = { StationLogo(s.name, 34.dp) },
            trailing = { Text("▶", color = th.text, fontSize = 16.sp, modifier = Modifier.padding(8.dp)) }) { Core.radioList = Stations.all; Core.playStation(s) } }
        if (pods.isNotEmpty()) Text(t("In Podcasts", "Trong Podcast"), color = th.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        pods.forEach { p -> Row2(p.title, p.author, th, leading = { Cover(p.image, 0, 34.dp, th) }) { PodcastNav.openPodcast.value = p; act.tab.intValue = 2 } }
    }
}

/** Songs as cover tiles (▦). */
@Composable
fun SongGrid(list: List<Track>, th: JTheme) {
    LazyVerticalGrid(GridCells.Adaptive(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(list, key = { _, it -> it.uri }) { i, tr ->
            Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable { Core.playTracks(list, i) }.padding(3.dp)) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) { Cover(tr.uri, tr.albumId, maxWidth, th, 12.dp) }
                Text(tr.title, color = if (tr.uri == Core.uri.value) th.accent else th.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(tr.artist, color = th.muted, fontSize = 11.sp, maxLines = 2)
            }
        }
    }
}

/** A round tile with the artist's initials (no artist photos are downloaded). */
@Composable
fun ArtistTile(name: String) {
    val hue = (name.hashCode() and 0xffff) % 360
    Box(Modifier.fillMaxSize().clip(CircleShape).background(Brush.linearGradient(listOf(Color.hsv(hue.toFloat(), 0.55f, 0.75f), Color.hsv(((hue + 60) % 360).toFloat(), 0.6f, 0.45f)))),
        contentAlignment = Alignment.Center) {
        Text(name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "♪" }, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
    }
}

/** Station logo: the real one when Radio Browser gave it, otherwise a round mark drawn from the name (0.9.13). */
@Composable
fun StationLogo(name: String, size: androidx.compose.ui.unit.Dp, live: Boolean = false) {
    val packed = remember(name) { StationLogos.packed(name) }   // 0.9.16: logos packed into the app at build time
    val logo = StationLogos.get(name)
    Box(Modifier.size(size)) {
        if (packed != null) androidx.compose.foundation.Image(packed, null, Modifier.fillMaxSize().clip(CircleShape).background(Color.White), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        else if (logo.isNotBlank()) Cover(logo, 0, size, Themes.list[0], size / 2)
        else {
            val hue = (name.hashCode() and 0xffff) % 360
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Brush.linearGradient(listOf(Color.hsv(hue.toFloat(), 0.65f, 0.75f), Color.hsv(((hue + 50) % 360).toFloat(), 0.7f, 0.42f)))),
                contentAlignment = Alignment.Center) {
                Text(com.tomstechsolutions.jukebox.playback.LockMedia.mark(name), color = Color.White, fontSize = (size.value * 0.3f).sp, fontWeight = FontWeight.Black, maxLines = 1)
            }
        }
        if (live) Box(Modifier.align(Alignment.BottomEnd).size(size * 0.28f).clip(CircleShape).background(Color(0xFF0F2A3B)).padding(2.dp).clip(CircleShape).background(Color(0xFFE53935)))
    }
}

/** Logos remembered from Radio Browser, by station name. */
object StationLogos {
    private fun sp() = com.tomstechsolutions.jukebox.App.ctx.getSharedPreferences("station_logos", android.content.Context.MODE_PRIVATE)
    fun get(name: String): String = try { sp().getString(name, "") ?: "" } catch (_: Exception) { "" }
    fun put(name: String, url: String) { if (url.startsWith("http")) try { sp().edit().putString(name, url).apply() } catch (_: Exception) { } }
    /** 0.9.16 (Tom's Car #487): assets/rlogos/<hash of the lower-case name>.png, fetched on GitHub at build time. */
    private val cache = HashMap<String, androidx.compose.ui.graphics.ImageBitmap?>()
    private val names: Set<String> by lazy { try { com.tomstechsolutions.jukebox.App.ctx.assets.list("rlogos")?.toSet() ?: emptySet() } catch (_: Exception) { emptySet() } }
    fun packed(name: String): androidx.compose.ui.graphics.ImageBitmap? = cache.getOrPut(name) {
        val h = Integer.toHexString(name.lowercase().trim().hashCode())
        val f = listOf("$h.webp", "$h.png").firstOrNull { it in names }   // 0.9.18: logos are packed as WebP (same sharpness, much lighter)
        if (f == null) null else try { com.tomstechsolutions.jukebox.App.ctx.assets.open("rlogos/$f").use { android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap() } } catch (_: Exception) { null }
    }
}
