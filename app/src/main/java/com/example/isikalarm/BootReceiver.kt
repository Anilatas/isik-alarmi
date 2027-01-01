package com.example.isikalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Telefon açılınca veya uygulama güncellenince kayıtlı alarmları yeniden kurar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> AlarmScheduler.restoreAll(context)
        }
    }
}
