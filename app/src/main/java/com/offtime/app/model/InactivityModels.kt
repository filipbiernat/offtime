package com.offtime.app.model

data class LockInterval(
    val startMillis: Long,
    val endMillis: Long
) {
    val durationMillis: Long
        get() = (endMillis - startMillis).coerceAtLeast(0L)

    val midpointMillis: Long
        get() = startMillis + (endMillis - startMillis) / 2L
}

data class OfftimeSummary(
    val nightInterval: LockInterval?,
    val lastInterval: LockInterval?,
    val recent24h: List<LockInterval>,
    val hasPermission: Boolean,
    val usedScreenFallback: Boolean = false
)
