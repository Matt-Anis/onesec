package com.mattanis.onesec.feature.interception

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterceptionRitualTest {

    @Test
    fun liquidFillStartsSlowAndAcceleratesTowardCompletion() {
        val start = InterceptionRitual.snapshot(totalDelaySeconds = 30, elapsedMs = 0L)
        val quarter = InterceptionRitual.snapshot(totalDelaySeconds = 30, elapsedMs = 7_500L)
        val half = InterceptionRitual.snapshot(totalDelaySeconds = 30, elapsedMs = 15_000L)
        val threeQuarters = InterceptionRitual.snapshot(totalDelaySeconds = 30, elapsedMs = 22_500L)
        val done = InterceptionRitual.snapshot(totalDelaySeconds = 30, elapsedMs = 30_000L)

        assertEquals(0f, start.liquidFillProgress, 0.0001f)
        assertFalse(start.isComplete)

        // Slow start: at 50% real time, visual fill is under 22%
        assertTrue(quarter.liquidFillProgress < 0.06f)
        assertTrue(half.liquidFillProgress < 0.22f)

        // Second half covers significantly more visual fill than the first half
        val firstHalfGain = half.liquidFillProgress - start.liquidFillProgress
        val secondHalfGain = done.liquidFillProgress - half.liquidFillProgress
        assertTrue(secondHalfGain > firstHalfGain * 3f)

        // Final quarter accelerates fastest
        val finalQuarterGain = done.liquidFillProgress - threeQuarters.liquidFillProgress
        assertTrue(finalQuarterGain > 0.45f)

        assertEquals(1f, done.liquidFillProgress, 0.0001f)
        assertTrue(done.isComplete)
    }

    @Test
    fun waveEnvelopeSettlesAtEmptyAndFull() {
        assertEquals(0f, InterceptionRitual.waveEnvelope(0f), 0.0001f)
        assertTrue(InterceptionRitual.waveEnvelope(0.5f) > 0.99f)
        assertEquals(0f, InterceptionRitual.waveEnvelope(1f), 0.0001f)
    }
}
