package com.offtime.app.data

import android.content.Context
import com.offtime.app.LocaleHelper

class OfftimePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var minLastMinutes: Int
        get() = prefs.getInt(KEY_MIN_LAST_MINUTES, DEFAULT_MIN_LAST_MINUTES)
        set(value) {
            prefs.edit().putInt(KEY_MIN_LAST_MINUTES, value).apply()
        }

    var nightStartHour: Int
        get() = prefs.getInt(KEY_NIGHT_START_HOUR, DEFAULT_NIGHT_START_HOUR)
        set(value) {
            prefs.edit().putInt(KEY_NIGHT_START_HOUR, value.coerceIn(0, 23)).apply()
        }

    var nightEndHour: Int
        get() = prefs.getInt(KEY_NIGHT_END_HOUR, DEFAULT_NIGHT_END_HOUR)
        set(value) {
            prefs.edit().putInt(KEY_NIGHT_END_HOUR, value.coerceIn(0, 23)).apply()
        }

    var languageTag: String
        get() = LocaleHelper.normalize(prefs.getString(KEY_LANGUAGE_TAG, LocaleHelper.LANG_EN))
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE_TAG, LocaleHelper.normalize(value)).apply()
        }

    companion object {
        private const val PREFS_NAME = "offtime_prefs"
        private const val KEY_MIN_LAST_MINUTES = "min_last_minutes"
        private const val KEY_NIGHT_START_HOUR = "night_start_hour"
        private const val KEY_NIGHT_END_HOUR = "night_end_hour"
        private const val KEY_LANGUAGE_TAG = "language_tag"

        const val DEFAULT_MIN_LAST_MINUTES = 10
        const val DEFAULT_NIGHT_START_HOUR = 22
        const val DEFAULT_NIGHT_END_HOUR = 9

        val MIN_LAST_OPTIONS = listOf(0, 5, 10, 15, 30)
        val NIGHT_START_OPTIONS = listOf(20, 21, 22, 23, 0, 1, 2)
        val NIGHT_END_OPTIONS = listOf(5, 6, 7, 8, 9, 10, 11, 12)
    }
}
