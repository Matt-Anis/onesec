package com.mattanis.onesec.service

import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InterceptionEngineTest {

    private var nowMs: Long = 10_000L

    private fun createEngine(): InterceptionEngine =
        InterceptionEngine(
            selfPackageName = "com.mattanis.onesec",
            clockMs = { nowMs },
        )

    private fun guardedState(
        globalDelay: Int = 30,
        sessionRecheckEnabled: Boolean = true,
        cooldownMinutes: Int = 5,
        reopenGraceSeconds: Int = PauseSettings.DEFAULT_REOPEN_GRACE_SECONDS,
        guardingEnabled: Boolean = true,
    ): OneSecState = OneSecState(
        settings = PauseSettings(
            globalDelaySeconds = globalDelay,
            sessionRecheckEnabled = sessionRecheckEnabled,
            cooldownMinutes = cooldownMinutes,
            reopenGraceSeconds = reopenGraceSeconds,
            guardingEnabled = guardingEnabled,
        ),
        guardedApps = mapOf(
            "com.instagram.android" to GuardedAppConfig(
                packageName = "com.instagram.android",
                enabled = true,
                customDelaySeconds = null,
            ),
            "com.google.android.youtube" to GuardedAppConfig(
                packageName = "com.google.android.youtube",
                enabled = true,
                customDelaySeconds = 15,
            ),
        ),
    )

    @Test
    fun interceptsGuardedAppAndIgnoresDuplicateWindowEventsWhileActive() {
        val engine = createEngine()
        val state = guardedState()

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        nowMs += 200L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.mattanis.onesec", state),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.systemui", state),
        )
    }

    @Test
    fun reTriggersWhileStayingContinuouslyInAppAfterSessionWindowExpires() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 1)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        val scheduled = engine.activeSessionWindow.value
        assertNotNull(scheduled)
        assertEquals("com.instagram.android", scheduled!!.packageName)
        assertEquals(nowMs + 60_000L, scheduled.expiresAtMs)

        // Before expiry, timer callback and window events do not re-trigger
        nowMs += 30_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onSessionWindowExpired("com.instagram.android", state),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )

        // At expiry, even if the user never left Instagram, timer re-triggers pause
        nowMs += 30_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onSessionWindowExpired("com.instagram.android", state),
        )
        assertNull(engine.activeSessionWindow.value)
    }

    @Test
    fun cancelsActiveTimerOnAppSwitchAndReArmsOnReturnWithinReopenGrace() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5, reopenGraceSeconds = 15)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)
        assertNotNull(engine.activeSessionWindow.value)

        // Leaving to launcher cancels active session timer
        nowMs += 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state),
        )
        assertNull(engine.activeSessionWindow.value)

        // Returning within 15s re-open grace skips pause and re-arms remaining 5m session timer
        nowMs += 5_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        assertNotNull(engine.activeSessionWindow.value)

        // Once the original 5m window elapses while back in Instagram, it re-triggers
        nowMs += 235_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onSessionWindowExpired("com.instagram.android", state),
        )
    }

    @Test
    fun reTriggersOnReturnAfterReopenGraceExpiresEvenWithSessionRecheckOffOrUnexpired() {
        val engine = createEngine()
        val state = guardedState(
            sessionRecheckEnabled = true,
            cooldownMinutes = 5,
            reopenGraceSeconds = 15,
        )

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        // Leave to Home
        nowMs += 30_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state),
        )

        // Wait 16 seconds (> 15s grace) -> re-opening triggers pause again
        nowMs += 16_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }

    @Test
    fun zeroReopenGraceAlwaysReTriggersAfterLeavingApp() {
        val engine = createEngine()
        val state = guardedState(
            sessionRecheckEnabled = false,
            reopenGraceSeconds = 0,
        )

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        // Leave to launcher for just 1 second -> always checks again
        nowMs += 5_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state),
        )
        nowMs += 1_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }

    @Test
    fun reopenGraceDoesNotBypassExpiredSessionRecheckWindow() {
        val engine = createEngine()
        val state = guardedState(
            sessionRecheckEnabled = true,
            cooldownMinutes = 1,
            reopenGraceSeconds = 30,
        )

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        // Leave at 55s, come back 10s later (within 30s grace, but past 60s session window)
        nowMs += 55_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state),
        )
        nowMs += 10_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }

    @Test
    fun disabledSessionRecheckAllowsUninterruptedStayAndHonorsReopenGrace() {
        val engine = createEngine()
        val state = guardedState(
            sessionRecheckEnabled = false,
            cooldownMinutes = 5,
            reopenGraceSeconds = 15,
        )
        val transientWithIme = InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES + "com.google.android.inputmethod.latin"

        assertEquals(
            InterceptionDecision.Intercept("com.google.android.youtube", 15),
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
        engine.onUserContinued("com.google.android.youtube", state.settings)
        assertNull(engine.activeSessionWindow.value)

        // Staying inside the app never re-triggers
        nowMs += 30 * 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onSessionWindowExpired("com.google.android.youtube", state),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.inputmethod.latin", state, transientWithIme),
        )

        // Leaving and returning within 15s grace skips the pause
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state, transientWithIme),
        )
        nowMs += 10_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )

        // Leaving for more than 15s triggers pause on re-open
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state, transientWithIme),
        )
        nowMs += 20_000L
        assertEquals(
            InterceptionDecision.Intercept("com.google.android.youtube", 15),
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
    }

    @Test
    fun disablingSessionRecheckMidSessionCancelsTimerAndPreventsReTrigger() {
        val engine = createEngine()
        val enabledState = guardedState(sessionRecheckEnabled = true, cooldownMinutes = 1)
        val disabledState = guardedState(sessionRecheckEnabled = false, cooldownMinutes = 1)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", enabledState),
        )
        engine.onUserContinued("com.instagram.android", enabledState.settings)
        assertNotNull(engine.activeSessionWindow.value)

        // User disables session re-check in Settings
        engine.onSettingsChanged(disabledState.settings)
        assertNull(engine.activeSessionWindow.value)

        // Even after the old 1m deadline elapses, staying in Instagram does NOT re-trigger
        nowMs += 5 * 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onSessionWindowExpired("com.instagram.android", disabledState),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", disabledState),
        )
    }

    @Test
    fun screenOffWithoutResetPreservesSessionWhenRecheckDisabled() {
        val engine = createEngine()
        val state = guardedState(sessionRecheckEnabled = false)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        engine.onScreenOff(resetCooldownOnScreenOff = false)
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }

    @Test
    fun userLeaveDoesNotGrantReopenGraceAndScreenOffResetsSessions() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5, reopenGraceSeconds = 30)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserLeft("com.instagram.android")

        // Returning just 2 seconds after mindful exit STILL intercepts (no grace granted)
        nowMs += 2_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", state.settings)

        engine.onScreenOff(resetCooldownOnScreenOff = true)
        assertNull(engine.activeSessionWindow.value)
        assertEquals(0L, engine.remainingCooldownMs("com.instagram.android"))
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }
}
