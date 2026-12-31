package com.example.isikalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Alarmı sisteme kuran / iptal eden / yeniden başlatma sonrası geri yükleyen yardımcı. */
object AlarmScheduler {

    private fun ringIntent(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 100,
        Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * setAlarmClock: Doze ve ekran kapalıyken de zamanında tetiklenir, durum çubuğunda alarm
     * simgesi gösterir ve ayrı bir "tam zamanlı alarm" izni gerektirmez.
     */
    fun schedule(c: Context, triggerAtMillis: Long) {
        val showIntent = PendingIntent.getActivity(
            c, 101, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        c.getSystemService(AlarmManager::class.java).setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
            ringIntent(c)
        )
        Prefs.saveAlarm(c, true, triggerAtMillis)
    }

    fun cancel(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(ringIntent(c))
        Prefs.saveAlarm(c, false, 0L)
    }

    /** Telefon yeniden başlayınca veya uygulama güncellenince alarmı yeniden kurar. */
    fun restore(c: Context) {
        if (!Prefs.alarmEnabled(c)) return
        val at = Prefs.alarmAt(c)
        if (at > System.currentTimeMillis()) schedule(c, at) else Prefs.saveAlarm(c, false, 0L)
    }
}
