package com.example.isikalarm

import android.content.Context
import org.json.JSONArray

/** Alarm listesini telefonda saklar (JSON olarak SharedPreferences içinde). */
object AlarmStore {
    private const val FILE = "isik_alarm_list"
    private const val KEY = "alarms"

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun all(c: Context): List<Alarm> {
        val raw = sp(c).getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Alarm.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun write(c: Context, list: List<Alarm>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp(c).edit().putString(KEY, arr.toString()).apply()
    }

    fun get(c: Context, id: Int): Alarm? = all(c).firstOrNull { it.id == id }

    fun upsert(c: Context, alarm: Alarm) {
        val list = all(c).toMutableList()
        val i = list.indexOfFirst { it.id == alarm.id }
        if (i >= 0) list[i] = alarm else list.add(alarm)
        write(c, list)
    }

    fun delete(c: Context, id: Int) {
        write(c, all(c).filter { it.id != id })
    }

    fun newId(c: Context): Int = (all(c).maxOfOrNull { it.id } ?: 0) + 1
}
