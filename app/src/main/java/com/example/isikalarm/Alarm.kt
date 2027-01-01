package com.example.isikalarm

import org.json.JSONObject
import java.util.Calendar

/**
 * Tek bir alarm.
 * days: bit 0 = Pazartesi ... bit 6 = Pazar. 0 ise alarm bir kez çalar.
 * onceAt: tek seferlik alarmın çalacağı an (ms). Telefon yeniden başlayınca geri kurmak için saklanır.
 */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Int,
    val label: String,
    val enabled: Boolean,
    val onceAt: Long = 0L
) {
    fun repeatsOn(dayIndex: Int): Boolean = (days and (1 shl dayIndex)) != 0

    /** Verilen andan sonraki ilk çalma zamanı (ms). Bulunamazsa -1. */
    fun nextTrigger(from: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        for (offset in 0..7) {
            cal.timeInMillis = from
            cal.add(Calendar.DAY_OF_YEAR, offset)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= from) continue
            // Calendar: Pazar = 1 ... Cumartesi = 7. Bizde Pazartesi = 0 ... Pazar = 6.
            val dayIndex = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
            if (days == 0 || repeatsOn(dayIndex)) return cal.timeInMillis
        }
        return -1L
    }

    /** Tek seferlik alarmın çalacağı anı sabitler, tekrarlayanlarda sıfırlar. */
    fun armed(): Alarm = if (enabled && days == 0) copy(onceAt = nextTrigger()) else copy(onceAt = 0L)

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("h", hour)
        .put("m", minute)
        .put("d", days)
        .put("l", label)
        .put("e", enabled)
        .put("o", onceAt)

    companion object {
        fun fromJson(o: JSONObject): Alarm = Alarm(
            id = o.getInt("id"),
            hour = o.getInt("h"),
            minute = o.getInt("m"),
            days = o.getInt("d"),
            label = o.optString("l", ""),
            enabled = o.optBoolean("e", true),
            onceAt = o.optLong("o", 0L)
        )
    }
}
