package com.tomstechsolutions.jukebox.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.tomstechsolutions.jukebox.App
import com.tomstechsolutions.jukebox.Prefs
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * "Chuyển Máy Dễ Dàng": everything in one .zip – settings, looks, edge styles, playlists, favourites, history, own stations,
 * podcast subscriptions and positions, lyrics, own covers / skins / pictures, fonts, messages.
 * Saved through Android's file picker, so it can go to the phone, a USB stick or Google Drive.
 * Not inside: the music files themselves and downloaded podcast episodes (they stay where they are).
 */
object MoveKit {
    private const val MAX_FILE = 40L * 1024 * 1024
    private val skipDirs = setOf("cache", "code_cache", "no_backup", "lib", "app_webview", "datastore_tmp")

    private fun base(ctx: Context) = File(ctx.applicationInfo.dataDir)
    private fun roots(ctx: Context) = listOf("shared_prefs", "files", "databases").map { File(base(ctx), it) }.filter { it.exists() }

    fun write(ctx: Context, out: OutputStream): Int {
        Prefs.lastBackup.value = System.currentTimeMillis()
        var n = 0
        ZipOutputStream(out.buffered()).use { z ->
            val info = JSONObject().put("app", App.NAME).put("version", App.VERSION).put("platform", "android").put("time", System.currentTimeMillis()).put("kind", "move-kit")
            z.putNextEntry(ZipEntry("tomsjukebox.json")); z.write(info.toString(2).toByteArray()); z.closeEntry()
            // the same settings as the plain backup, readable by the Windows version
            z.putNextEntry(ZipEntry("settings.json")); z.write(JSONObject().put("settings", Prefs.toJson()).toString(2).toByteArray()); z.closeEntry()
            val b = base(ctx)
            roots(ctx).forEach { r -> r.walkTopDown().onEnter { it.name !in skipDirs && !it.name.startsWith("restore_safety") }.filter { it.isFile && it.length() <= MAX_FILE }.forEach { f ->
                try { z.putNextEntry(ZipEntry("data/" + f.relativeTo(b).path)); f.inputStream().use { it.copyTo(z) }; z.closeEntry(); n++ } catch (_: Exception) { }
            } }
        }
        return n
    }

    fun write(ctx: Context, uri: Uri): Boolean = try {
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { write(ctx, it) }; true
    } catch (_: Exception) { false }

    /** True if the file is a Tom's Jukebox move kit. */
    fun isKit(ctx: Context, uri: Uri): Boolean = try {
        ctx.contentResolver.openInputStream(uri)?.use { ins -> ZipInputStream(ins).use { z -> generateSequence { z.nextEntry }.any { it.name == "tomsjukebox.json" } } } ?: false
    } catch (_: Exception) { false }

    /** Restores the kit: first keeps the current data as one more safety copy, then puts the files back and restarts the app. */
    fun restore(ctx: Context, uri: Uri): Boolean {
        if (!isKit(ctx, uri)) return false
        try { File(ctx.filesDir, "restore_safety.zip").outputStream().use { write(ctx, it) } } catch (_: Exception) { }
        val b = base(ctx).canonicalFile
        val ok = try {
            ctx.contentResolver.openInputStream(uri)?.use { ins: InputStream -> ZipInputStream(ins.buffered()).use { z ->
                var e = z.nextEntry
                while (e != null) {
                    if (!e.isDirectory && e.name.startsWith("data/")) {
                        val f = File(b, e.name.removePrefix("data/")).canonicalFile
                        if (f.path.startsWith(b.path + File.separator) && !f.name.startsWith("restore_safety")) { f.parentFile?.mkdirs(); f.outputStream().use { z.copyTo(it) } }
                    }
                    e = z.nextEntry
                }
            } }; true
        } catch (_: Exception) { false }
        if (ok) restart(ctx)
        return ok
    }

    /** Settings files are kept in memory by Android, so the app must start fresh after a restore. */
    private fun restart(ctx: Context) {
        val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) ?: return
        val pi = PendingIntent.getActivity(ctx, 9100, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, System.currentTimeMillis() + 600, pi)
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}
