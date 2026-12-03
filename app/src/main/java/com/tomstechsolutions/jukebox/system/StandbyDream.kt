package com.tomstechsolutions.jukebox.system

import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.ui.StandbyScreen
import com.tomstechsolutions.jukebox.ui.Themes
import com.tomstechsolutions.jukebox.ui.ViewOwner

/** Android screen saver (Settings › Display › Screen saver): Tom's Jukebox standby with the big clock and buttons. */
class StandbyDream : DreamService() {
    private var owner: ViewOwner? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true; isFullscreen = true; isScreenBright = true
        Core.connect(applicationContext)
        val o = ViewOwner(); o.start(); owner = o
        setContentView(ComposeView(this).apply { o.attach(this); setContent { StandbyScreen(Themes.now(), onClose = null) { } } })
    }

    override fun onDetachedFromWindow() {
        owner?.stop(); owner = null
        super.onDetachedFromWindow()
    }
}
