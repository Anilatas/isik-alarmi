package com.example.isikalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** AlarmManager zamanı gelince bunu tetikler; alarm servisini başlatır. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Tek seferlik alarm: çaldı, artık kurulu değil.
        Prefs.saveAlarm(context, false, 0L)
        context.startForegroundService(Intent(context, AlarmService::class.java))
    }
}
