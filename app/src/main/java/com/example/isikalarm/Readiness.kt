package com.example.isikalarm

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.ActivityCompat

/** Alarmın arka planda güvenilir çalışması için gereken izinlerin durumu. */
object Readiness {

    fun sensorOk(c: Context): Boolean =
        c.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_LIGHT) != null

    fun notifOk(c: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun fsiOk(c: Context): Boolean = Build.VERSION.SDK_INT < 34 ||
        c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun batteryOk(c: Context): Boolean =
        c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

    /** Sensör hariç, kullanıcının verebileceği izinlerin hepsi tamam mı? */
    fun permissionsOk(c: Context): Boolean = notifOk(c) && fsiOk(c) && batteryOk(c)

    fun checklist(c: Context): String {
        val sb = StringBuilder()
        fun line(ok: Boolean, res: Int) {
            sb.append(if (ok) "✓  " else "✗  ").append(c.getString(res)).append('\n')
        }
        line(sensorOk(c), R.string.chk_sensor)
        line(notifOk(c), R.string.chk_notif)
        line(fsiOk(c), R.string.chk_fsi)
        line(batteryOk(c), R.string.chk_battery)
        return sb.toString().trimEnd()
    }

    /** Eksik olan ilk izni ister; hepsi tamamsa bilgi verir. */
    fun fixNext(a: Activity) {
        when {
            !notifOk(a) ->
                ActivityCompat.requestPermissions(a, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            !fsiOk(a) -> open(
                a,
                Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + a.packageName)
                )
            )
            !batteryOk(a) -> {
                // Özel izin gerektirmeyen ayar ekranı: listeden uygulamayı bulup "Optimize etme" seç.
                Toast.makeText(a, R.string.battery_hint, Toast.LENGTH_LONG).show()
                open(a, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
            else -> Toast.makeText(a, R.string.ready_ok, Toast.LENGTH_SHORT).show()
        }
    }

    private fun open(a: Activity, intent: Intent) {
        try {
            a.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            openAppSettings(a)
        }
    }

    fun openAppSettings(a: Activity) {
        a.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.packageName))
        )
    }
}
