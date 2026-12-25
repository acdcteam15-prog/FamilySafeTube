package com.example.familysafetube

import java.time.DayOfWeek

/** What the - and + buttons in Settings do. Every result is valid, so it can be stored at once (pure, unit-tested). */
object SettingsSteps {
    const val LIMIT_MIN = 5
    const val LIMIT_MAX = 600
    private const val LIMIT_STEP = 5
    private const val TIME_STEP = 15
    private const val DAY = 24 * 60

    /** To the next multiple of [step] in the direction pressed: 32 + 5 -> 35, 32 - 5 -> 30. */
    private fun next(value: Int, up: Boolean, step: Int): Int =
        if (up) Math.floorDiv(value, step) * step + step else Math.floorDiv(value - 1, step) * step

    /** The daily limit in minutes. */
    fun limit(value: Int, up: Boolean): Int = next(value, up, LIMIT_STEP).coerceIn(LIMIT_MIN, LIMIT_MAX)

    /** One mode's own limit; 0 = no limit, one step below the smallest. */
    fun modeLimit(value: Int, up: Boolean): Int = next(value.coerceAtLeast(0), up, LIMIT_STEP).coerceIn(0, LIMIT_MAX)

    /** A time of day in minutes; goes round midnight. */
    fun time(value: Int, up: Boolean): Int = Math.floorMod(next(value, up, TIME_STEP), DAY)

    fun volume(value: Int, up: Boolean): Int =
        next(value, up, VolumeRules.STEP).coerceIn(VolumeRules.MIN_PERCENT, VolumeRules.NO_LIMIT)

    /** Ticks or unticks a weekend day; the last one stays (a weekend needs a day). */
    fun toggleDay(days: Set<DayOfWeek>, day: DayOfWeek): Set<DayOfWeek> {
        val next = if (day in days) days - day else days + day
        return next.ifEmpty { days }
    }
}
