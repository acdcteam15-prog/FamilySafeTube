package com.example.familysafetube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class SettingsStepsTest {
    @Test fun limit_goesToRoundNumbers_andStaysInRange() {
        assertEquals(35, SettingsSteps.limit(30, true)); assertEquals(25, SettingsSteps.limit(30, false))
        assertEquals(35, SettingsSteps.limit(32, true)); assertEquals(30, SettingsSteps.limit(32, false))
        assertEquals(5, SettingsSteps.limit(5, false)); assertEquals(5, SettingsSteps.limit(1, true))
        assertEquals(600, SettingsSteps.limit(600, true))
    }

    @Test fun modeLimit_zeroMeansNoLimit() {
        assertEquals(0, SettingsSteps.modeLimit(5, false)); assertEquals(5, SettingsSteps.modeLimit(0, true))
        assertEquals(0, SettingsSteps.modeLimit(0, false)); assertEquals(5, SettingsSteps.modeLimit(-3, true))
    }

    @Test fun time_goesRoundMidnight() {
        assertEquals(0, SettingsSteps.time(23 * 60 + 45, true)); assertEquals(23 * 60 + 45, SettingsSteps.time(0, false))
        assertEquals(20 * 60 + 15, SettingsSteps.time(20 * 60 + 7, true)); assertEquals(20 * 60, SettingsSteps.time(20 * 60 + 7, false))
    }

    @Test fun volume_isBetweenTheSmallestAndNoLimit() {
        assertEquals(90, SettingsSteps.volume(100, false)); assertEquals(100, SettingsSteps.volume(100, true))
        assertEquals(20, SettingsSteps.volume(20, false))
    }

    @Test fun volumeRules_neverSilent_neverAboveTheLimit() {
        assertEquals(15, VolumeRules.maxStep(15, 100)); assertEquals(7, VolumeRules.maxStep(15, 50))
        assertEquals(1, VolumeRules.maxStep(3, 20)); assertEquals(3, VolumeRules.maxStep(15, 20))
    }

    @Test fun lastWeekendDay_stays() {
        val sat = setOf(DayOfWeek.SATURDAY)
        assertEquals(sat, SettingsSteps.toggleDay(sat, DayOfWeek.SATURDAY))
        assertEquals(sat + DayOfWeek.FRIDAY, SettingsSteps.toggleDay(sat, DayOfWeek.FRIDAY))
    }

    @Test fun arabicKeyboardDigits_countAsDigits() {
        assertEquals("1234", Digits.latin("١٢٣٤")); assertEquals("12", Digits.latin("12")); assertEquals("5", Digits.latin(" ۵x"))
    }

    @Test fun dayParts() {
        assertEquals(DayPart.NIGHT, DayPart.of(4)); assertEquals(DayPart.MORNING, DayPart.of(5)); assertEquals(DayPart.DAY, DayPart.of(12))
        assertEquals(DayPart.EVENING, DayPart.of(17)); assertEquals(DayPart.NIGHT, DayPart.of(20)); assertEquals(DayPart.NIGHT, DayPart.of(0))
    }

    @Test fun gridFit_fillsTheSpace_andAlwaysFits() {
        assertEquals(1, GridFit.of(3, 200f, 700f, 12f).columns); assertEquals(3, GridFit.of(3, 700f, 200f, 12f).columns)
        assertEquals(2, GridFit.of(4, 330f, 400f, 12f).columns)
        for (n in 1..12) for ((w, h) in listOf(328f to 500f, 800f to 300f, 360f to 90f)) {
            val g = GridFit.of(n, w, h, 6f); val rows = (n + g.columns - 1) / g.columns
            assertTrue(g.side * g.columns + 6f * (g.columns - 1) <= w + 0.5f)
            assertTrue(g.side * rows + 6f * (rows - 1) <= h + 0.5f)
        }
    }

    @Test fun voiceTimeout_isLongerThanTheSpeech() {
        assertTrue(VoiceTimeout.ms("كلب", 1f) >= 5_000L)
        assertTrue(VoiceTimeout.ms("a".repeat(60), 0.6f) > VoiceTimeout.ms("a".repeat(60), 1.5f))
    }
}
