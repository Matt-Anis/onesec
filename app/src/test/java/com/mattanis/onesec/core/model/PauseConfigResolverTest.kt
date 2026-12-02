package com.mattanis.onesec.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PauseConfigResolverTest {

    @Test
    fun resolvesGlobalDelayWhenNoCustomOverride() {
        val state = OneSecState(
            settings = PauseSettings(globalDelaySeconds = 30),
            guardedApps = mapOf(
                "com.instagram.android" to GuardedAppConfig(
                    packageName = "com.instagram.android",
                    enabled = true,
                    customDelaySeconds = null,
                ),
            ),
        )
        assertEquals(30, PauseConfigResolver.resolveEffectiveDelaySeconds("com.instagram.android", state))
    }

    @Test
    fun resolvesPerAppCustomDelayOverGlobalDefault() {
        val state = OneSecState(
            settings = PauseSettings(globalDelaySeconds = 30),
            guardedApps = mapOf(
                "com.instagram.android" to GuardedAppConfig(
                    packageName = "com.instagram.android",
                    enabled = true,
                    customDelaySeconds = 45,
                ),
            ),
        )
        assertEquals(45, PauseConfigResolver.resolveEffectiveDelaySeconds("com.instagram.android", state))
    }

    @Test
    fun returnsNullWhenGuardingDisabledOrAppNotGuarded() {
        val disabledGlobally = OneSecState(
            settings = PauseSettings(guardingEnabled = false),
            guardedApps = mapOf(
                "com.instagram.android" to GuardedAppConfig("com.instagram.android", enabled = true),
            ),
        )
        assertNull(PauseConfigResolver.resolveEffectiveDelaySeconds("com.instagram.android", disabledGlobally))

        val appDisabled = OneSecState(
            settings = PauseSettings(guardingEnabled = true),
            guardedApps = mapOf(
                "com.instagram.android" to GuardedAppConfig("com.instagram.android", enabled = false, customDelaySeconds = 20),
            ),
        )
        assertNull(PauseConfigResolver.resolveEffectiveDelaySeconds("com.instagram.android", appDisabled))
        assertNull(PauseConfigResolver.resolveEffectiveDelaySeconds("com.unknown.app", appDisabled))
    }

    @Test
    fun statsComputesTotalAndMindfulExitRate() {
        assertEquals(0, InterceptionStats().mindfulExitRatePercent)
        val stats = InterceptionStats(mindfulExits = 3, continuedSessions = 1)
        assertEquals(4, stats.totalInterceptions)
        assertEquals(75, stats.mindfulExitRatePercent)
    }

    @Test
    fun formatsCooldownLabelsCleanly() {
        assertEquals(1, PauseConfigResolver.clampCooldownMinutes(0))
        assertEquals("1 min", PauseConfigResolver.formatCooldownLabel(1))
        assertEquals("5 min", PauseConfigResolver.formatCooldownLabel(5))
        assertEquals("Off", PauseConfigResolver.formatSessionRecheckLabel(enabled = false, minutes = 5))
        assertEquals("10 min", PauseConfigResolver.formatSessionRecheckLabel(enabled = true, minutes = 10))
    }

    @Test
    fun clampsAndFormatsReopenGraceSeconds() {
        assertEquals(0, PauseConfigResolver.clampReopenGraceSeconds(-5))
        assertEquals(60, PauseConfigResolver.clampReopenGraceSeconds(120))
        assertEquals(20, PauseConfigResolver.stepReopenGraceSeconds(15, 5))
        assertEquals(0, PauseConfigResolver.stepReopenGraceSeconds(0, -5))
        assertEquals("Always", PauseConfigResolver.formatReopenGraceChip(0))
        assertEquals("15s", PauseConfigResolver.formatReopenGraceChip(15))
        assertEquals("1m", PauseConfigResolver.formatReopenGraceChip(60))
        assertEquals("Always check", PauseConfigResolver.formatReopenGraceVerbose(0))
        assertEquals("15 seconds", PauseConfigResolver.formatReopenGraceVerbose(15))
        assertEquals("1 minute", PauseConfigResolver.formatReopenGraceVerbose(60))
    }
}
