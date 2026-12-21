package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.delay

/**
 * 0.9.17: pieces made like Samsung One UI (Tom chose all of them, 19/12):
 * big page titles that shrink when the list scrolls, pop-up sheets from the bottom with "Huỷ | Xong" at the bottom,
 * a small note at the bottom with "Hoàn tác", One UI switches and sliders (in Components.kt).
 */

/** The page title shown small in the top bar once the big title has scrolled away. */
object TopTitle {
    val hidden = mutableStateOf(false)
}

/** Big One UI page title (Thư Viện, Radio, …). It disappears while the list scrolls down and the small title shows in the top bar. */
@Composable
fun BigTitle(text: String, th: JTheme, hidden: Boolean, trailing: @Composable () -> Unit = {}) {
    LaunchedEffect(hidden) { TopTitle.hidden.value = hidden }
    AnimatedVisibility(!hidden) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(text, color = th.text, fontSize = 32.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.weight(1f, fill = false).wrapContentHeight(unbounded = true))   // 0.9.18: room for the Vietnamese marks on top (Â)
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** Pop-up sheet from the bottom (One UI): rounded top, title, content, buttons at the bottom where the thumb is. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneSheet(title: String, th: JTheme, onDismiss: () -> Unit, cancel: String? = null, done: String? = t("Done", "Xong"), onDone: () -> Unit = onDismiss,
             scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val st = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = st, containerColor = dialogSurface(th), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(36.dp, 4.dp).clip(CircleShape).background(th.muted.copy(alpha = 0.5f))) }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            if (title.isNotBlank()) Text(title, color = th.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Column(Modifier.weight(1f, fill = false).heightIn(max = 620.dp).then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)) { content() }
            if (cancel != null || done != null) Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cancel != null) SheetBtn(cancel, th, Modifier.weight(1f), onDismiss)
                if (cancel != null && done != null) Box(Modifier.width(1.dp).height(20.dp).background(th.muted.copy(alpha = 0.35f)))
                if (done != null) SheetBtn(done, th, Modifier.weight(1f), onDone, accent = true)
            }
        }
    }
}

@Composable
private fun SheetBtn(text: String, th: JTheme, modifier: Modifier, onClick: () -> Unit, accent: Boolean = false) {
    val hp = haptic()
    Box(modifier.clip(RoundedCornerShape(20.dp)).clickable { hp(); onClick() }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (accent) th.accent else th.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Small note at the bottom (One UI snackbar) with an optional "Hoàn tác". */
object Snack {
    val text = mutableStateOf("")
    val undo = mutableStateOf<(() -> Unit)?>(null)
    val stamp = mutableStateOf(0L)
    fun show(s: String, onUndo: (() -> Unit)? = null) { text.value = s; undo.value = onUndo; stamp.value = System.nanoTime() }
}

@Composable
fun BoxScope.SnackHost(th: JTheme) {
    val s = Snack.text.value
    LaunchedEffect(Snack.stamp.value) { if (s.isNotBlank()) { delay(if (Snack.undo.value != null) 5000 else 2600); Snack.text.value = "" } }
    AnimatedVisibility(s.isNotBlank(), Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically { it / 2 } + fadeIn(), exit = slideOutVertically { it / 2 } + fadeOut()) {
        Row(Modifier.widthIn(max = 520.dp).shadow(8.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)).background(Color(0xFF2C2C2E)).padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(Snack.text.value, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f, fill = false).padding(vertical = 14.dp), maxLines = 2)
            val u = Snack.undo.value
            if (u != null) Text(t("Undo", "Hoàn Tác"), color = ORANGE, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { u(); Snack.text.value = "" }.padding(horizontal = 12.dp, vertical = 12.dp))
            else Spacer(Modifier.width(10.dp))
        }
    }
}

/** One UI round tick: empty ring, or filled accent circle with a white tick. */
@Composable
fun OneCheck(on: Boolean, th: JTheme) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(if (on) th.accent else Color.Transparent)
        .then(if (!on) Modifier.border(2.dp, th.muted.copy(alpha = 0.7f), CircleShape) else Modifier), contentAlignment = Alignment.Center) {
        if (on) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, null, Modifier.size(16.dp), tint = th.onAccent)
    }
}

data class SelAction(val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String, val run: () -> Unit)

/** Bottom bar of actions while several things are chosen (Samsung My Files / Samsung Music). */
@Composable
fun SelectBar(th: JTheme, actions: List<SelAction>, more: List<Pair<String, () -> Unit>> = emptyList()) {
    val hp = haptic()
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(24.dp)).background(th.card).padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        actions.forEach { a ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { hp(); a.run() }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.Icon(a.icon, a.label, Modifier.size(24.dp), tint = th.text)
                Text(a.label, color = th.text, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
        }
        if (more.isNotEmpty()) Box(Modifier.weight(1f)) {
            var open by androidx.compose.runtime.remember { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { hp(); open = true }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.MoreVert, null, Modifier.size(24.dp), tint = th.text)
                Text(t("More", "Thêm"), color = th.text, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            androidx.compose.material3.DropdownMenu(open, { open = false }) {
                more.forEach { (n, f) -> androidx.compose.material3.DropdownMenuItem({ Text(n) }, { open = false; f() }) }
            }
        }
    }
}

/** "Thêm vào danh sách" for the chosen songs: a sheet with the playlists and a new one. */
object PlPick { val uris = mutableStateOf<List<String>>(emptyList()) }

@Composable
fun PlaylistPickSheet(th: JTheme, onDone: () -> Unit) {
    val uris = PlPick.uris.value
    if (uris.isEmpty()) return
    val pls = com.tomstechsolutions.jukebox.data.Playlists
    fun close() { PlPick.uris.value = emptyList() }
    OneSheet(t("Add To Playlist", "Thêm Vào Danh Sách"), th, { close() }, cancel = t("Cancel", "Huỷ"), done = null) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
            var n = 1; while (pls.all().containsKey(t("Playlist ", "Danh Sách ") + n)) n++
            val name = t("Playlist ", "Danh Sách ") + n; pls.add(name, uris); close(); onDone(); Snack.show(t("Added to ", "Đã thêm vào ") + name)
        }.padding(horizontal = 6.dp, vertical = 14.dp)) { Text("＋ " + t("New Playlist", "Danh Sách Mới"), color = th.accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        pls.all().keys.forEach { name ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { pls.add(name, uris); close(); onDone(); Snack.show(t("Added to ", "Đã thêm vào ") + name) }
                .padding(horizontal = 6.dp, vertical = 14.dp)) { Text(name, color = th.text, fontSize = 16.sp) }
        }
    }
}
