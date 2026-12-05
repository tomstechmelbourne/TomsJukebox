package com.tomstechsolutions.jukebox.playback

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.R
import com.tomstechsolutions.jukebox.t
import com.tomstechsolutions.jukebox.ui.MainActivity
import java.util.Calendar
import java.util.TimeZone

/**
 * Giờ Tiếng Việt (0.9.11): when stations in the app carry a Vietnamese programme. Times are kept in each station's
 * own time zone and shown in the phone's time. Checked on the stations' pages 5/12/2026; community stations change
 * their schedules, so the uncertain one says "giờ có thể thay đổi". Look again before each new version.
 */
object VnHours {
    data class Prog(val days: Set<Int>, val start: Int, val end: Int, val name: String, val station: String, val where: String, val tz: String, val unsure: Boolean = false)
    private val ALL = setOf(Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY)
    val list = listOf(
        Prog(ALL, 19 * 60, 21 * 60, "SBS Tiếng Việt", "SBS Tiếng Việt (SBS Radio 1)", "SBS Radio 1 · 93.1FM Melbourne", "Australia/Sydney"),
        Prog(setOf(Calendar.THURSDAY), 18 * 60, 19 * 60, "3ZZZ – Tiếng Việt", "3ZZZ (Có Giờ Tiếng Việt)", "3ZZZ 92.3 Melbourne", "Australia/Melbourne"),
        Prog(setOf(Calendar.SUNDAY), 18 * 60, 19 * 60, "4EB – Tiếng Việt", "4EB 98.1 (Brisbane)", "4EB 98.1 Brisbane", "Australia/Brisbane"),
        Prog(setOf(Calendar.FRIDAY), 20 * 60, 21 * 60, "4EB Global – Tiếng Việt", "4EB 98.1 (Brisbane)", "4EB Global (digital)", "Australia/Brisbane", unsure = true),
        Prog(setOf(Calendar.SUNDAY), 21 * 60, 22 * 60, "2TripleO (Radio 2ooo) – Tiếng Việt", "2TripleO 98.5 (Radio 2ooo, Sydney)", "2TripleO 98.5 Sydney", "Australia/Sydney"),
    )

    /** Start and end (millis) of the programme on the station-local day that holds [dayMillis]'s date. */
    private fun at(p: Prog, y: Int, m: Int, d: Int): Pair<Long, Long> {
        val c = Calendar.getInstance(TimeZone.getTimeZone(p.tz)).apply { clear(); set(y, m, d, p.start / 60, p.start % 60) }
        return c.timeInMillis to c.timeInMillis + (p.end - p.start) * 60_000L
    }
    data class Slot(val p: Prog, val start: Long, val end: Long)
    /** Every programme from now for [days] days, in time order. */
    fun upcoming(days: Int = 7, now: Long = System.currentTimeMillis()): List<Slot> {
        val out = ArrayList<Slot>()
        for (p in list) {
            val c = Calendar.getInstance(TimeZone.getTimeZone(p.tz)).apply { timeInMillis = now - 86_400_000L }
            repeat(days + 2) {
                if (c.get(Calendar.DAY_OF_WEEK) in p.days) { val (s, e) = at(p, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)); if (e > now) out += Slot(p, s, e) }
                c.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        return out.sortedBy { it.start }.filter { it.start < now + days * 86_400_000L }
    }
    fun onAirNow(stationName: String, now: Long = System.currentTimeMillis()) = upcoming(1, now).any { it.p.station == stationName && now in it.start until it.end }

    /** For the lock screen card: "Kế tiếp: SBS Tiếng Việt 7 giờ tối" when this station's programme starts within 6 hours. */
    fun nextLine(stationName: String, now: Long = System.currentTimeMillis()): String? {
        val sbsAlias = stationName == "SBS Radio 1"
        val s = upcoming(1, now).firstOrNull { (it.p.station == stationName || (sbsAlias && it.p.name == "SBS Tiếng Việt")) && it.start > now && it.start - now < 6 * 3_600_000L } ?: return null
        return t("Next: ", "Kế tiếp: ") + s.p.name + " " + time(s.start)
    }
    fun time(ms: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ms }; val h = c.get(Calendar.HOUR_OF_DAY); val m = c.get(Calendar.MINUTE)
        val h12 = if (h % 12 == 0) 12 else h % 12; val mm = if (m == 0) "" else ":%02d".format(m)
        return if (com.tomstechsolutions.jukebox.L.vi.value) "$h12$mm " + when (h) { in 0..10 -> "giờ sáng"; in 11..12 -> "giờ trưa"; in 13..17 -> "giờ chiều"; else -> "giờ tối" }.let { if (mm.isEmpty()) it else it.removePrefix("giờ ") }
        else "$h12$mm ${if (h < 12) "am" else "pm"}"
    }

    // ---- remind 5 minutes before ----
    fun reminded(name: String) = name in Prefs.vnRemind.value.split('\n')
    fun toggleRemind(ctx: Context, name: String) {
        val l = Prefs.vnRemind.value.split('\n').filter { it.isNotBlank() }
        Prefs.vnRemind.value = (if (name in l) l - name else l + name).joinToString("\n"); schedule(ctx)
    }
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(ctx, 7800, Intent(ctx, VnRemindReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.cancel(pi)
        val now = System.currentTimeMillis()
        val next = upcoming(8, now).firstOrNull { reminded(it.p.name) && it.start - 5 * 60_000L > now + 30_000L } ?: return
        val whenMs = next.start - 5 * 60_000L
        try { if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi) else am.set(AlarmManager.RTC_WAKEUP, whenMs, pi) } catch (_: Exception) { }
    }
    fun notifyNext(ctx: Context) {
        val now = System.currentTimeMillis()
        val s = upcoming(1, now).firstOrNull { reminded(it.p.name) && it.start - now in 0..10 * 60_000L } ?: return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("vn_hours", t("Vietnamese Hours", "Giờ Tiếng Việt"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 7801, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("play_station", s.p.station),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, "vn_hours").setSmallIcon(R.drawable.g_radio)
            .setContentTitle(s.p.name + " " + t("starts at ", "bắt đầu lúc ") + time(s.start))
            .setContentText(t("Tap to listen · ", "Bấm để nghe · ") + s.p.where).setContentIntent(open).setAutoCancel(true).build()
        try { nm.notify(7802, n) } catch (_: Exception) { }
    }
}

class VnRemindReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == null) VnHours.notifyNext(c)
        VnHours.schedule(c)
    }
}
