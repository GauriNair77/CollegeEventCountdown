package com.example.cef

import android.content.Context

object EventReminderStore {
    private const val PREFS_NAME = "countdown_prefs"
    private const val KEY_TITLE = "next_event_title"
    private const val KEY_TIME = "next_event_time"

    fun save(context: Context, event: CollegeEvent) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, event.title)
            .putLong(KEY_TIME, event.startAtMillis)
            .apply()
    }

    fun load(context: Context): Pair<String, Long>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null) ?: return null
        val time = prefs.getLong(KEY_TIME, -1L)
        if (time <= System.currentTimeMillis()) return null
        return title to time
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

