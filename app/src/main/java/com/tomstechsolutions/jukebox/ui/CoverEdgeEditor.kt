package com.tomstechsolutions.jukebox.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t

/**
 * "Chỉnh Hiệu Ứng Màn Hình Ngoài": the Z Fold8 cover screen's edge light with a live preview,
 * common settings, the chosen effect's own settings, 3 "Kiểu Của Tom" slots, Khôi Phục Mặc Định, Hoàn Tác, Chép Sang Màn Hình Trong.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverEdgeEditor(th: JTheme, onClose: () -> Unit) {
    BackHandler { onClose() }
    var undo by remember { mutableStateOf(listOf<String>()) }
    var showAll by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    fun before() { undo = (undo + CoverEdge.save()).takeLast(20) }
    val e = Prefs.coverEdgeEffect.value
    Column(Modifier.fillMaxSize().background(th.bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Gl.back, th.text, pad = 12.dp) { onClose() }
            Text(t("Cover Screen Edge Lighting", "Viền Sáng Màn Hình Ngoài"), color = th.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            Text("↶", color = if (undo.isNotEmpty()) th.text else th.muted.copy(alpha = 0.4f), fontSize = 24.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp))
                .combinedClickableCompat { if (undo.isNotEmpty()) { CoverEdge.load(undo.last()); undo = undo.dropLast(1) } }.padding(horizontal = 12.dp, vertical = 6.dp))
        }
        // live preview: the cover screen is 10:16
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(120.dp).aspectRatio(10f / 16f).clip(RoundedCornerShape(18.dp)).background(Color(0xFF05080B))) {
                Core.art.value?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.25f) }
                CoverEdgeLight(Modifier.fillMaxSize(), 18.dp, force = true)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(EdgeEffects.name(e), color = th.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(t("Runs on the cover screen in the app and on the Jukebox lock screen" + (if (Prefs.coverEdgeOverlay.value) ", and over other apps." else "."),
                    "Chạy trên màn hình ngoài trong app và màn hình khoá Jukebox" + (if (Prefs.coverEdgeOverlay.value) ", và trên các app khác." else ".")), color = th.muted, fontSize = 12.sp)
                if (note.isNotBlank()) Text(note, color = th.accent, fontSize = 12.sp)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            SwitchRow(t("Edge Lighting On The Cover Screen", "Bật Viền Sáng Màn Hình Ngoài"), th, Prefs.coverEdgeOn.value) { Prefs.coverEdgeOn.value = it }
            SectionTitle(t("Effect", "Hiệu Ứng"), th)
            FlowRow {
                val list = if (showAll) EdgeEffects.names.indices.toList() else (CoverFx.FIRST until CoverFx.FIRST + CoverFx.names.size).toList() + (EdgeFx6.FIRST..EdgeFx6.LAST).toList()
                list.forEach { i -> Chip(EdgeEffects.name(i), e == i, th) { before(); Prefs.coverEdgeEffect.value = i } }
                Chip(if (showAll) t("Only Cover Effects", "Chỉ Kiểu Màn Hình Ngoài") else t("All Effects…", "Tất Cả Kiểu…"), false, th) { showAll = !showAll }
            }

            SectionTitle(t("Colour", "Màu"), th)
            FlowRow {
                listOf("cover" to t("From Cover", "Theo Ảnh Bìa"), "skin" to t("From Skin", "Theo Skin"), "rainbow" to t("Multicolour", "Nhiều Màu"), "custom" to t("My Colours", "Màu Tự Chọn"))
                    .forEach { (k, n) -> Chip(n, Prefs.coverEdgeColour.value == k, th) { before(); Prefs.coverEdgeColour.value = k } }
            }
            if (Prefs.coverEdgeColour.value == "custom") {
                listOf(Prefs.coverEdgeC1, Prefs.coverEdgeC2, Prefs.coverEdgeC3).forEachIndexed { i, p ->
                    Text(t("Colour ${i + 1}", "Màu ${i + 1}"), color = th.text, fontSize = 13.sp)
                    HuePicker(p.value, th) { before(); p.value = it }
                }
            }
            SectionTitle(t("Look", "Dáng Vẻ"), th)
            SliderRow(t("Thickness", "Độ Dày"), th, Prefs.coverEdgeThick.value, 1f..12f, label = "${Prefs.coverEdgeThick.value.toInt()}") { Prefs.coverEdgeThick.value = it }
            SliderRow(t("Brightness", "Độ Sáng"), th, Prefs.coverEdgeBright.value, 0.1f..1f, label = "${(Prefs.coverEdgeBright.value * 100).toInt()}%") { Prefs.coverEdgeBright.value = it }
            SliderRow(t("Opacity", "Độ Đậm"), th, Prefs.coverEdgeAlpha.value, 0.1f..1f, label = "${(Prefs.coverEdgeAlpha.value * 100).toInt()}%") { Prefs.coverEdgeAlpha.value = it }
            SliderRow(t("Glow", "Độ Toả Sáng"), th, Prefs.coverEdgeGlow.value, 0f..1f, label = "${(Prefs.coverEdgeGlow.value * 100).toInt()}%") { Prefs.coverEdgeGlow.value = it }
            SliderRow(t("Music Sensitivity", "Độ Nhạy Theo Nhạc"), th, Prefs.coverEdgeSens.value, 0.3f..2.5f, label = "${(Prefs.coverEdgeSens.value * 100).toInt()}%") { Prefs.coverEdgeSens.value = it }
            Text(t("Speed", "Tốc Độ"), color = th.text, fontSize = 14.sp)
            FlowRow { listOf(t("Very Slow", "Rất Chậm"), t("Slow", "Chậm"), t("Normal", "Vừa"), t("Fast", "Nhanh"), t("Very Fast", "Rất Nhanh"))
                .forEachIndexed { i, n -> Chip(n, Prefs.coverEdgeSpeed.value == i, th) { before(); Prefs.coverEdgeSpeed.value = i } } }
            Text(t("Sides", "Cạnh Chạy"), color = th.text, fontSize = 14.sp)
            FlowRow { listOf("all" to t("All Round", "Cả Viền"), "sides" to t("Left And Right", "Hai Bên Trái Phải"), "topbottom" to t("Top And Bottom", "Trên Và Dưới"))
                .forEach { (k, n) -> Chip(n, Prefs.coverEdgeSides.value == k, th) { before(); Prefs.coverEdgeSides.value = k } } }
            Text(t("When It Runs", "Khi Nào Chạy"), color = th.text, fontSize = 14.sp)
            FlowRow { listOf("playing" to t("While Playing", "Khi Đang Phát"), "always" to t("Always", "Luôn Luôn"), "change" to t("When The Song Changes", "Khi Đổi Bài"))
                .forEach { (k, n) -> Chip(n, Prefs.coverEdgeWhen.value == k, th) { before(); Prefs.coverEdgeWhen.value = k } } }
            SwitchRow(t("Battery Saver", "Tiết Kiệm Pin"), th, Prefs.coverEdgeSaver.value,
                t("Under 20% and not charging: only shows when the song changes.", "Pin dưới 20% và không sạc: chỉ chạy khi đổi bài.")) { Prefs.coverEdgeSaver.value = it }
            SwitchRow(t("Also Over Other Apps", "Chạy Cả Trên App Khác"), th, Prefs.coverEdgeOverlay.value,
                t("On the cover screen while music plays. Android asks once for \"Display over other apps\".", "Trên màn hình ngoài khi đang phát nhạc. Android hỏi quyền \"Hiển thị trên ứng dụng khác\" một lần.")) {
                Prefs.coverEdgeOverlay.value = it; CoverEdgeOverlay.update(com.tomstechsolutions.jukebox.App.ctx, ask = it)
            }

            val ps = CoverFx.params[e].orEmpty()
            if (ps.isNotEmpty()) {
                SectionTitle(t("This Effect's Own Settings", "Chỉnh Riêng Cho Kiểu Này"), th)
                ps.forEach { p ->
                    val v = CoverFx.param(e, p.key)
                    SliderRow(t(p.en, p.vi), th, v, p.min..p.max, steps = p.steps, label = if (p.max <= 1f && p.steps == 0 && p.min == 0f) "${(v * 100).toInt()}%" else if (p.max > 2f) "${v.toInt()}" else String.format("%.2f", v)) {
                        CoverFx.setParam(e, p.key, it) }
                }
                Row { Btn(t("Reset This Effect", "Đặt Lại Kiểu Này"), th) { before(); CoverFx.resetParams(e) } }
            }

            SectionTitle(t("Tom's Styles", "Kiểu Của Tom"), th)
            (0..2).forEach { i ->
                val has = CoverEdge.slot(i).value.isNotBlank()
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Style ${i + 1}", "Kiểu ${i + 1}") + if (has) "" else t(" (empty)", " (trống)"), color = th.text, modifier = Modifier.weight(1f))
                    Btn(t("Save", "Lưu"), th) { CoverEdge.slot(i).value = CoverEdge.save(); note = t("Saved to Style ${i + 1}.", "Đã lưu vào Kiểu ${i + 1}.") }
                    Spacer(Modifier.width(6.dp))
                    if (has) Btn(t("Use", "Dùng"), th, primary = true) { before(); CoverEdge.load(CoverEdge.slot(i).value); note = t("Style ${i + 1} is on.", "Đang dùng Kiểu ${i + 1}.") }
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow {
                Btn(t("Copy To The Inside Screen", "Chép Sang Màn Hình Trong"), th) { CoverEdge.copyInside(); note = t("The inside screen now uses this edge.", "Màn hình trong đã dùng viền này.") }
                Spacer(Modifier.width(6.dp))
                Btn(t("Restore Defaults", "Khôi Phục Mặc Định"), th) { before(); CoverEdge.resetAll(); note = t("Back to the defaults.", "Đã trở lại mặc định.") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Lifecycle for Compose views that live outside an Activity (overlay window, screen saver). */
class ViewOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ssr = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ssr.savedStateRegistry
    fun start() { ssr.performRestore(null as Bundle?); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
    fun attach(v: android.view.View) { v.setViewTreeLifecycleOwner(this); v.setViewTreeSavedStateRegistryOwner(this) }
}

/** The cover-screen edge over other apps: a see-through, untouchable window on top while music plays on the cover screen. */
object CoverEdgeOverlay {
    private var view: ComposeView? = null
    private var owner: ViewOwner? = null
    private val h = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private val tick = object : Runnable { override fun run() { refresh(); h.postDelayed(this, 1500) } }
    private var running = false

    fun update(ctx: Context, ask: Boolean = false) {
        app = ctx.applicationContext
        if (!Prefs.coverEdgeOverlay.value) { remove(); h.removeCallbacks(tick); running = false; return }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(app)) {
            if (ask) try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
            return
        }
        if (!running) { running = true; h.post(tick) }
    }

    /** Shown only when: folded (cover screen), playing, the app itself is not in front. */
    var appInFront = false
    private fun refresh() {
        val want = Prefs.coverEdgeOverlay.value && Prefs.coverEdgeOn.value && Core.playing.value && !appInFront && Fold.coverNow(app)
        if (want && view == null) add() else if (!want && view != null) remove()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun add() {
        try {
            val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            if (Build.VERSION.SDK_INT >= 31) lp.alpha = 0.8f   // Android 12+: untouchable overlays must be a little see-through
            val o = ViewOwner(); o.start()
            val v = ComposeView(app).apply { o.attach(this); setContent { CoverEdgeLight(Modifier.fillMaxSize(), screenCorner()) } }
            wm.addView(v, lp); view = v; owner = o
        } catch (_: Exception) { view = null }
    }

    private fun remove() {
        val v = view ?: return
        try { (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (_: Exception) { }
        owner?.stop(); view = null; owner = null
    }
}
