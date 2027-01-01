package com.example.isikalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Alarmları sisteme kurar, iptal eder ve telefon yeniden başlayınca geri yükler. */
object AlarmScheduler {
    const val EXTRA_ID = "alarm_id"

    private fun ringIntent(c: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(
        c, id,
        Intent(c, AlarmReceiver::class.java).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Alarmın bir sonraki çalma zamanı (ms). */
    fun triggerTime(a: Alarm): Long = if (a.days == 0) a.onceAt else a.nextTrigger()

    /**
     * setAlarmClock: Doze ve ekran kapalıyken de zamanında tetiklenir, durum çubuğunda alarm
     * simgesi gösterir ve ayrı bir "tam zamanlı alarm" izni gerektirmez.
     */
    fun schedule(c: Context, a: Alarm) {
        if (!a.enabled) {
            cancel(c, a.id)
            return
        }
        val at = triggerTime(a)
        if (at <= System.currentTimeMillis()) {
            // Tek seferlik alarmın zamanı telefon kapalıyken geçmiş: kapat.
            if (a.days == 0) AlarmStore.upsert(c, a.copy(enabled = false, onceAt = 0L))
            return
        }
        val show = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        c.getSystemService(AlarmManager::class.java).setAlarmClock(
            AlarmManager.AlarmClockInfo(at, show),
            ringIntent(c, a.id)
        )
    }

    fun cancel(c: Context, id: Int) {
        c.getSystemService(AlarmManager::class.java).cancel(ringIntent(c, id))
    }

    fun restoreAll(c: Context) {
        AlarmStore.all(c).filter { it.enabled }.forEach { schedule(c, it) }
    }
}
