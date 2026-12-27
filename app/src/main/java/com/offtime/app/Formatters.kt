package com.offtime.app

import android.content.Context
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Formatters {
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val timeWithSecondsFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun formatDuration(millis: Long, context: Context): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        if (totalMinutes == 0L) {
            return context.getString(R.string.unit_less_than_min)
        }
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        val hUnit = context.getString(R.string.unit_hour)
        val mUnit = context.getString(R.string.unit_minute)
        return when {
            hours > 0L && minutes > 0L -> "${hours}${hUnit} ${minutes}${mUnit}"
            hours > 0L -> "${hours}${hUnit}"
            else -> "${minutes}${mUnit}"
        }
    }

    fun formatRange(
        startMillis: Long,
        endMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val start = Instant.ofEpochMilli(startMillis).atZone(zoneId).toLocalTime()
        val end = Instant.ofEpochMilli(endMillis).atZone(zoneId).toLocalTime()
        return "${start.format(timeFormatter)}–${end.format(timeFormatter)}"
    }

    fun formatTime(
        millis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(timeFormatter)
    }

    fun formatTimeWithSeconds(
        millis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(timeWithSecondsFormatter)
    }
}
