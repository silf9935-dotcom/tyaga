package com.example.puffcounter

import android.content.Context
import org.json.JSONArray

class PuffStorage(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("puff_counter", Context.MODE_PRIVATE)

    fun getEvents(): List<Long> {
        val raw = prefs.getString("events", "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getLong(it) }.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addEvent(timestamp: Long) {
        save(getEvents() + timestamp)
    }

    fun undoLast(): Boolean {
        val events = getEvents()
        if (events.isEmpty()) return false
        save(events.dropLast(1))
        return true
    }

    fun clear() {
        prefs.edit().remove("events").apply()
        PuffWidgetProvider.refreshAll(appContext)
    }

    private fun save(events: List<Long>) {
        val array = JSONArray()
        events.forEach { array.put(it) }
        prefs.edit().putString("events", array.toString()).apply()
        PuffWidgetProvider.refreshAll(appContext)
    }
}