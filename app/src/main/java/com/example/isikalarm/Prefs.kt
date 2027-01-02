package com.example.isikalarm

import android.content.Context
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Işık ve ses ayarları. */
object Prefs {
    private const val FILE = "isik_alarm"

    /** Kaydırıcı 0..100 arası, lux değeri 10..10000 arasında logaritmik. */
    fun luxFromProgress(p: Int): Float = (10.0 * 10.0.pow(p / 100.0 * 3.0)).toFloat()

    fun progressFromLux(lux: Float): Int {
        val v = log10((lux.coerceIn(10f, 10000f) / 10f).toDouble()) / 3.0 * 100.0
        return v.roundToInt().coerceIn(0, 100)
    }

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun thresholdLux(c: Context): Float = sp(c).getFloat("threshold_lux", 150f)
    fun saveThreshold(c: Context, lux: Float) = sp(c).edit().putFloat("threshold_lux", lux).apply()

    /** Işığın eşiğin üstünde kesintisiz kalması gereken süre (saniye). */
    fun holdSec(c: Context): Int = sp(c).getInt("hold_sec", 30)
    fun saveHoldSec(c: Context, s: Int) = sp(c).edit().putInt("hold_sec", s).apply()
    fun holdMs(c: Context): Long = holdSec(c) * 1000L

    /** Alarm sesi (yüzde). Işık yokken bu seviyede çalar. */
    fun volume(c: Context): Int = sp(c).getInt("vol", 100)
    fun saveVolume(c: Context, v: Int) = sp(c).edit().putInt("vol", v).apply()

    /** Işık varken çalma düzeyi (%). Alarm sesinden yüksek olamaz. */
    fun lightVolume(c: Context): Int = minOf(sp(c).getInt("vol_light", 40), volume(c))
    fun saveLightVolume(c: Context, v: Int) = sp(c).edit().putInt("vol_light", v).apply()

    /** Seçilen alarm melodisi (null = telefonun varsayılanı). */
    fun tone(c: Context): String? = sp(c).getString("tone", null)
    fun saveTone(c: Context, uri: String?) = sp(c).edit().putString("tone", uri).apply()
}
