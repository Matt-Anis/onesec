package com.mattanis.onesec.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CooldownCountdownTest {

    @Test
    fun computesRemainingSecondsProgressAndUnlockState() {
        val start = CooldownCountdown.compute(elapsedMs = 0L, totalSeconds = 30)
        assertEquals(30, start.remainingSeconds)
        assertEquals(0f, start.progress, 0.001f)
        assertFalse(start.isUnlocked)

        val early = CooldownCountdown.compute(elapsedMs = 500L, totalSeconds = 30)
        assertEquals(30, early.remainingSeconds)
        assertFalse(early.isUnlocked)

        val halfway = CooldownCountdown.compute(elapsedMs = 15_000L, totalSeconds = 30)
        assertEquals(15, halfway.remainingSeconds)
        assertEquals(0.5f, halfway.progress, 0.001f)
        assertFalse(halfway.isUnlocked)

        val almostDone = CooldownCountdown.compute(elapsedMs = 29_900L, totalSeconds = 30)
        assertEquals(1, almostDone.remainingSeconds)
        assertFalse(almostDone.isUnlocked)

        val done = CooldownCountdown.compute(elapsedMs = 30_000L, totalSeconds = 30)
        assertEquals(0, done.remainingSeconds)
        assertEquals(1f, done.progress, 0.001f)
        assertTrue(done.isUnlocked)

        val pastDone = CooldownCountdown.compute(elapsedMs = 45_000L, totalSeconds = 30)
        assertEquals(0, pastDone.remainingSeconds)
        assertEquals(1f, pastDone.progress, 0.001f)
        assertTrue(pastDone.isUnlocked)
    }

    @Test
    fun detectsWeakeningGuardDelayChanges() {
        // Shortening from global 30s to custom 10s weakens protection
        assertTrue(
            CooldownCountdown.isWeakeningGuardDelay(
                currentCustomDelaySeconds = null,
                globalDelaySeconds = 30,
                nextCustomDelaySeconds = 10,
            ),
        )
        // Lengthening from global 30s to custom 45s strengthens protection (no cooldown)
        assertFalse(
            CooldownCountdown.isWeakeningGuardDelay(
                currentCustomDelaySeconds = null,
                globalDelaySeconds = 30,
                nextCustomDelaySeconds = 45,
            ),
        )
        // Turning off custom 45s override back to global 30s weakens protection
        assertTrue(
            CooldownCountdown.isWeakeningGuardDelay(
                currentCustomDelaySeconds = 45,
                globalDelaySeconds = 30,
                nextCustomDelaySeconds = null,
            ),
        )
        // Turning off custom 15s override back to global 30s strengthens protection
        assertFalse(
            CooldownCountdown.isWeakeningGuardDelay(
                currentCustomDelaySeconds = 15,
                globalDelaySeconds = 30,
                nextCustomDelaySeconds = null,
            ),
        )
    }
}
