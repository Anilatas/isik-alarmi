package com.example.isikalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** AlarmManager zamanı gelince bunu tetikler; alarm servisini başlatır. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        val alarm = AlarmStore.get(context, id) ?: return   // silinmiş alarm çalmaz
        if (alarm.days == 0) {
            // Tek seferlik alarm çaldı, artık kapalı.
            AlarmStore.upsert(context, alarm.copy(enabled = false, onceAt = 0L))
        } else {
            // Tekrarlayan alarm: bir sonraki çalma zamanını kur.
            AlarmScheduler.schedule(context, alarm)
        }
        AlarmService.start(context, alarm.label, Fmt.time(alarm.hour, alarm.minute))
    }
}
