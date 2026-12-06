package com.tomstechsolutions.jukebox.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.tomstechsolutions.jukebox.App

/**
 * 0.9.14 Sách Nói: channels that read a whole book in parts. They list part 1 first, play on to the next part by
 * themselves and show "Phần 7/23". Channels of the "Sách Nói Trọn Bộ" group start this way; any channel can be switched
 * on or off from its ⋯ menu ("Nghe Theo Thứ Tự").
 */
object Books {
    private val sp get() = App.ctx.getSharedPreferences("books", Context.MODE_PRIVATE)
    val tick = mutableIntStateOf(0)
    fun isBook(feed: String): Boolean = feed.isNotBlank() && (sp.getBoolean("on:$feed", false) || (sp.getBoolean("auto:$feed", false) && !sp.getBoolean("off:$feed", false)))
    fun isBookName(podcast: String): Boolean = sp.getStringSet("names", emptySet())!!.contains(podcast)
    /** Channels of the audiobook group are books unless Tom switched one off. */
    fun markAuto(list: List<Podcast>) {
        val e = sp.edit(); val names = HashSet(sp.getStringSet("names", emptySet()) ?: emptySet())
        list.forEach { if (it.feed.isNotBlank()) { e.putBoolean("auto:${it.feed}", true); if (!sp.getBoolean("off:${it.feed}", false)) names += it.title } }
        e.putStringSet("names", names).apply()
    }
    fun toggle(p: Podcast) {
        val now = isBook(p.feed)
        val names = HashSet(sp.getStringSet("names", emptySet()) ?: emptySet()); if (now) names -= p.title else names += p.title
        sp.edit().putBoolean("on:${p.feed}", !now).putBoolean("off:${p.feed}", now).putStringSet("names", names).apply()
        tick.intValue++
    }
}
