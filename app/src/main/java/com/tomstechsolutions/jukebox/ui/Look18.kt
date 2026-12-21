package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t

/**
 * 0.9.18 Giao Diện (Tom 21/12): only the four One UI looks, each with a small preview of the page and the bar.
 * Màu Thanh Nhạc and Kiểu Sóng Nhạc open a sheet with a live bar on top that changes the moment a choice is touched (Tom's Car #524).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookPage(th: JTheme) {
    Text(t("One choice changes everything: the player bar, Now Playing, the lock screen, buttons, switches and tabs.",
        "Chọn một lần là đổi hết: thanh phát nhạc, Đang Phát, màn hình khoá, nút bấm, công tắc và các tab."), color = th.muted, fontSize = 12.5.sp, lineHeight = 17.sp)
    Spacer(Modifier.height(8.dp))
    // four equal columns side by side (phone and Fold8 alike), names may take up to three lines
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Looks.list.forEach { lk ->
            val tm = Looks.theme(lk.theme) ?: th
            val on = Prefs.look.value == lk.id
            Column(Modifier.weight(1f).widthIn(max = 150.dp).clip(RoundedCornerShape(18.dp)).clickable { Looks.apply(lk.id) }.padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                LookThumb(tm, lk.id == "lk:oneui_frost", on, th)
                Spacer(Modifier.height(6.dp))
                Text(lk.name.removePrefix("One UI "), color = if (on) th.accent else th.text, fontSize = 12.sp, lineHeight = 16.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    var sheet by remember { mutableStateOf("") }
    Card(th) {
        PickRow(t("Music Bar Colour", "Màu Thanh Nhạc"), BarTint.name(Prefs.barTint.value), th) { sheet = "tint" }
        PickRow(t("Music Wave Style", "Kiểu Sóng Nhạc"), WaveKinds.name(Prefs.waveKind.value), th) { sheet = "wave" }
    }
    if (sheet == "tint") OneSheet(t("Music Bar Colour", "Màu Thanh Nhạc"), th, { sheet = "" }) {
        LiveBar(th)
        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BarTint.list.forEach { b ->
                val on = Prefs.barTint.value == b.key
                Column(Modifier.width(72.dp).clip(RoundedCornerShape(14.dp)).clickable { Prefs.barTint.value = b.key }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(46.dp).clip(CircleShape)
                        .background(if (b.key == "cover") Brush.sweepGradient(listOf(Color(0xFFFF8A65), Color(0xFFFFD54F), Color(0xFF4DD0E1), Color(0xFF9575CD), Color(0xFFFF8A65)))
                            else Brush.verticalGradient(listOf(b.top, b.bot)))
                        .border(if (on) 3.dp else 1.dp, if (on) th.accent else th.muted.copy(alpha = 0.4f), CircleShape), contentAlignment = Alignment.Center) {
                        if (on) Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), tint = if (b.light) Color(0xFF14202C) else Color.White)
                    }
                    Text(t(b.en, b.vi), color = th.text, fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    if (sheet == "wave") OneSheet(t("Music Wave Style", "Kiểu Sóng Nhạc"), th, { sheet = "" }) {
        LiveBar(th)
        Column(Modifier.padding(top = 10.dp)) {
            WaveKinds.list.forEach { (k, n) ->
                val on = Prefs.waveKind.value == k
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(th.card)
                    .border(if (on) 2.dp else 0.dp, if (on) th.accent else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { Prefs.waveKind.value = k }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(n.first, n.second), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (on) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = th.accent)
                    }
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C1F26)).padding(horizontal = 8.dp)) {
                        SamsungProgress(SamsungColours.accent(), Modifier, 26.dp, kind = k, preview = true)
                    }
                }
            }
        }
    }
}

/** The live bar on top of the sheets: the real bar, drawn with the choice being looked at. */
@Composable
private fun LiveBar(th: JTheme) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (th.light) Color(0xFFE4E7EC) else Color(0xFF0D0F12)).padding(10.dp)) {
        SamsungBar(Modifier, preview = true) {}
    }
}

@Composable
private fun PickRow(title: String, value: String, th: JTheme, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = th.text, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
            Text(value, color = th.accent, fontSize = 12.5.sp, lineHeight = 16.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = th.muted)
    }
}

/** A little phone: background, two cards, the bar at the bottom in the look's own colours. */
@Composable
private fun LookThumb(tm: JTheme, frost: Boolean, on: Boolean, th: JTheme) {
    Box(Modifier.fillMaxWidth().aspectRatio(0.56f).clip(RoundedCornerShape(16.dp))
        .background(if (frost) Brush.linearGradient(listOf(Color(0xFF6A3D6E), Color(0xFF2B4A6E), Color(0xFF1A2232))) else tm.bg)
        .border(if (on) 3.dp else 1.dp, if (on) th.accent else th.muted.copy(alpha = 0.35f), RoundedCornerShape(16.dp))) {
        Column(Modifier.padding(7.dp)) {
            Box(Modifier.fillMaxWidth(0.6f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(tm.text.copy(alpha = 0.85f)))
            Spacer(Modifier.height(6.dp))
            repeat(2) {
                Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(7.dp)).background(tm.card)) {
                    Box(Modifier.align(Alignment.CenterStart).padding(start = 5.dp).size(9.dp).clip(CircleShape).background(tm.accent))
                }
                Spacer(Modifier.height(5.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth().height(22.dp).clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(if (tm.light) Color.White else Color(0xFF3A3F48), if (tm.light) Color(0xFFDCE2EA) else Color(0xFF1A1C21))))) {
            Box(Modifier.align(Alignment.Center).size(12.dp).clip(CircleShape).background(if (tm.light) Color(0xFF1F64D8) else Color.White))
        }
        if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(th.accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, null, Modifier.size(13.dp), tint = th.onAccent)
        }
    }
}
