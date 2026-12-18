package com.tomstechsolutions.jukebox.playback

import android.content.Context
import android.net.ConnectivityManager
import com.tomstechsolutions.jukebox.App

/** 0.9.16 (Tom's Car #465): radio data counted per day ("MB hôm nay"), and whether the phone is on mobile data. */
object DataUse {
    private fun sp() = App.ctx.getSharedPreferences("data_use", Context.MODE_PRIVATE)
    private fun today() = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date())
    @Volatile private var pending = 0L
    @Volatile private var lastSave = 0L
    fun add(n: Long) {
        pending += n
        val now = System.currentTimeMillis()
        if (now - lastSave > 15_000) save()
    }
    @Synchronized private fun save() {
        lastSave = System.currentTimeMillis()
        val d = today(); val p = sp()
        val base = if (p.getString("day", "") == d) p.getLong("bytes", 0L) else 0L
        p.edit().putString("day", d).putLong("bytes", base + pending).apply(); pending = 0L
    }
    fun mbToday(): Double { val p = sp(); val base = if (p.getString("day", "") == today()) p.getLong("bytes", 0L) else 0L; return (base + pending) / 1_048_576.0 }
    fun metered(): Boolean = try { (App.ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered } catch (_: Exception) { false }
}
