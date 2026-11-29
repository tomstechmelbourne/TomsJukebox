package com.tomstechsolutions.jukebox.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.data.Library
import com.tomstechsolutions.jukebox.data.Playlists
import com.tomstechsolutions.jukebox.data.Podcasts
import com.tomstechsolutions.jukebox.data.PodcastGroups
import com.tomstechsolutions.jukebox.data.RadioApi
import com.tomstechsolutions.jukebox.data.Stations
import com.tomstechsolutions.jukebox.playback.Core
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/**
 * Lets Tom's Car (com.tomstechsolutions.car) drive Tom's Jukebox without opening its screen:
 *  - "play" with kind = resume | playlist | album | artist | track | station | podcast | search | shuffle
 *  - "query" sends back the library summary (playlists, albums, artists, stations, podcasts)
 *    and the current look (theme, skin, buttons, edge light, visualisation, pack).
 * Replies go only to Tom's Car's package.
 */
class CarBridge : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val app = ctx.applicationContext
        val pending = goAsync()
        scope.launch {
            try {
                if (!Library.loaded.value) try { Library.scan(app) } catch (_: Exception) { }
                when (i.getStringExtra("cmd") ?: "query") {
                    "play" -> play(app, i.getStringExtra("kind") ?: "resume", i.getStringExtra("name") ?: "")
                    else -> reply(app, summary(app))
                }
            } catch (_: Exception) { } finally { pending.finish() }
        }
    }

    private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim()

    private suspend fun play(ctx: Context, kind: String, name: String) {
        val q = norm(name)
        val all = Library.tracks.value
        val run: () -> Unit = when (kind) {
            "playlist" -> {
                val pl = Playlists.all().entries.firstOrNull { norm(it.key) == q } ?: Playlists.all().entries.firstOrNull { norm(it.key).contains(q) }
                val uris = pl?.value ?: emptyList(); val list = uris.mapNotNull { u -> all.firstOrNull { it.uri == u } }
                ({ if (list.isNotEmpty()) Core.playTracks(list) })
            }
            "album" -> { val list = all.filter { norm(it.album).contains(q) }; ({ if (list.isNotEmpty()) Core.playTracks(list) }) }
            "artist" -> { val list = all.filter { norm(it.artist).contains(q) }; ({ if (list.isNotEmpty()) Core.playTracks(list, shuffled = true) }) }
            "shuffle" -> ({ if (all.isNotEmpty()) Core.playTracks(all, shuffled = true) })
            "track", "search" -> {
                val hits = all.filter { norm(it.title).contains(q) || norm(it.artist).contains(q) || norm(it.album).contains(q) }
                ({ if (hits.isNotEmpty()) Core.playTracks(hits) })
            }
            "station" -> {
                val st = Stations.all.firstOrNull { norm(it.name) == q } ?: Stations.all.firstOrNull { norm(it.name).contains(q) }
                if (st != null && st.url.isBlank()) try { RadioApi.resolve(st) } catch (_: Exception) { }
                ({ if (st != null && st.url.isNotBlank()) Core.playStation(st) })
            }
            "podcast" -> {
                // subscribed channels first, then the built-in directory (Tin Tức Tiếng Việt, Công Giáo…)
                val pool = Podcasts.subscribed() + allGroups(ctx).flatMap { it.second }
                val p = pool.firstOrNull { it.id.isNotBlank() && it.id == name } ?: pool.firstOrNull { norm(it.title) == q } ?: pool.firstOrNull { norm(it.title).contains(q) }
                val eps = if (p != null) try { Podcasts.episodes(p) } catch (_: Exception) { emptyList() } else emptyList()
                ({ eps.firstOrNull()?.let { Core.playEpisode(it) } })
            }
            "seek" -> ({ name.toLongOrNull()?.let { Core.seekBy(it) } })   // Tom's Car ⏮ ⏭ on a podcast: -15 s / +30 s
            "record" -> ({ if (Core.recording.value) Core.stopRecording() else if (Core.kind.value == "radio" || Core.kind.value == "podcast") Core.startRecording() })
            else -> ({ Core.controller?.let { c -> if (c.playbackState == androidx.media3.common.Player.STATE_IDLE) c.prepare(); c.play() } })
        }
        kotlinx.coroutines.withContext(Dispatchers.Main) { Core.whenReady(ctx) { run() } }
        if (kind == "record") { kotlinx.coroutines.delay(700); reply(ctx, summary(ctx)) }   // 0.9.9: Tom's Car sees ⏺ / ⏹ at once
    }

    /** The built-in podcast directory, from the day's cache (looked up only when the cache is old). */
    private suspend fun allGroups(ctx: Context): List<Pair<com.tomstechsolutions.jukebox.data.PodGroup, List<com.tomstechsolutions.jukebox.data.Podcast>>> {
        val out = ArrayList<Pair<com.tomstechsolutions.jukebox.data.PodGroup, List<com.tomstechsolutions.jukebox.data.Podcast>>>()
        kotlinx.coroutines.withTimeoutOrNull(8000) {
            PodcastGroups.load(ctx) { key, l -> PodcastGroups.list.firstOrNull { it.key == key }?.let { out.add(it to l) } }
        }
        return out
    }

    private suspend fun summary(ctx: Context): JSONObject {
        val all = Library.tracks.value
        val o = JSONObject().put("ok", true).put("version", com.tomstechsolutions.jukebox.App.VERSION)
        o.put("playlists", JSONArray().apply { Playlists.all().forEach { (k, v) -> put(JSONObject().put("name", k).put("n", v.size)) } })
        o.put("albums", JSONArray().apply { all.groupBy { it.album }.entries.sortedBy { it.key.lowercase() }.take(300).forEach { (k, v) -> put(JSONObject().put("name", k).put("artist", v.first().artist).put("n", v.size)) } })
        o.put("artists", JSONArray().apply { all.groupBy { it.artist }.entries.sortedBy { it.key.lowercase() }.take(300).forEach { (k, v) -> put(JSONObject().put("name", k).put("n", v.size)) } })
        val favs = Prefs.radioFavs.value.split('\n').filter { it.isNotBlank() }.toSet()
        // 0.9.9: every station (Tom's own first, then ★), with its stream link so Tom's Car can also play it itself
        o.put("stations", JSONArray().apply { Stations.all.filter { !it.paused || it.group == "MINE" }.sortedBy { if (it.group == "MINE") 0 else if (it.name in favs) 1 else 2 }.take(400).forEach { put(JSONObject().put("name", it.name).put("genre", it.genre).put("group", it.group).put("country", it.country).put("fav", it.name in favs).put("mine", it.group == "MINE").put("url", it.url)) } })
        o.put("podcasts", JSONArray().apply { Podcasts.subscribed().forEach { put(JSONObject().put("name", it.title).put("image", it.image).put("id", it.id).put("author", it.author).put("feed", it.feed)) } })
        o.put("podGroups", JSONArray().apply { allGroups(ctx).forEach { (g, l) -> if (l.isNotEmpty()) put(JSONObject().put("key", g.key).put("name", g.vi).put("items", JSONArray().apply { l.take(15).forEach { put(JSONObject().put("name", it.title).put("id", it.id).put("image", it.image).put("author", it.author).put("feed", it.feed)) } })) } })
        o.put("look", JSONObject().put("theme", Prefs.theme.value).put("skin", Prefs.skin.value).put("btnStyle", Prefs.btnStyle.value)
            .put("btnColour", Prefs.btnColour.value).put("barColour", Prefs.barColour.value).put("edgeEffect", Prefs.edgeEffect.value)
            .put("edgeOn", Prefs.edgeOn.value).put("viz", Prefs.viz.value).put("pack", Prefs.pack.value).put("hex", lookHex()))
        // 0.9.9: what is playing and whether it is being recorded (Tom's Car shows ⏺ / ⏹)
        o.put("now", JSONObject().put("kind", Core.kind.value).put("recording", Core.recording.value))
        return o
    }

    /** 0.9.9: the look as real colours (the setting values are names like "m:3", "cover", "custom"). */
    private fun lookHex(): JSONObject {
        fun hx(c: androidx.compose.ui.graphics.Color) = String.format("#%06X", 0xFFFFFF and c.toArgb())
        val o = JSONObject()
        try {
            val th = com.tomstechsolutions.jukebox.ui.Themes.now()
            o.put("theme", th.name).put("top", hx(th.top)).put("bottom", hx(th.bottom)).put("text", hx(th.text)).put("accent", hx(th.accent)).put("onAccent", hx(th.onAccent)).put("light", th.light)
            o.put("bar", JSONArray().apply { com.tomstechsolutions.jukebox.ui.BarColours.colours(Prefs.barColour.value, Core.palette.value).take(4).forEach { put(hx(it)) } })
            o.put("btn", hx(com.tomstechsolutions.jukebox.ui.buttonColour(androidx.compose.ui.graphics.Color.White, th.accent)))
            o.put("skin", com.tomstechsolutions.jukebox.ui.Skins.list.firstOrNull { it.key == Prefs.skin.value }?.name ?: Prefs.skin.value)
            o.put("edge", com.tomstechsolutions.jukebox.ui.EdgeEffects.name(Prefs.edgeEffect.value)).put("edgeOn", Prefs.edgeOn.value)
            o.put("viz", com.tomstechsolutions.jukebox.ui.VizStyles.name(Prefs.viz.value))
        } catch (_: Exception) { }
        return o
    }

    private fun reply(ctx: Context, o: JSONObject) {
        ctx.sendBroadcast(Intent("com.tomstechsolutions.car.JUKEBOX").setPackage("com.tomstechsolutions.car").putExtra("json", o.toString()))
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        /** 0.9.9: send the summary to Tom's Car without being asked (Tom changed the look, or a recording started / stopped). */
        fun push(ctx: Context) { val app = ctx.applicationContext; scope.launch { try { val b = CarBridge(); b.reply(app, b.summary(app)) } catch (_: Exception) { } } }
    }
}
