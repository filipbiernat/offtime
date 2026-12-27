package com.offtime.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.offtime.app.model.OfftimeSummary

object UsageStatsRepository {

    private const val FORTY_EIGHT_HOURS_MS = 48L * 60L * 60L * 1000L

    // Public UsageEvents.Event constants across API 26-36 (KEYGUARD_* became public in API 28).
    private const val EVENT_SCREEN_INTERACTIVE = 15
    private const val EVENT_SCREEN_NON_INTERACTIVE = 16
    private const val EVENT_KEYGUARD_SHOWN = 17
    private const val EVENT_KEYGUARD_HIDDEN = 18

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun loadSummary(context: Context, nowMillis: Long = System.currentTimeMillis()): OfftimeSummary {
        if (!hasUsageAccess(context)) {
            return OfftimeSummary(
                nightInterval = null,
                lastInterval = null,
                recent24h = emptyList(),
                hasPermission = false
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return OfftimeSummary(
                nightInterval = null,
                lastInterval = null,
                recent24h = emptyList(),
                hasPermission = true
            )

        val prefs = OfftimePrefs(context)
        val startMillis = nowMillis - FORTY_EIGHT_HOURS_MS
        val rawEvents = mutableListOf<IntervalAnalyzer.RawEvent>()

        val usageEvents = usm.queryEvents(startMillis, nowMillis)
        val event = UsageEvents.Event()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val mappedType = when (event.eventType) {
                EVENT_KEYGUARD_SHOWN -> IntervalAnalyzer.EventType.KEYGUARD_SHOWN
                EVENT_KEYGUARD_HIDDEN -> IntervalAnalyzer.EventType.KEYGUARD_HIDDEN
                EVENT_SCREEN_NON_INTERACTIVE -> IntervalAnalyzer.EventType.SCREEN_NON_INTERACTIVE
                EVENT_SCREEN_INTERACTIVE -> IntervalAnalyzer.EventType.SCREEN_INTERACTIVE
                else -> null
            }
            if (mappedType != null) {
                rawEvents.add(IntervalAnalyzer.RawEvent(event.timeStamp, mappedType))
            }
        }

        return IntervalAnalyzer.analyze(
            events = rawEvents,
            nowMillis = nowMillis,
            minLastMinutes = prefs.minLastMinutes,
            nightStartHour = prefs.nightStartHour,
            nightEndHour = prefs.nightEndHour
        )
    }
}
