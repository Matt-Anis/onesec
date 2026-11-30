package com.mattanis.onesec.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormattingTest {

    @Test
    fun formatCompactHandlesSecondsAndMinutes() {
        assertEquals("0s", DurationFormatting.formatCompact(0))
        assertEquals("0s", DurationFormatting.formatCompact(-5))
        assertEquals("10s", DurationFormatting.formatCompact(10))
        assertEquals("30s", DurationFormatting.formatCompact(30))
        assertEquals("1m", DurationFormatting.formatCompact(60))
        assertEquals("1m 30s", DurationFormatting.formatCompact(90))
        assertEquals("5m", DurationFormatting.formatCompact(300))
    }

    @Test
    fun formatVerboseUsesNaturalSingularAndPluralUnits() {
        assertEquals("1 second", DurationFormatting.formatVerbose(1))
        assertEquals("30 seconds", DurationFormatting.formatVerbose(30))
        assertEquals("1 minute", DurationFormatting.formatVerbose(60))
        assertEquals("2 minutes", DurationFormatting.formatVerbose(120))
        assertEquals("1m 15s", DurationFormatting.formatVerbose(75))
    }

    @Test
    fun clampEnforcesConfiguredBounds() {
        assertEquals(DurationFormatting.MIN_PAUSE_SECONDS, DurationFormatting.clamp(0))
        assertEquals(DurationFormatting.MIN_PAUSE_SECONDS, DurationFormatting.clamp(3))
        assertEquals(45, DurationFormatting.clamp(45))
        assertEquals(DurationFormatting.MAX_PAUSE_SECONDS, DurationFormatting.clamp(999))
    }

    @Test
    fun stepByRespectsBoundsAndIncrements() {
        assertEquals(35, DurationFormatting.stepBy(30, 5))
        assertEquals(25, DurationFormatting.stepBy(30, -5))
        assertEquals(DurationFormatting.MIN_PAUSE_SECONDS, DurationFormatting.stepBy(5, -5))
        assertEquals(DurationFormatting.MAX_PAUSE_SECONDS, DurationFormatting.stepBy(300, 5))
    }
}
