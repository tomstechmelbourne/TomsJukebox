package com.tomstechsolutions.jukebox.system

import android.app.KeyguardManager
import android.content.res.Configuration
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import com.tomstechsolutions.jukebox.Prefs
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import com.tomstechsolutions.jukebox.ui.EdgeLight
import com.tomstechsolutions.jukebox.ui.Pill
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Optional Tom's Jukebox lock screen: big clock, the pill at the bottom like One UI, edge lighting around the screen. */
class LockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        Core.connect(applicationContext)
        setContent {
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var drag by remember { mutableFloatStateOf(0f) }
            var expanded by remember { mutableStateOf(intent?.getBooleanExtra("expanded", false) == true) }
            LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
            LaunchedEffect(Core.playing.value) { if (!Core.playing.value) { delay(15_000); if (!Core.playing.value) finish() } }
            androidx.activity.compose.BackHandler(expanded) { expanded = false }
            Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(expanded) {
                detectVerticalDragGestures(onDragEnd = { if (expanded) { if (drag > 120) expanded = false } else if (drag < -200) unlock(); drag = 0f }) { _, dy -> drag += dy }
            }) {
                val bg = Prefs.lockBg.value
                if (bg == "moon") com.tomstechsolutions.jukebox.ui.AodWeb("k:1", Modifier.fillMaxSize())        // 0.9.18 Trăng 3D
                else if (bg == "sky") com.tomstechsolutions.jukebox.ui.MoonSunWeb("mode=sky&clock=0", Modifier.fillMaxSize())   // 0.9.18 Bầu Trời Thật
                else if (bg == "face") com.tomstechsolutions.jukebox.ui.AodWeb(com.tomstechsolutions.jukebox.ui.AodFaces.current().let { if (it == "classic") "b:0" else it }, Modifier.fillMaxSize())
                else if (bg == "nativity") com.tomstechsolutions.jukebox.ui.NativityBackground(Modifier.fillMaxSize())
                else Core.art.value?.let { a ->
                    Image(a.asImageBitmap(), null, Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(50.dp) else Modifier),
                        contentScale = ContentScale.Crop, alpha = 0.35f)
                }
                // 0.9.13 (demo tab G, Samsung Music style): clock, then the small Now Bar fixed at the bottom; tap it for the big card
                val land = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                androidx.compose.animation.AnimatedVisibility(!expanded, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(if (land) 8.dp else 60.dp))
                        if (bg == "face" || bg == "moon") Spacer(Modifier.height(1.dp))
                        else if (!land) {
                            Text(SimpleDateFormat("HH", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Light, lineHeight = 80.sp)
                            Text(SimpleDateFormat("mm", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Light, lineHeight = 80.sp)
                        } else Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light)
                        if (bg != "face") Text(SimpleDateFormat(t("EEEE, d MMMM", "EEEE, 'ngày' d 'tháng' M"), if (t("en", "vi") == "vi") Locale("vi") else Locale.ENGLISH).format(Date(now)),
                            color = Color(0xFFDDDDDD), fontSize = 18.sp)
                        Spacer(Modifier.weight(1f))
                        Text(t("Swipe up to unlock", "Vuốt lên để mở khoá"), color = Color(0xFFBBBBBB), fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                        com.tomstechsolutions.jukebox.ui.LockNowBar(Modifier.padding(horizontal = 48.dp).graphicsLayer { alpha = Prefs.lockAlpha.value.coerceIn(0.2f, 1f) }) { expanded = true }
                        Spacer(Modifier.height(if (land) 4.dp else 18.dp))
                    }
                }
                androidx.compose.animation.AnimatedVisibility(expanded, enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(expandFrom = Alignment.Bottom),
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Bottom)) {
                    com.tomstechsolutions.jukebox.ui.LockBigCard(now) { expanded = false }
                }
                EdgeLight(Modifier.fillMaxSize(), com.tomstechsolutions.jukebox.ui.screenCorner())
            }
        }
    }

    private fun unlock() {
        val km = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        if (Build.VERSION.SDK_INT >= 26) km.requestDismissKeyguard(this, null)
        finish()
    }
}

