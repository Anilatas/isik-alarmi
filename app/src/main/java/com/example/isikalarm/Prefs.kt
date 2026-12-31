package com.example.isikalarm

import android.content.Context
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Ayarlar ve ortak sabitler. */
object Prefs {
    /** Işık eşiğin üstünde kesintisiz kalması gereken süre. */
    const val HOLD_MS = 30_000L

    private const val FILE = "isik_alarm"
    private const val K_HOUR = "hour"
    private const val K_MIN = "minute"
    private const val K_THRESHOLD = "threshold_lux"

    /** Kaydırıcı 0..100 arası, lux değeri 10..10000 arasında logaritmik. */
    fun luxFromProgress(p: Int): Float = (10.0 * 10.0.pow(p / 100.0 * 3.0)).toFloat()

    fun progressFromLux(lux: Float): Int {
        val v = log10((lux.coerceIn(10f, 10000f) / 10f).toDouble()) / 3.0 * 100.0
        return v.roundToInt().coerceIn(0, 100)
    }

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun hour(c: Context) = sp(c).getInt(K_HOUR, 7)
    fun minute(c: Context) = sp(c).getInt(K_MIN, 0)
    fun thresholdLux(c: Context) = sp(c).getFloat(K_THRESHOLD, 150f)

    fun alarmEnabled(c: Context) = sp(c).getBoolean("alarm_enabled", false)
    fun alarmAt(c: Context) = sp(c).getLong("alarm_at", 0L)

    fun saveAlarm(c: Context, enabled: Boolean, atMillis: Long) {
        sp(c).edit().putBoolean("alarm_enabled", enabled).putLong("alarm_at", atMillis).apply()
    }

    fun saveTime(c: Context, h: Int, m: Int) {
        sp(c).edit().putInt(K_HOUR, h).putInt(K_MIN, m).apply()
    }

    fun saveThreshold(c: Context, lux: Float) {
        sp(c).edit().putFloat(K_THRESHOLD, lux).apply()
    }
}
