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
        guardingEnabled: Boolean = true,
    ): OneSecState = OneSecState(
        settings = PauseSettings(
            globalDelaySeconds = globalDelay,
            sessionRecheckEnabled = sessionRecheckEnabled,
            cooldownMinutes = cooldownMinutes,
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

        // At expiry, even if the user never left Instagram, timer re-triggers pause!
        nowMs += 30_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onSessionWindowExpired("com.instagram.android", state),
        )
        assertNull(engine.activeSessionWindow.value)
    }

    @Test
    fun cancelsActiveTimerOnAppSwitchAndReArmsOnReturnBeforeExpiry() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5)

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

        // Returning before 5 minutes re-arms the remaining timer without intercepting
        nowMs += 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        assertNotNull(engine.activeSessionWindow.value)

        // Once 5 minutes elapse while back in Instagram, it re-triggers
        nowMs += 3 * 60_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onSessionWindowExpired("com.instagram.android", state),
        )
    }

    @Test
    fun disabledSessionRecheckAllowsUninterruptedStayAndNeverReTriggers() {
        val engine = createEngine()
        val state = guardedState(sessionRecheckEnabled = false, cooldownMinutes = 5)
        val transientWithIme = InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES + "com.google.android.inputmethod.latin"

        assertEquals(
            InterceptionDecision.Intercept("com.google.android.youtube", 15),
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
        engine.onUserContinued("com.google.android.youtube", state.settings)
        assertNull(engine.activeSessionWindow.value)

        // Even after a long time inside the app, no timer fires and window events are ignored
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

        // Going Home ends the current stay; reopening YouTube intercepts again
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state, transientWithIme),
        )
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
    fun userLeaveDoesNotGrantCooldownAndScreenOffResetsCooldowns() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserLeft("com.instagram.android")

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
