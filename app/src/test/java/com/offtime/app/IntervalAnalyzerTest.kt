package com.offtime.app

import com.offtime.app.data.IntervalAnalyzer
import com.offtime.app.data.IntervalAnalyzer.EventType
import com.offtime.app.data.IntervalAnalyzer.RawEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class IntervalAnalyzerTest {

    private val zone = ZoneId.of("Europe/Warsaw")

    private fun ts(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun standardOvernightSleepIsDetectedAsNight() {
        val lock = ts(2026, 12, 26, 23, 30)
        val unlock = ts(2026, 12, 27, 7, 0)
        val dayLock = ts(2026, 12, 27, 10, 0)
        val dayUnlock = ts(2026, 12, 27, 10, 45)
        val now = ts(2026, 12, 27, 12, 0)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(lock, EventType.KEYGUARD_SHOWN),
                RawEvent(unlock, EventType.KEYGUARD_HIDDEN),
                RawEvent(dayLock, EventType.KEYGUARD_SHOWN),
                RawEvent(dayUnlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertNotNull(summary.nightInterval)
        assertEquals(lock, summary.nightInterval?.startMillis)
        assertEquals(unlock, summary.nightInterval?.endMillis)
        assertEquals(dayLock, summary.lastInterval?.startMillis)
        assertEquals(dayUnlock, summary.lastInterval?.endMillis)
        assertFalse(summary.usedScreenFallback)
    }

    @Test
    fun morningLockGapOutsideMidpointWindowIsNotNight() {
        // Morning gap 09:00-12:00 has midpoint 10:30, which is outside 22:00-09:00
        val lock = ts(2026, 12, 27, 9, 0)
        val unlock = ts(2026, 12, 27, 12, 0)
        val now = ts(2026, 12, 27, 12, 30)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(lock, EventType.KEYGUARD_SHOWN),
                RawEvent(unlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertNull(summary.nightInterval)
        assertEquals(lock, summary.lastInterval?.startMillis)
        assertEquals(unlock, summary.lastInterval?.endMillis)
    }

    @Test
    fun lateSleepWithMidpointInsideWindowIsDetectedAsNight() {
        // 02:00-11:00 has midpoint 06:30, which IS inside 22:00-09:00
        val lock = ts(2026, 12, 27, 2, 0)
        val unlock = ts(2026, 12, 27, 11, 0)
        val now = ts(2026, 12, 27, 13, 0)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(lock, EventType.KEYGUARD_SHOWN),
                RawEvent(unlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertNotNull(summary.nightInterval)
        assertEquals(lock, summary.nightInterval?.startMillis)
        assertEquals(unlock, summary.nightInterval?.endMillis)
    }

    @Test
    fun briefLockScreenWakeupsWithoutUnlockAreIgnored() {
        val lock = ts(2026, 12, 27, 12, 0)
        val wake1 = ts(2026, 12, 27, 12, 20)
        val off1 = ts(2026, 12, 27, 12, 21)
        val unlock = ts(2026, 12, 27, 13, 15)
        val now = ts(2026, 12, 27, 13, 20)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(lock, EventType.KEYGUARD_SHOWN),
                RawEvent(wake1, EventType.SCREEN_INTERACTIVE),
                RawEvent(off1, EventType.SCREEN_NON_INTERACTIVE),
                RawEvent(unlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertEquals(1, summary.recent24h.size)
        assertEquals(lock, summary.lastInterval?.startMillis)
        assertEquals(unlock, summary.lastInterval?.endMillis)
        assertEquals(75L * 60_000L, summary.lastInterval?.durationMillis)
    }

    @Test
    fun lastIntervalRespectsMinThreshold() {
        val longLock = ts(2026, 12, 27, 10, 0)
        val longUnlock = ts(2026, 12, 27, 10, 25)
        val shortLock = ts(2026, 12, 27, 11, 0)
        val shortUnlock = ts(2026, 12, 27, 11, 4)
        val now = ts(2026, 12, 27, 11, 10)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(longLock, EventType.KEYGUARD_SHOWN),
                RawEvent(longUnlock, EventType.KEYGUARD_HIDDEN),
                RawEvent(shortLock, EventType.KEYGUARD_SHOWN),
                RawEvent(shortUnlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertEquals(longLock, summary.lastInterval?.startMillis)
        assertEquals(longUnlock, summary.lastInterval?.endMillis)
        assertEquals(2, summary.recent24h.size)
    }

    @Test
    fun lateEveningBeforeSleepingFallsBackToPreviousNight() {
        val prevLock = ts(2026, 12, 26, 23, 0)
        val prevUnlock = ts(2026, 12, 27, 7, 0)
        val shortTonightLock = ts(2026, 12, 27, 22, 10)
        val shortTonightUnlock = ts(2026, 12, 27, 22, 25)
        val now = ts(2026, 12, 27, 23, 15)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(prevLock, EventType.KEYGUARD_SHOWN),
                RawEvent(prevUnlock, EventType.KEYGUARD_HIDDEN),
                RawEvent(shortTonightLock, EventType.KEYGUARD_SHOWN),
                RawEvent(shortTonightUnlock, EventType.KEYGUARD_HIDDEN)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertNotNull(summary.nightInterval)
        assertEquals(prevLock, summary.nightInterval?.startMillis)
        assertEquals(prevUnlock, summary.nightInterval?.endMillis)
    }

    @Test
    fun fallbackToScreenEventsWhenNoKeyguardEventsExist() {
        val off = ts(2026, 12, 27, 1, 0)
        val on = ts(2026, 12, 27, 8, 0)
        val now = ts(2026, 12, 27, 9, 0)

        val summary = IntervalAnalyzer.analyze(
            events = listOf(
                RawEvent(off, EventType.SCREEN_NON_INTERACTIVE),
                RawEvent(on, EventType.SCREEN_INTERACTIVE)
            ),
            nowMillis = now,
            minLastMinutes = 10,
            nightStartHour = 22,
            nightEndHour = 9,
            zoneId = zone
        )

        assertTrue(summary.usedScreenFallback)
        assertNotNull(summary.nightInterval)
        assertEquals(off, summary.nightInterval?.startMillis)
        assertEquals(on, summary.nightInterval?.endMillis)
    }
}
