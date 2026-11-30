package com.mattanis.onesec.feature.interception

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterceptionRitualTest {

    @Test
    fun calculatesProgressAndRemainingSecondsAcrossCountdown() {
        val start = InterceptionRitual.snapshot("Instagram", totalDelaySeconds = 30, elapsedMs = 0L)
        assertEquals(30, start.remainingSeconds)
        assertEquals(0f, start.progress, 0.001f)
        assertFalse(start.isComplete)
        assertEquals("Take a quiet breath.", start.prompt)

        val mid = InterceptionRitual.snapshot("Instagram", totalDelaySeconds = 30, elapsedMs = 15_000L)
        assertEquals(15, mid.remainingSeconds)
        assertEquals(0.5f, mid.progress, 0.001f)
        assertFalse(mid.isComplete)

        val almostDone = InterceptionRitual.snapshot("Instagram", totalDelaySeconds = 30, elapsedMs = 29_900L)
        assertEquals(1, almostDone.remainingSeconds)
        assertFalse(almostDone.isComplete)

        val done = InterceptionRitual.snapshot("Instagram", totalDelaySeconds = 30, elapsedMs = 30_000L)
        assertEquals(0, done.remainingSeconds)
        assertEquals(1f, done.progress, 0.001f)
        assertTrue(done.isComplete)
        assertEquals("Still want to open Instagram?", done.prompt)
    }

    @Test
    fun rotatesWaitingPromptsWithoutOutOfBounds() {
        val p0 = InterceptionRitual.snapshot("YouTube", 60, 0L).prompt
        val p1 = InterceptionRitual.snapshot("YouTube", 60, 6_500L).prompt
        val p4 = InterceptionRitual.snapshot("YouTube", 60, 24_500L).prompt
        assertTrue(p0 != p1)
        assertEquals(p0, p4)
    }
}
