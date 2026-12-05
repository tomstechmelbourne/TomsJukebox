package com.tomstechsolutions.jukebox.playback

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.data.LyricLine
import com.tomstechsolutions.jukebox.data.Stations
import com.tomstechsolutions.jukebox.t
import com.tomstechsolutions.jukebox.ui.Looks
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * 0.9.11 – what the lock screen, Samsung Now Bar, the notification, watches and car screens show (Tom approved tab E
 * of the demo): a picture for every station (the app paints one in the group's colour when there is no cover), one line
 * "title • detail" (live song name, "Trực tiếp", next Vietnamese programme, sleep timer, lyric line, "Đang nối lại…"),
 * no seek bar for live radio, and the app's own buttons on both sides of ⏮ ⏯ ⏭.
 */
@OptIn(UnstableApi::class)
object LockMedia {
    /** false = classic card (plain player, no overlay). Read once when the service starts. */
    @Volatile var enabled = true
    // ---- custom buttons ----
    const val FAV = "tj.fav"; const val REC = "tj.rec"; const val PREV_ST = "tj.prevSt"; const val NEXT_ST = "tj.nextSt"
    const val BACK15 = "tj.back15"; const val FWD30 = "tj.fwd30"; const val SPEED = "tj.speed"; const val PLUS15 = "tj.plus15"; const val LYR = "tj.lyr"
    val ALL = listOf(FAV, REC, PREV_ST, NEXT_ST, BACK15, FWD30, SPEED, PLUS15, LYR)
    fun cmd(a: String) = SessionCommand(a, Bundle.EMPTY)

    /** Live text the card adds after the title. Set by the service; null = none. */
    @Volatile var reconnecting = false
    @Volatile var paused: String? = null
    @Volatile var lyricLine: String? = null
    @Volatile var lyrics: List<LyricLine> = emptyList()

    fun buttons(kind: String, sleeping: Boolean, fav: Boolean): List<CommandButton> {
        fun b(icon: Int, name: String, action: String, slot: Int, custom: Int = 0) = CommandButton.Builder(icon).setDisplayName(name).setSessionCommand(cmd(action)).setSlots(slot)
            .apply { if (custom != 0) setCustomIconResId(custom) }.build()
        val heart = b(if (fav) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED, t("Favourite", "Yêu Thích"), FAV, CommandButton.SLOT_OVERFLOW)
        val plus = b(CommandButton.ICON_PLUS, t("+15 Minutes", "+15 Phút"), PLUS15, CommandButton.SLOT_OVERFLOW)
        return when (kind) {
            "radio" -> listOf(b(CommandButton.ICON_PREVIOUS, t("Previous Station", "Đài Trước"), PREV_ST, CommandButton.SLOT_BACK),
                b(CommandButton.ICON_NEXT, t("Next Station", "Đài Kế"), NEXT_ST, CommandButton.SLOT_FORWARD), heart,
                if (sleeping) plus else b(CommandButton.ICON_UNDEFINED, t("Record", "Thâu"), REC, CommandButton.SLOT_OVERFLOW, R.drawable.g_record))
            "podcast" -> listOf(b(CommandButton.ICON_SKIP_BACK_15, t("Back 15 s", "Lùi 15 Giây"), BACK15, CommandButton.SLOT_BACK),
                b(CommandButton.ICON_SKIP_FORWARD_30, t("Forward 30 s", "Tới 30 Giây"), FWD30, CommandButton.SLOT_FORWARD),
                b(CommandButton.ICON_PLAYBACK_SPEED, t("Speed", "Tốc Độ"), SPEED, CommandButton.SLOT_OVERFLOW), if (sleeping) plus else heart)
            else -> listOf(heart, if (sleeping) plus else b(CommandButton.ICON_UNDEFINED, t("Lyrics Line", "Lời Bài"), LYR, CommandButton.SLOT_OVERFLOW, R.drawable.g_chat))
        }
    }

    // ---- the one line ----
    fun overlay(m: MediaMetadata, p: Player): MediaMetadata {
        if (p.currentMediaItem == null || m.title.isNullOrBlank()) return m   // nothing loaded: no made-up picture
        if (Prefs.lockHideText.value) return m.buildUpon().setTitle("Tom's Jukebox").setArtist(t("Playing music", "Đang phát nhạc")).setAlbumTitle(null)
            .setDisplayTitle(null).setSubtitle(null).setArtworkData(art("Tom's Jukebox", "TJ", "", "HIDE"), MediaMetadata.PICTURE_TYPE_FRONT_COVER).setArtworkUri(null).build()
        val kind = m.extras?.getString("kind") ?: "track"
        val b = m.buildUpon()
        val extra = when {
            reconnecting -> t("Reconnecting…", "Đang nối lại…")
            paused != null -> paused
            (Core.sleepMode.value == "MINUTES" || Core.sleepMode.value == "AT") && Core.sleepRemaining.longValue > 0 ->
                "⏾ " + t("Off in ", "Tắt sau ") + ((Core.sleepRemaining.longValue + 59_999) / 60_000).let { m -> t("$m min", "$m phút") }
            else -> null
        }
        when (kind) {
            "radio" -> {
                val name = m.title?.toString().orEmpty(); val st = Core.station.value
                val song = Core.radioSong.value
                val group = st?.let { Stations.groupName(it.group) } ?: "Radio"
                val q = (st?.codec?.takeIf { it.isNotBlank() }?.let { c -> if (st.bitrate > 0) "$c ${if (st.bitrate >= 1411) 1411 else st.bitrate} kbps" else c })
                val next = VnHours.nextLine(name)
                if (song.isNotBlank()) { b.setTitle(song); b.setArtist(listOfNotNull(name, extra ?: next).joinToString(" · ")) }
                else { b.setTitle(name); b.setArtist(extra ?: next ?: (t("Live", "Trực tiếp") + " · " + group + (if (st?.group == "HIFI" && q != null) " · $q" else ""))) }
                b.setAlbumTitle(group)
                if (m.artworkData == null && m.artworkUri == null) b.setArtworkData(art(name, mark(name), group, st?.group ?: "NAT"), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }
            "podcast" -> { if (extra != null) b.setArtist(extra) }
            else -> {
                val line = if (Prefs.lockLyrics.value) lyricLine else null
                if (extra != null) b.setArtist(extra) else if (!line.isNullOrBlank()) b.setArtist("♪ $line")
                if (m.artworkData == null && m.artworkUri == null) b.setArtworkData(art(m.title?.toString() ?: "", "♪", t("Music", "Nhạc trong máy"), "SONG"), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }
        }
        return b.build()
    }

    /** "VOV Giao Thông TP.HCM" → "VOV", "Little Saigon Radio" → "LSR", "3ZZZ 92.3" → "3Z". */
    fun mark(name: String): String {
        val n = name.uppercase()
        for (k in listOf("VOV", "SBS", "ABC", "RFI", "VOH", "EWTN", "FIP", "KIIS", "NOVA")) if (n.startsWith(k)) return k
        val w = name.split(' ', '–', '-', '(', ')').filter { it.isNotBlank() && it[0].isLetterOrDigit() }
        return if (w.size == 1) w[0].take(2).uppercase() else w.take(3).joinToString("") { it.take(1).uppercase() }
    }

    private val COLS = mapOf("VOV" to (0xFFB3261E to 0xFF5A0F0B), "HN" to (0xFFB3261E to 0xFF5A0F0B), "PROV" to (0xFFB3261E to 0xFF5A0F0B),
        "OS" to (0xFFC2562B to 0xFF5E2410), "AUVN" to (0xFFE08A2E to 0xFF6A3A0C), "HIFI" to (0xFF0E88AA to 0xFF06384A), "MUSIC" to (0xFF0E88AA to 0xFF06384A),
        "POD" to (0xFF7B4BB7 to 0xFF2E1A4A), "SONG" to (0xFF3C8D5A to 0xFF143A22), "HYMN" to (0xFFB08A3A to 0xFF4A3510), "HIDE" to (0xFF22272C to 0xFF111316))
    private val cache = ConcurrentHashMap<String, ByteArray>()

    /** A square picture (512 px) for a station / song with no cover: group colours, rings, the big mark, the name small at the bottom. */
    fun art(name: String, mark: String, sub: String, grp: String): ByteArray {
        val season = Looks.season(Calendar.getInstance()) ?: ""
        val key = "$name|$mark|$sub|$grp|$season"
        cache[key]?.let { return it }
        val s = 512; val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val (c1, c2) = COLS[grp] ?: (0xFF2F6DB5 to 0xFF122C4E)
        p.shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), c1.toInt(), c2.toInt(), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 14f; p.color = 0x22FFFFFF
        for (k in 0 until 6) c.drawCircle(s * 0.84f, s * 0.16f, s * (0.08f + k * 0.11f), p)
        p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = if (mark.length > 2) 170f else 230f
        val mw = p.measureText(mark); if (mw > s * 0.84f) p.textSize *= s * 0.84f / mw
        c.drawText(mark, s / 2f, s * 0.52f - (p.descent() + p.ascent()) / 2, p)
        if (grp != "HIDE") {
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL); p.textSize = 34f; p.color = 0xDDFFFFFF.toInt()
            var nm = name; while (p.measureText(nm) > s * 0.86f && nm.length > 4) nm = nm.dropLast(2) + "…"
            c.drawText(nm, s / 2f, s * 0.86f, p)
            p.textSize = 24f; p.color = 0xAAFFFFFF.toInt(); c.drawText(sub, s / 2f, s * 0.93f, p)
        }
        p.color = 0xE6FFFFFF.toInt(); c.drawCircle(s - 40f, s - 40f, 20f, p); p.color = c2.toInt(); p.textSize = 18f; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("TJ", s - 40f, s - 33f, p)
        when (season) {   // khung theo mùa
            "xmas" -> { for (k in 0 until 14) { val x = 24f + k * (s - 48f) / 13; val y = 14f + kotlin.math.sin(k / 13f * Math.PI).toFloat() * 16f
                    p.shader = RadialGradient(x, y + 8, 18f, 0xCCFFD782.toInt(), 0, Shader.TileMode.CLAMP); c.drawCircle(x, y + 8, 18f, p); p.shader = null
                    p.color = 0xFFFFE9A8.toInt(); c.drawCircle(x, y + 8, 6f, p) }
                com.tomstechsolutions.jukebox.ui.EdgeFx6.star(c, s - 52f, 56f, 18f, 0.95f) }
            "tet" -> { p.style = Paint.Style.STROKE; p.strokeWidth = 10f; p.color = 0xFFE8B33A.toInt(); c.drawRoundRect(5f, 5f, s - 5f, s - 5f, 40f, 40f, p); p.style = Paint.Style.FILL
                for ((fx, fy) in listOf(30f to 40f, 66f to 26f, 24f to 78f)) { p.color = 0xFFFFD23F.toInt()
                    for (k in 0 until 5) { val a = k / 5.0 * Math.PI * 2; c.drawCircle(fx + kotlin.math.cos(a).toFloat() * 9f, fy + kotlin.math.sin(a).toFloat() * 9f, 7f, p) }
                    p.color = 0xFFC8161F.toInt(); c.drawCircle(fx, fy, 4f, p) } }
        }
        val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out); bmp.recycle()
        return out.toByteArray().also { if (cache.size > 60) cache.clear(); cache[key] = it }
    }
}

/**
 * The player the media session sees: the real ExoPlayer, but with the card's one-line text and picture, and no seek bar
 * on live radio. Listeners get the same changed metadata, so every screen stays in step.
 */
@OptIn(UnstableApi::class)
class SessionPlayer(private val inner: Player) : ForwardingPlayer(inner) {
    /** listener → the forwarding wrapper we registered for it. */
    private val wrapped = ConcurrentHashMap<Player.Listener, Player.Listener>()
    private val delegateOf = ConcurrentHashMap<Player.Listener, Player.Listener>()

    /*
     * 0.9.11 bug: the wrapper was `Player.Listener by d`. Kotlin does not forward Java default methods through `by`,
     * and every Player.Listener method is a Java default method, so the session never heard "playing" — no ⏸,
     * no notification, and Android stopped the service after ~20 s. Now a dynamic proxy forwards EVERY call;
     * only the two values we change are swapped.
     */
    private fun wrap(d: Player.Listener): Player.Listener {
        val h = java.lang.reflect.InvocationHandler { proxy, m, args ->
            when (m.name) {
                "equals" -> return@InvocationHandler proxy === args?.getOrNull(0)
                "hashCode" -> return@InvocationHandler System.identityHashCode(proxy)
                "toString" -> return@InvocationHandler "SessionPlayer.L(" + d + ")"
            }
            val a = args ?: emptyArray()
            val out = when {
                m.name == "onMediaMetadataChanged" && a.size == 1 -> arrayOf<Any?>(safeMeta())
                m.name == "onAvailableCommandsChanged" && a.size == 1 -> arrayOf<Any?>(availableCommands)
                else -> a
            }
            try { m.invoke(d, *out) } catch (e: java.lang.reflect.InvocationTargetException) { throw e.targetException ?: e }
        }
        return java.lang.reflect.Proxy.newProxyInstance(Player.Listener::class.java.classLoader, arrayOf(Player.Listener::class.java), h) as Player.Listener
    }
    private fun safeMeta(): MediaMetadata = try { mediaMetadata } catch (_: Exception) { inner.mediaMetadata }
    override fun addListener(listener: Player.Listener) {
        val w = if (LockMedia.enabled) wrap(listener) else listener
        wrapped[listener] = w; delegateOf[w] = listener; super.addListener(w)
    }
    override fun removeListener(listener: Player.Listener) {
        val w = wrapped.remove(listener) ?: listener; delegateOf.remove(w); super.removeListener(w)
    }
    override fun getMediaMetadata(): MediaMetadata = if (!LockMedia.enabled) super.getMediaMetadata() else try { LockMedia.overlay(super.getMediaMetadata(), this) } catch (e: Exception) { PlayLog.add("card overlay error: " + e); super.getMediaMetadata() }
    private fun live() = (inner.mediaMetadata.extras?.getString("kind") == "radio") || (inner.isCurrentMediaItemLive)
    override fun getAvailableCommands(): Player.Commands {
        val c = super.getAvailableCommands()
        return if (live()) c.buildUpon().removeAll(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM, Player.COMMAND_SEEK_BACK, Player.COMMAND_SEEK_FORWARD).build() else c
    }
    override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)
    override fun getDuration(): Long = if (live()) C.TIME_UNSET else super.getDuration()
    /** Tell every screen the text changed (song name, timer, lyric line, reconnecting). */
    fun refresh() {
        val m = mediaMetadata; val ev = Player.Events(androidx.media3.common.FlagSet.Builder().add(Player.EVENT_MEDIA_METADATA_CHANGED).build())
        if (!LockMedia.enabled) return
        wrapped.keys.toList().forEach { d -> try { d.onMediaMetadataChanged(m); d.onEvents(this, ev) } catch (e: Exception) { PlayLog.add("card refresh error: " + e) } }
    }
}
