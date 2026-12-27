package com.offtime.app.data

import com.offtime.app.model.LockInterval
import com.offtime.app.model.OfftimeSummary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object IntervalAnalyzer {

    enum class EventType {
        KEYGUARD_SHOWN,
        KEYGUARD_HIDDEN,
        SCREEN_NON_INTERACTIVE,
        SCREEN_INTERACTIVE
    }

    data class RawEvent(
        val timestampMillis: Long,
        val type: EventType
    )

    private const val ONE_MINUTE_MS = 60_000L
    private const val TEN_SECONDS_MS = 10_000L
    private const val THIRTY_MINUTES_MS = 30L * ONE_MINUTE_MS
    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * ONE_MINUTE_MS

    fun analyze(
        events: List<RawEvent>,
        nowMillis: Long,
        minLastMinutes: Int = OfftimePrefs.DEFAULT_MIN_LAST_MINUTES,
        nightStartHour: Int = OfftimePrefs.DEFAULT_NIGHT_START_HOUR,
        nightEndHour: Int = OfftimePrefs.DEFAULT_NIGHT_END_HOUR,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): OfftimeSummary {
        val sorted = events
            .filter { it.timestampMillis <= nowMillis }
            .sortedBy { it.timestampMillis }

        val hasKeyguardEvents = sorted.any {
            it.type == EventType.KEYGUARD_SHOWN || it.type == EventType.KEYGUARD_HIDDEN
        }

        val allIntervals = if (hasKeyguardEvents) {
            extractIntervals(sorted, EventType.KEYGUARD_SHOWN, EventType.KEYGUARD_HIDDEN)
        } else {
            extractIntervals(sorted, EventType.SCREEN_NON_INTERACTIVE, EventType.SCREEN_INTERACTIVE)
        }

        val nightInterval = findNightInterval(
            intervals = allIntervals,
            nowMillis = nowMillis,
            nightStartHour = nightStartHour,
            nightEndHour = nightEndHour,
            zoneId = zoneId
        )

        val minLastMillis = minLastMinutes.coerceAtLeast(0) * ONE_MINUTE_MS
        val cutoff24h = nowMillis - TWENTY_FOUR_HOURS_MS

        val lastInterval = allIntervals
            .asReversed()
            .firstOrNull { it.endMillis >= cutoff24h && it.durationMillis >= minLastMillis }
            ?: allIntervals
                .asReversed()
                .firstOrNull { it.durationMillis >= minLastMillis }

        val recentMinMillis = if (minLastMinutes == 0) TEN_SECONDS_MS else ONE_MINUTE_MS
        val recent24h = allIntervals
            .filter { it.endMillis >= cutoff24h && it.durationMillis >= recentMinMillis }
            .sortedByDescending { it.endMillis }

        return OfftimeSummary(
            nightInterval = nightInterval,
            lastInterval = lastInterval,
            recent24h = recent24h,
            hasPermission = true,
            usedScreenFallback = !hasKeyguardEvents && allIntervals.isNotEmpty()
        )
    }

    private fun extractIntervals(
        sortedEvents: List<RawEvent>,
        lockType: EventType,
        unlockType: EventType
    ): List<LockInterval> {
        val result = mutableListOf<LockInterval>()
        var currentLockStart: Long? = null

        for (event in sortedEvents) {
            when (event.type) {
                lockType -> {
                    // Preserve the first lock timestamp if repeated lock events happen before an unlock.
                    if (currentLockStart == null) {
                        currentLockStart = event.timestampMillis
                    }
                }
                unlockType -> {
                    val start = currentLockStart
                    if (start != null && event.timestampMillis > start) {
                        result.add(LockInterval(startMillis = start, endMillis = event.timestampMillis))
                    }
                    currentLockStart = null
                }
                else -> Unit
            }
        }
        return result
    }

    private fun findNightInterval(
        intervals: List<LockInterval>,
        nowMillis: Long,
        nightStartHour: Int,
        nightEndHour: Int,
        zoneId: ZoneId
    ): LockInterval? {
        if (intervals.isEmpty()) return null

        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val currentHour = nowZdt.hour

        val previousWindow = buildNightWindow(
            baseEndDate = today,
            nightStartHour = nightStartHour,
            nightEndHour = nightEndHour,
            zoneId = zoneId
        )

        val candidateWindows = if (spansMidnight(nightStartHour, nightEndHour) && currentHour >= nightStartHour) {
            val tonightWindow = buildNightWindow(
                baseEndDate = today.plusDays(1),
                nightStartHour = nightStartHour,
                nightEndHour = nightEndHour,
                zoneId = zoneId
            )
            listOf(tonightWindow, previousWindow)
        } else if (!spansMidnight(nightStartHour, nightEndHour) && currentHour >= nightStartHour) {
            // Same-day window (e.g., 00:00..09:00 or 01:00..09:00)
            listOf(previousWindow)
        } else if (!spansMidnight(nightStartHour, nightEndHour) && currentHour < nightStartHour) {
            val yesterdayWindow = buildNightWindow(
                baseEndDate = today.minusDays(1),
                nightStartHour = nightStartHour,
                nightEndHour = nightEndHour,
                zoneId = zoneId
            )
            listOf(yesterdayWindow)
        } else {
            listOf(previousWindow)
        }

        for ((index, window) in candidateWindows.withIndex()) {
            val (windowStart, windowEnd) = window
            val matching = intervals.filter { interval ->
                val mid = interval.midpointMillis
                mid in windowStart..windowEnd
            }
            val longest = matching.maxByOrNull { it.durationMillis }
            if (longest != null) {
                // If checking tonight's in-progress window before sleeping, require >= 30m so we don't hide last night's sleep.
                val isTonightFallbackCandidate = index == 0 && candidateWindows.size > 1
                if (!isTonightFallbackCandidate || longest.durationMillis >= THIRTY_MINUTES_MS) {
                    return longest
                }
            }
        }

        return null
    }

    private fun spansMidnight(startHour: Int, endHour: Int): Boolean = startHour >= endHour

    private fun buildNightWindow(
        baseEndDate: LocalDate,
        nightStartHour: Int,
        nightEndHour: Int,
        zoneId: ZoneId
    ): Pair<Long, Long> {
        val startDate = if (spansMidnight(nightStartHour, nightEndHour)) {
            baseEndDate.minusDays(1)
        } else {
            baseEndDate
        }
        val startZdt = ZonedDateTime.of(startDate, LocalTime.of(nightStartHour, 0), zoneId)
        val endZdt = ZonedDateTime.of(baseEndDate, LocalTime.of(nightEndHour, 0), zoneId)
        return startZdt.toInstant().toEpochMilli() to endZdt.toInstant().toEpochMilli()
    }
}
