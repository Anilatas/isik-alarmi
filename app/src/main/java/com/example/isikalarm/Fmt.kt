package com.example.isikalarm

import java.util.Calendar
import java.util.Locale

/** Saat, gün ve süre biçimlendirme yardımcıları. */
object Fmt {
    val DAY_SHORT = arrayOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val DAY_2 = arrayOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

    fun time(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

    fun now(): String {
        val c = Calendar.getInstance()
        return time(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    /** Verilen anın haftanın kaçıncı günü olduğu (Pazartesi = 0). */
    fun dayIndex(ms: Long): Int {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    fun duration(ms: Long): String {
        val min = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
        val d = min / 1440
        val h = (min % 1440) / 60
        val m = min % 60
        val parts = ArrayList<String>()
        if (d > 0) parts.add("$d gün")
        if (h > 0) parts.add("$h sa")
        if (m > 0) parts.add("$m dk")
        return parts.joinToString(" ")
    }
}
