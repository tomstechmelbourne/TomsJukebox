package com.tomstechsolutions.jukebox.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Messages
import com.tomstechsolutions.jukebox.t
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.playback.Core
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    val audioAllowed = mutableStateOf(false)
    val showSleep = mutableStateOf(false)
    val showLyrics = mutableStateOf(false)
    val openNow = mutableStateOf(false)
    val tab = mutableIntStateOf(0)
    val openRecordings = mutableStateOf(false)
    val picker = mutableStateOf("")                 // trang chọn kiểu đang mở
    val fullViz = mutableStateOf(false)
    val forceStandby = mutableStateOf(false)        // emulator test / long-press shortcut
    val facePickerTest = mutableStateOf(false)      // emulator test: open the clock face picker
    val coverEditor = mutableStateOf(false)
    val soundPath = mutableStateOf(false)           // Hi-Res: "Đường Đi Của Âm Thanh"
    val losslessCheck = mutableStateOf("")          // Hi-Res: uri being checked with the spectrum         // the cover-screen edge editor
    val previewSplash = mutableIntStateOf(-1)
    var skipSplash = false
    val confirmDelete = mutableStateOf<List<String>>(emptyList())   // Android 9 and older: our own "are you sure"
    private var pendingDelete: List<String> = emptyList()

    private val deleteLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == RESULT_OK) {
            if (Build.VERSION.SDK_INT == 29) doDelete(pendingDelete, true) else afterDelete(pendingDelete)
        }
    }

    fun hideSongs(uris: List<String>) {
        Prefs.hide(uris); Library.refilter(); Core.removeUris(uris.toSet())
        Messages.add(t("${uris.size} song(s) hidden from the library.", "Đã bỏ ${uris.size} bài khỏi thư viện (file vẫn còn trong máy)."))
    }

    /** Xoá Khỏi Máy: Android 11+ shows its own "Allow Tom's Jukebox to delete…?" box. */
    fun deleteSongs(uris: List<String>) {
        if (uris.isEmpty()) return
        pendingDelete = uris
        val media = uris.filter { it.startsWith("content://media") }.map { android.net.Uri.parse(it) }
        if (Build.VERSION.SDK_INT >= 30 && media.isNotEmpty()) {
            try {
                val pi = android.provider.MediaStore.createDeleteRequest(contentResolver, media)
                deleteLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build())
                // documents added with "+ Thêm Bài Hát…" are removed here too
                uris.filter { !it.startsWith("content://media") }.forEach { deleteDoc(it) }
                return
            } catch (_: Exception) { }
        }
        confirmDelete.value = uris
    }

    fun doDelete(uris: List<String>, again: Boolean = false) {
        val done = mutableListOf<String>()
        for (u in uris) {
            try {
                if (u.startsWith("content://media")) {
                    if (contentResolver.delete(android.net.Uri.parse(u), null, null) > 0) done += u
                } else if (deleteDoc(u)) done += u
            } catch (e: SecurityException) {
                if (!again && Build.VERSION.SDK_INT >= 29 && e is android.app.RecoverableSecurityException) {
                    pendingDelete = uris
                    deleteLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
                    return
                }
            } catch (_: Exception) { }
        }
        afterDelete(done)
    }

    private fun deleteDoc(u: String): Boolean = try { android.provider.DocumentsContract.deleteDocument(contentResolver, android.net.Uri.parse(u)) } catch (_: Exception) { false }

    private fun afterDelete(uris: List<String>) {
        if (uris.isEmpty()) return
        Prefs.removeFav(uris); Core.removeUris(uris.toSet()); Library.forget(uris)
        val docs = uris.filter { !it.startsWith("content://media") }.map { "doc:$it" }.toSet()
        if (docs.isNotEmpty()) Prefs.folders.value = Prefs.folders.value.split('\n').filter { it !in docs }.joinToString("\n")
        Messages.add(t("Deleted ${uris.size} song(s) from the phone.", "Đã xoá ${uris.size} bài khỏi máy."))
    }

    val audioPerm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    private val askPerms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        audioAllowed.value = hasAudio()
        if (audioAllowed.value) lifecycleScope.launch { Library.scan(this@MainActivity) }
        if (res[Manifest.permission.RECORD_AUDIO] == true) Core.service?.refreshViz()
    }

    fun hasAudio() = ContextCompat.checkSelfPermission(this, audioPerm) == PackageManager.PERMISSION_GRANTED

    fun askAudio() {
        val list = mutableListOf(audioPerm)
        if (Build.VERSION.SDK_INT >= 33) list += Manifest.permission.POST_NOTIFICATIONS
        askPerms.launch(list.toTypedArray())
    }

    fun ask(vararg perms: String) = askPerms.launch(arrayOf(*perms))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Core.connect(applicationContext)
        Migrate0912.run(this)
        Migrate0913.run()
        Migrate0917.run()
        if (savedInstanceState == null) tab.intValue = orderOf(Prefs.navOrder.value, listOf(0, 1, 2, 3)).first()   // 0.9.13: first tab in Tom's order
        try { Looks.checkSeason() } catch (_: Exception) { }
        Fold.start(this)
        AppShortcuts.update(this)
        try { Angelus.schedule(this) } catch (_: Exception) { }
        try { com.tomstechsolutions.jukebox.playback.VnHours.schedule(this) } catch (_: Exception) { }
        if (intent?.getBooleanExtra("open_now", false) == true) { skipSplash = true; openNow.value = true }
        intent?.let { openFrom(it) }
        audioAllowed.value = hasAudio()
        if (!audioAllowed.value) askAudio()
        else if (!Library.loaded.value) lifecycleScope.launch { Library.scan(this@MainActivity) }
        highRefresh()
        setContent { JukeboxApp(this) }
    }

    /** 0.9.18: ask for the screen's fastest mode (120 Hz on Samsung) at the same size; Samsung's adaptive screen still drops it when nothing moves. */
    private fun highRefresh() {
        try {
            val d = if (android.os.Build.VERSION.SDK_INT >= 30) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
            val cur = d?.mode ?: return
            val best = d.supportedModes.filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }.maxByOrNull { it.refreshRate } ?: return
            if (best.refreshRate > cur.refreshRate + 1f) window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
        } catch (_: Exception) { }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("open_now", false)) openNow.value = true
        intent.getStringExtra("open_tab")?.let { tab.intValue = it.toIntOrNull() ?: tab.intValue }
        openFrom(intent)
    }

    /** Pinned podcast shortcut, "new episode" alert, or a widget page button. */
    private fun openFrom(i: android.content.Intent) {
        if (i.hasExtra("ui_dump")) { showSleep.value = false; MoreNav.group.value = null; MoonSunOpen.open.value = false }   // emulator test: start every screen clean
        i.getStringExtra("more_group")?.let { MoreNav.group.value = it.takeIf { it.isNotBlank() && it != "none" }; tab.intValue = 4; openNow.value = false }
        i.getStringExtra("open_podcast")?.takeIf { it.isNotBlank() }?.let { feed ->
            PodcastNav.openPodcast.value = com.tomstechsolutions.jukebox.data.Podcast(i.getStringExtra("open_podcast_title") ?: "", "", feed, i.getStringExtra("open_podcast_image") ?: "")
            tab.intValue = 2; openNow.value = false
        }
        i.getStringExtra("open_tab")?.toIntOrNull()?.let { tab.intValue = it; openNow.value = false }
        i.getIntExtra("open_book", -1).takeIf { it >= 0 }?.let { PodcastNav.openBook.value = it; tab.intValue = 2; openNow.value = false }   // emulator test
        if (i.getBooleanExtra("open_sleep", false)) showSleep.value = true
        if (i.getBooleanExtra("open_moonsun", false)) { openNow.value = false; MoonSunOpen.open.value = true }   // 0.9.18 emulator test
        i.getStringExtra("bar_tint")?.let { Prefs.barTint.value = it }                                       // 0.9.18 emulator test
        // used by the emulator test to look at the new pages
        i.getIntExtra("apply_pack", -1).takeIf { it in Motifs.list.indices }?.let { Motifs.applyPack(it) }
        i.getIntExtra("set_viz", -1).takeIf { it in VizStyles.names.indices }?.let { Prefs.viz.value = it; Prefs.vizAuto.value = false }
        i.getStringExtra("apply_look")?.let { Looks.apply(it) }
        if (i.hasExtra("force_cover")) Fold.forceCover.value = i.getBooleanExtra("force_cover", false)
        if (i.hasExtra("force_tabletop")) Fold.forceTabletop.value = i.getBooleanExtra("force_tabletop", false)
        if (i.hasExtra("force_standby")) { forceStandby.value = i.getBooleanExtra("force_standby", false); Charging.dismissed.value = false }
        if (i.getBooleanExtra("cover_editor", false)) coverEditor.value = true
        if (i.getBooleanExtra("sound_path", false)) soundPath.value = true
        i.getStringExtra("sc_action")?.let { AppShortcuts.handle(this, it) }
        i.getStringExtra("standby_face")?.let { Prefs.standbyFace.value = it; Prefs.standbyFaceSeason.value = false }
        i.getStringExtra("play_station")?.let { n -> com.tomstechsolutions.jukebox.data.Stations.all.firstOrNull { it.name == n }?.let { st -> Core.whenReady(this) { Core.radioList = com.tomstechsolutions.jukebox.data.Stations.all; Core.playStation(st) } } }
        // 0.9.12 emulator playback test: play a local test stream / file as radio, song or podcast; toggle play/pause
        i.getStringExtra("test_play_url")?.let { url -> val kind = i.getStringExtra("test_kind") ?: "track"
            Core.whenReady(this) {
                when (kind) {
                    "radio" -> Core.playStation(com.tomstechsolutions.jukebox.data.Station("Test Radio", "", "AU", "VIC", "talk", url = url))
                    "podcast" -> Core.playEpisode(com.tomstechsolutions.jukebox.data.Episode("Test Episode", url, "", 240, "Test Podcast", "", ""), fromStart = true)
                    else -> Core.controller?.let { c -> Core.station.value = null; c.setMediaItem(Core.item(com.tomstechsolutions.jukebox.playback.QItem(url, "Test Song", "Test Artist", "Test Album", "track", 0))); c.prepare(); c.play() }
                }
            } }
        if (i.hasExtra("face_picker")) facePickerTest.value = i.getBooleanExtra("face_picker", false)
        // 0.9.13 emulator test: open the Tom's Jukebox lock screen (small bar or big card), set the knob effect, row size
        if (i.hasExtra("open_lock")) startActivity(android.content.Intent(this, com.tomstechsolutions.jukebox.system.LockActivity::class.java).putExtra("expanded", i.getBooleanExtra("open_lock", false)))
        if (i.hasExtra("knob_fx")) Prefs.knobFx.value = i.getIntExtra("knob_fx", 0)
        i.getStringExtra("row_size")?.let { Prefs.rowSize.value = it }
        i.getStringExtra("player_style")?.let { Prefs.playerStyle.value = it }
        if (i.getBooleanExtra("test_toggle", false)) Core.whenReady(this) { Core.toggle() }
        i.getStringExtra("radio_filter")?.let { RadioNav.filter.value = it; tab.intValue = 1 }
        i.getIntExtra("cover_edge", -1).takeIf { it in EdgeEffects.names.indices }?.let { Prefs.coverEdgeEffect.value = it; Prefs.coverEdgeWhen.value = "always" }
        i.getStringExtra("open_picker")?.takeIf { it in Pickers.cats }?.let { picker.value = it }
        if (i.getBooleanExtra("full_viz", false)) fullViz.value = true
        // 0.9.15 emulator tests: 3D cover, page change, 3D visualisations
        if (i.getBooleanExtra("radio_back", false)) com.tomstechsolutions.jukebox.playback.Core.radioBack(true)
        i.getStringExtra("ui_dump")?.let { n -> window.decorView.postDelayed({ UiDump.run(this, n) }, 2500) }   // 0.9.16 emulator text-overlap test
        i.getStringExtra("cover_style")?.let { Prefs.coverStyle.value = it }
        i.getStringExtra("page_fx")?.let { Prefs.pageFx.value = it }
        i.getIntExtra("set_viz3d", -1).takeIf { it in 0..2 }?.let { Prefs.viz.value = VizStyles.d3Start + it; Prefs.vizAuto.value = false }
        i.getIntExtra("preview_splash", -1).takeIf { it >= 0 }?.let { SplashFx.slowK = i.getIntExtra("splash_slow", 1).coerceIn(1, 20); previewSplash.intValue = it }
        i.getIntExtra("try_edge", -1).takeIf { it in EdgeEffects.names.indices }?.let { Prefs.edgeEffect.value = it; Prefs.edgeOn.value = true; EdgeShapes.trySince.floatValue = System.nanoTime() / 1e9f }
    }

    override fun onPause() {
        super.onPause()
        CoverEdgeOverlay.appInFront = false
        com.tomstechsolutions.jukebox.system.OtherEdgeOverlay.appInFront = false; com.tomstechsolutions.jukebox.system.OtherMusic.refresh()
    }

    override fun onResume() {
        super.onResume()
        CoverEdgeOverlay.appInFront = true; CoverEdgeOverlay.update(this)
        com.tomstechsolutions.jukebox.system.OtherEdgeOverlay.appInFront = true; com.tomstechsolutions.jukebox.system.OtherEdgeOverlay.hide()
        Anim.checkBattery(this)
        if (Prefs.deskLyrics.value) LyricsOverlay.update(this)
        val now = hasAudio()
        if (now && !audioAllowed.value) { audioAllowed.value = true; lifecycleScope.launch { Library.scan(this@MainActivity) } }
    }

    /** Keyboard shortcuts (Samsung DeX, Bluetooth keyboards, Chromebooks) – same letters as Winamp / the Windows version. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event)
        val ctrl = event.isCtrlPressed; val shift = event.isShiftPressed
        if (currentFocus is android.widget.EditText) return super.dispatchKeyEvent(event)
        val handled = when (event.keyCode) {
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_C -> { Core.toggle(); true }
            KeyEvent.KEYCODE_Z -> { Core.prev(); true }
            KeyEvent.KEYCODE_B -> { Core.next(); true }
            KeyEvent.KEYCODE_V -> { Core.stop(); true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { Core.seekBy(if (shift) 30_000 else 5_000); true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { Core.seekBy(if (shift) -30_000 else -5_000); true }
            KeyEvent.KEYCODE_DPAD_UP -> { Core.volumeUp(); true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { Core.volumeDown(); true }
            KeyEvent.KEYCODE_S -> { Core.toggleShuffle(); true }
            KeyEvent.KEYCODE_R -> { Core.cycleRepeat(); true }
            KeyEvent.KEYCODE_LEFT_BRACKET -> { Prefs.edgeSpeed.value = (Prefs.edgeSpeed.value - 1).coerceAtLeast(0); true }
            KeyEvent.KEYCODE_RIGHT_BRACKET -> { Prefs.edgeSpeed.value = (Prefs.edgeSpeed.value + 1).coerceAtMost(4); true }
            KeyEvent.KEYCODE_E -> { Prefs.edgeEffect.value = (Motifs.edgeStyle().first + 1) % EdgeEffects.names.size; true }
            KeyEvent.KEYCODE_T -> if (ctrl && shift) { showSleep.value = true; true } else false
            KeyEvent.KEYCODE_L -> { if (ctrl) tab.intValue = 0 else if (shift) tab.intValue = 0 else { openNow.value = true; showLyrics.value = !showLyrics.value }; true }
            KeyEvent.KEYCODE_G -> { Prefs.viz.value = (Prefs.viz.value + 1) % VizStyles.names.size; true }
            KeyEvent.KEYCODE_F -> { if (Core.uri.value.isNotBlank()) Prefs.toggleFav(Core.uri.value); true }
            KeyEvent.KEYCODE_1 -> { tab.intValue = 0; true }
            KeyEvent.KEYCODE_2 -> { tab.intValue = 1; true }
            KeyEvent.KEYCODE_3 -> { tab.intValue = 2; true }
            KeyEvent.KEYCODE_4 -> { tab.intValue = 3; true }
            KeyEvent.KEYCODE_5 -> { tab.intValue = 4; true }
            KeyEvent.KEYCODE_ESCAPE -> { if (openNow.value) { openNow.value = false; true } else false }
            else -> false
        }
        return handled || super.dispatchKeyEvent(event)
    }
}
