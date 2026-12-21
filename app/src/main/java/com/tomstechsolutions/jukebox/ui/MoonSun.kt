package com.tomstechsolutions.jukebox.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tomstechsolutions.jukebox.L
import com.tomstechsolutions.jukebox.t

/**
 * 0.9.18 (Tom 21/12): Trăng & Mặt Trời – the NASA moon and the NASA SDO sun, both turn with a finger, today's moon and sun for
 * Deanside (assets/aod/moonsun.html, built on Tom's Car moon.js). The same page with mode=sky is "Bầu Trời Thật" for the lock screen
 * and the standby screen: the sun by day, sunset colours, the moon and the southern stars at night.
 */
object MoonSunOpen { val open = mutableStateOf(false) }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MoonSunWeb(query: String, modifier: Modifier = Modifier, light: Boolean = false) {
    val q = query + "&lang=" + (if (L.vi.value) "vi" else "en") + (if (light) "&light=1" else "")
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
            setBackgroundColor(if (light) android.graphics.Color.rgb(244, 244, 246) else android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            val loader = androidx.webkit.WebViewAssetLoader.Builder().addPathHandler("/assets/", androidx.webkit.WebViewAssetLoader.AssetsPathHandler(ctx)).build()
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) = loader.shouldInterceptRequest(request.url)
            }
            isVerticalScrollBarEnabled = false; isHorizontalScrollBarEnabled = false
            loadUrl("https://appassets.androidplatform.net/assets/aod/moonsun.html?$q")
            tag = q
        }
    }, update = { w -> if (w.tag != q) { w.tag = q; w.loadUrl("https://appassets.androidplatform.net/assets/aod/moonsun.html?$q") } }, onRelease = { it.destroy() })
}

/** The full page, opened from Thêm › Màn Hình Khoá & Màn Hình Chờ › Trăng & Mặt Trời. */
@Composable
fun MoonSunScreen(th: JTheme, onClose: () -> Unit) {
    BackHandler { onClose() }
    Column(Modifier.fillMaxSize().background(if (th.light) Color(0xFFF4F4F6) else Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronLeft, t("Back", "Quay Lại"), Modifier.size(30.dp), tint = th.text)
            }
            Text(t("Moon & Sun", "Trăng & Mặt Trời"), color = th.text, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        }
        MoonSunWeb("mode=page", Modifier.fillMaxWidth().weight(1f), th.light)
    }
}

/** Small window into the page for the settings section. */
@Composable
fun MoonSunTeaser(th: JTheme) {
    Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(20.dp)).clickable { MoonSunOpen.open.value = true }) {
        MoonSunWeb("mode=sky&clock=0", Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().clickable { MoonSunOpen.open.value = true })
        Text(t("Open Moon & Sun", "Mở Trăng & Mặt Trời") + "  ›", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 6.dp))
    }
}
