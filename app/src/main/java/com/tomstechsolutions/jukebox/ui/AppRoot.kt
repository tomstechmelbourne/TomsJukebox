package com.tomstechsolutions.jukebox.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.delay
import kotlin.math.exp
import kotlin.math.min

@Composable
fun JukeboxApp(act: MainActivity) {
    val th = Themes.current()
    val scheme = if (th.light) lightColorScheme(primary = th.accent, background = th.top, surface = th.card, onSurface = th.text)
    else darkColorScheme(primary = th.accent, background = th.top, surface = Color(0xFF16242E), onSurface = th.text)
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * Prefs.textScale.state.value)) {
        MaterialTheme(colorScheme = scheme) {
            androidx.compose.material3.ProvideTextStyle(androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = AppFonts.body())) { AppBody(act, th) }
        }
    }
}

@Composable
private fun AppBody(act: MainActivity, th: JTheme) {
    var splash by remember { mutableStateOf(Prefs.splashOn.value && !act.skipSplash) }
    var driving by remember { mutableStateOf(false) }
    BackHandler(act.openNow.value) { act.openNow.value = false }
    BackHandler(driving) { driving = false }

    BoxWithConstraints(Modifier.fillMaxSize().background(th.bg)) {
        val wide = maxWidth >= 600.dp
        val art = Core.art.value
        val frost = th.key == "lk:oneui_frost"   // 0.9.18 One UI Kính Mờ Theo Ảnh Bìa: the cover, blurred, behind everything
        if ((frost || Prefs.blurBg.value && th.key == "lk:oneui") && art != null) {
            val m = if (Build.VERSION.SDK_INT >= 31) Modifier.fillMaxSize().blur(if (frost) 48.dp else 60.dp) else Modifier.fillMaxSize()
            Image(art.asImageBitmap(), null, m, contentScale = ContentScale.Crop, alpha = if (Build.VERSION.SDK_INT >= 31) (if (frost) 0.9f else 0.3f) else (if (frost) 0.35f else 0.12f))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (frost) listOf(Color.Black.copy(alpha = 0.30f), Color.Black.copy(alpha = 0.62f))
                else listOf(th.top.copy(alpha = 0.6f), th.bottom.copy(alpha = 0.94f)))))
        }
        val cover = isCoverScreen()
        val split = foldSplit(maxWidth)
        val hsplit = foldSplitH(maxWidth, maxHeight)
        // 0.9.12: is Now Playing already on screen beside the lists? (then no second mini player anywhere)
        if (!(wide || hsplit != null)) DragQueue.target = null
        NowPane.visible.value = !(Prefs.foldTabletop.value && Fold.tabletop()) && (wide && (split != null || hsplit == null) || hsplit != null)
        if (Prefs.foldTabletop.value && Fold.tabletop()) {
            // Flex Mode: half-folded on a table
            val fi = Fold.info.value
            TabletopScreen(th, if (fi.has) fi.top else with(LocalDensity.current) { (maxHeight / 2).roundToPx() }, if (fi.has) fi.bottom else with(LocalDensity.current) { (maxHeight / 2).roundToPx() })
        } else if (hsplit != null) {
            // 0.9.12 Z Fold unfolded and held upright (3:4): the fold runs across, so Now Playing on top, the lists below it
            val (topH, gapH) = hsplit
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(topH).onGloballyPositioned { DragQueue.target = it.boundsInRoot() }.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
                    NowPlayingScreen(act, th, embedded = true, onClose = {}, onDriving = { driving = true }, landscapeLayout = true)
                }
                Spacer(Modifier.height(gapH))
                Column(Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))) {
                    Header(act, th, compact = true)
                    Box(Modifier.weight(1f)) { Tabs(act, th) }
                    BottomNav(act, th)
                }
            }
        } else if (wide && split != null) {
            // Z Fold unfolded: Now Playing ends at the fold, the lists start after it
            val inL = with(LocalDensity.current) { WindowInsets.safeDrawing.getLeft(this, androidx.compose.ui.unit.LayoutDirection.Ltr).toDp() }
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Box(Modifier.width((split.first - inL).coerceAtLeast(200.dp)).fillMaxHeight().onGloballyPositioned { DragQueue.target = it.boundsInRoot() }) { NowPlayingScreen(act, th, embedded = true, onClose = {}, onDriving = { driving = true }) }
                Spacer(Modifier.width(split.second))
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Header(act, th)
                    Box(Modifier.weight(1f)) { Tabs(act, th) }
                    BottomNav(act, th)
                }
            }
        } else if (wide) {
            // landscape / DeX / unfolded: Now Playing on the left, lists on the right
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Box(Modifier.weight(0.5f).fillMaxHeight().onGloballyPositioned { DragQueue.target = it.boundsInRoot() }) { NowPlayingScreen(act, th, embedded = true, onClose = {}, onDriving = { driving = true }) }
                Column(Modifier.weight(0.5f).fillMaxHeight()) {
                    Header(act, th)
                    Box(Modifier.weight(1f)) { Tabs(act, th) }
                    BottomNav(act, th)
                }
            }
        } else if (cover && Prefs.coverCompact.value) {
            // Z Fold cover screen: smaller header, the slim player bar, more room for the lists
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Header(act, th, compact = true)
                Box(Modifier.weight(1f)) { Tabs(act, th) }
                SamsungBar(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), onLong = { act.showSleep.value = true }) { act.openNow.value = true }   // 0.9.17 (#500)
                BottomNav(act, th)
            }
        } else {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Header(act, th)
                Box(Modifier.weight(1f)) { Tabs(act, th) }
                SamsungBar(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), onLong = { act.showSleep.value = true }) { act.openNow.value = true }   // 0.9.17 (#500): one bar, Samsung style
                BottomNav(act, th)
            }
        }
        if (Prefs.edgeOn.value && Prefs.edgeScreen.value && Prefs.edgeWhere.value != "pill") EdgeLight(Modifier.fillMaxSize(), screenCorner())
        EdgeTryOverlay()
        if (act.confirmDelete.value.isNotEmpty()) {
            val n = act.confirmDelete.value.size
            androidx.compose.material3.AlertDialog(onDismissRequest = { act.confirmDelete.value = emptyList() },
                title = { Text(t("Delete From Phone?", "Xoá khỏi máy?")) },
                text = { Text(t("$n song(s) will be deleted permanently.", "$n bài sẽ bị xoá hẳn khỏi điện thoại.")) },
                confirmButton = { androidx.compose.material3.TextButton(onClick = { val l = act.confirmDelete.value; act.confirmDelete.value = emptyList(); act.doDelete(l) }) { Text(t("Delete", "Xoá"), color = Color(0xFFE53935)) } },
                dismissButton = { androidx.compose.material3.TextButton(onClick = { act.confirmDelete.value = emptyList() }) { Text(t("Cancel", "Huỷ")) } })
        }

        // 0.9.18: the bar grows into Now Playing (One UI): grows up from the bottom with a soft spring, shrinks back down; a back swipe shrinks it as you pull
        var backP by remember { mutableStateOf(0f) }
        androidx.activity.compose.PredictiveBackHandler(act.openNow.value && !NowPane.visible.value) { ev ->
            try { ev.collect { backP = it.progress }; act.openNow.value = false } catch (e: kotlinx.coroutines.CancellationException) { backP = 0f; throw e }
            backP = 0f
        }
        AnimatedVisibility(act.openNow.value && !NowPane.visible.value,
            enter = scaleIn(androidx.compose.animation.core.spring(0.82f, 380f), initialScale = 0.86f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)) +
                slideInVertically(androidx.compose.animation.core.spring(0.85f, 380f)) { it / 4 } + fadeIn(androidx.compose.animation.core.tween(180)),
            exit = scaleOut(androidx.compose.animation.core.tween(220), targetScale = 0.88f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)) +
                slideOutVertically(androidx.compose.animation.core.tween(240)) { it / 3 } + fadeOut(androidx.compose.animation.core.tween(200))) {
            Box(Modifier.fillMaxSize().graphicsLayer { val sc = 1f - 0.1f * backP; scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                shape = RoundedCornerShape((28f * backP).dp); clip = backP > 0f }) {
                NowPlayingScreen(act, th, embedded = false, onClose = { act.openNow.value = false }, onDriving = { driving = true })
            }
        }
        AnimatedVisibility(driving, enter = fadeIn(), exit = fadeOut()) { DrivingScreen(th) { driving = false } }
        if (act.showSleep.value) SleepDialog(th) { act.showSleep.value = false }
        if (act.picker.value.isNotBlank()) StylePicker(act.picker.value, th) { act.picker.value = "" }
        if (act.coverEditor.value) CoverEdgeEditor(th) { act.coverEditor.value = false }
        if (act.soundPath.value) SoundPathDialog(th) { act.soundPath.value = false }
        QrDialog(th)
        if (act.facePickerTest.value) AodFacePicker(th) { act.facePickerTest.value = false }
        DragOverlay()
        if (act.losslessCheck.value.isNotBlank()) LosslessCheckScreen(th, act.losslessCheck.value) { act.losslessCheck.value = "" }
        X97Host(act, th)
        if (act.fullViz.value) FullViz { act.fullViz.value = false }
        if (act.previewSplash.intValue >= 0) AnimatedSplash(act.previewSplash.intValue) { act.previewSplash.intValue = -1 }
        // Màn Hình Chờ Khi Sạc: on the charger, lying sideways or half-folded on the table
        val ctx = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(Unit) { while (true) { Charging.check(ctx); delay(5000) } }
        val landscape = maxWidth > maxHeight
        if (Prefs.standbyOn.value && (Charging.on.value || act.forceStandby.value) && !Charging.dismissed.value && (landscape && maxHeight < 500.dp || Fold.tabletop() || act.forceStandby.value) && !driving)
            StandbyScreen(th, onClose = { Charging.dismissed.value = true; act.forceStandby.value = false }) { act.showSleep.value = true }
        if (MoonSunOpen.open.value) MoonSunScreen(th) { MoonSunOpen.open.value = false }   // 0.9.18 Trăng & Mặt Trời
        SnackHost(th)
        LaunchedEffect(LyricsOpen.ask.value) { if (LyricsOpen.ask.value > 0) { act.openNow.value = true; act.showLyrics.value = true } }
        LaunchedEffect(SleepOpen.ask.value) { if (SleepOpen.ask.value > 0) act.showSleep.value = true }
        if (splash) AnimatedSplash(Prefs.splashStyle.value) { splash = false }
    }
}

@Composable
private fun Tabs(act: MainActivity, th: JTheme) {
    PageSwitch(act.tab.intValue) { tab ->
        when (tab) {
            0 -> LibraryScreen(act, th)
            1 -> RadioScreen(act, th)
            2 -> PodcastScreen(th)
            3 -> EqScreen(act, th)
            else -> MoreScreen(act, th)
        }
    }
}

@Composable
fun Header(act: MainActivity, th: JTheme, compact: Boolean = false) {
    // 0.9.17 One UI: no logo or slogan on the pages (they stay on the opening screen and in About); the page name shows small once the big title scrolls away
    LaunchedEffect(act.tab.intValue) { TopTitle.hidden.value = false }
    Row(Modifier.fillMaxWidth().height(if (compact) 40.dp else 46.dp).padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val names = listOf(t("Library", "Thư Viện"), "Radio", "Podcast", t("Sound", "Chỉnh Âm"), t("More", "Thêm"))
        Box(Modifier.weight(1f)) {
            // 0.9.18: always laid out, only faded (an AnimatedVisibility could be caught half-measured and cut)
            val a by androidx.compose.animation.core.animateFloatAsState(if (TopTitle.hidden.value) 1f else 0f, label = "toptitle")
            if (a > 0.01f) Text(names.getOrElse(act.tab.intValue) { "" }, color = th.text, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.graphicsLayer { alpha = a })
        }
        val unread = Messages.unread()
        Box {
            IconBtn(Gl.chat, th.muted) { act.tab.intValue = 4 }
            if (unread > 0) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).widthIn(min = 18.dp).height(18.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFE53935)).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center) { Text(if (unread > 99) "99+" else "$unread", color = Color.White, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false,
                    style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false))) }
        }
        IconBtn(Gl.timer, if (Core.sleepMode.value != "NONE") th.accent else th.muted) { act.showSleep.value = true }
    }
}

@Composable
fun Splash() {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NAVY, NAVY_D))), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            JukeLogo(120.dp, always = true)
            Spacer(Modifier.height(16.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = SKY)) { append("TOM'S ") }
                withStyle(SpanStyle(color = ORANGE)) { append("JUKEBOX") }
            }, fontSize = 32.sp, fontWeight = FontWeight.Black)
            Text("Focus On One Thing And Do It Well", color = SPLASH_TEXT, fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            Text(t("Music · Radio · Podcasts · Lyrics · Recording", "Nhạc · Radio · Podcast · Lời Bài Hát · Thâu Âm"), color = SPLASH_TEXT.copy(alpha = 0.8f), fontSize = 13.sp)
            Spacer(Modifier.height(40.dp))
            Text("One of Tom's Technology Solutions Products", color = ORANGE, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}


/** 0.9.12: true while Now Playing sits beside / above the lists (Fold unfolded, landscape, DeX). */
object NowPane { val visible = androidx.compose.runtime.mutableStateOf(false) }
