package app.alarm.dusk.schedule

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.alarm.dusk.MainActivity
import app.alarm.dusk.R
import app.alarm.dusk.data.Alarm
import app.alarm.dusk.data.AppData
import app.alarm.dusk.data.Repo
import app.alarm.dusk.ring.RingService
import app.alarm.dusk.ui.DAYS_LONG
import app.alarm.dusk.ui.fmtTime
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Silent notifications for alarms that ring within the next 24 hours. Each one has a
 * Dismiss action: a repeating alarm skips that ring ("Dismiss next"), a one-time alarm
 * is removed. Kept in step with the alarms by [Scheduler.rescheduleAll].
 */
object Upcoming {
    const val CHANNEL = "upcoming"
    const val ACTION_CHECK = "app.alarm.dusk.UPCOMING_CHECK"
    const val ACTION_DISMISS = "app.alarm.dusk.UPCOMING_DISMISS"
    private const val EXTRA_AT = "at"
    private const val PREFS = "upcoming"
    private const val KEY_POSTED = "posted"
    private const val NOTIF_BASE = 2000
    private const val CHECK_BASE = 500_000
    private const val WINDOW_HOURS = 24L

    /**
     * Shows a notification for every alarm in [nexts] (alarm id to next ring) that rings
     * within 24 hours, removes the ones no longer due, and sets a wake-up for when each
     * later alarm comes into the window. [oldIds] are the alarm ids scheduled last time.
     */
    fun sync(ctx: Context, data: AppData, nexts: Map<Int, LocalDateTime>, oldIds: Collection<Int>) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        oldIds.forEach { am.cancel(checkPI(ctx, it)) }

        val now = LocalDateTime.now()
        val due = mutableMapOf<Int, LocalDateTime>()
        for ((id, at) in nexts) {
            val from = at.minusHours(WINDOW_HOURS)
            if (from.isAfter(now)) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, from.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), checkPI(ctx, id))
            } else {
                due[id] = at
            }
        }

        // What's on screen now, as "id|ring time". A notification the user swiped away stays
        // away until that alarm's next ring time changes.
        val posted = prefs.getStringSet(KEY_POSTED, emptySet())!!.mapNotNull { e ->
            val parts = e.split('|')
            parts.getOrNull(0)?.toIntOrNull()?.let { it to parts.getOrNull(1) }
        }.toMap()
        for (id in posted.keys - due.keys) nm.cancel(NOTIF_BASE + id)
        if (due.isNotEmpty()) RingService.ensureChannel(ctx)
        for ((id, at) in due) {
            if (posted[id] == at.toString()) continue
            val a = data.alarms.find { it.id == id } ?: continue
            nm.notify(NOTIF_BASE + id, build(ctx, a, at, data.settings.clock24, now))
        }
        prefs.edit().putStringSet(KEY_POSTED, due.map { (id, at) -> "$id|$at" }.toSet()).apply()
    }

    /** The notification's Dismiss action. */
    fun dismiss(ctx: Context, id: Int, at: String?) {
        ctx.getSystemService(NotificationManager::class.java).cancel(NOTIF_BASE + id)
        val repo = Repo.get(ctx)
        val a = repo.alarm(id) ?: return
        val ring = at?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() } ?: return
        // Only if that ring is still the alarm's next one (it may have been edited since).
        if (Occurrences.next(a, repo.data.value.settings) != ring) return
        repo.update { d ->
            if (a.isRepeating) d.copy(alarms = d.alarms.map { if (it.id == id) it.copy(skipDate = ring.toLocalDate()) else it })
            else d.copy(alarms = d.alarms.filterNot { it.id == id })
        }
    }

    private fun build(ctx: Context, a: Alarm, at: LocalDateTime, clock24: Boolean, now: LocalDateTime) =
        NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Upcoming alarm · " + fmtTime(a.time, clock24))
            .setContentText(listOfNotNull(dayLabel(at, now), a.name.ifBlank { null }).joinToString(" · "))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setColor(0xFFC618C4.toInt())
            .setContentIntent(
                PendingIntent.getActivity(
                    ctx, 0, Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .addAction(
                0, "Dismiss",
                PendingIntent.getBroadcast(
                    ctx, NOTIF_BASE + a.id,
                    Intent(ctx, UpcomingReceiver::class.java).setAction(ACTION_DISMISS)
                        .putExtra(Scheduler.EXTRA_ID, a.id).putExtra(EXTRA_AT, at.toString()),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()

    private fun dayLabel(at: LocalDateTime, now: LocalDateTime): String {
        val today = now.toLocalDate()
        return when (at.toLocalDate()) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> DAYS_LONG[Occurrences.dow(at.toLocalDate())]
        }
    }

    private fun checkPI(ctx: Context, id: Int) = PendingIntent.getBroadcast(
        ctx, CHECK_BASE + id, Intent(ctx, UpcomingReceiver::class.java).setAction(ACTION_CHECK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun extraAt(intent: Intent): String? = intent.getStringExtra(EXTRA_AT)
}

class UpcomingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Upcoming.ACTION_DISMISS -> {
                val id = intent.getIntExtra(Scheduler.EXTRA_ID, -1)
                if (id >= 0) Upcoming.dismiss(context, id, Upcoming.extraAt(intent))
            }
            // An alarm has come within 24 hours: show it.
            else -> Scheduler.rescheduleAll(context)
        }
    }
}
