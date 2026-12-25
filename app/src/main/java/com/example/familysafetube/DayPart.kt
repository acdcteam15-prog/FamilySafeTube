package com.example.familysafetube

/** The part of the day, for the greeting and the sky on the home screen. */
enum class DayPart {
    MORNING, DAY, EVENING, NIGHT;

    companion object {
        fun of(hour: Int): DayPart = when (hour) {
            in 5..11 -> MORNING
            in 12..16 -> DAY
            in 17..19 -> EVENING
            else -> NIGHT
        }
    }
}
