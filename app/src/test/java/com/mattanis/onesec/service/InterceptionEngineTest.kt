package com.mattanis.onesec.service

import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseSettings
import org.junit.Assert.assertEquals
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
        cooldownMinutes: Int = 5,
        guardingEnabled: Boolean = true,
    ): OneSecState = OneSecState(
        settings = PauseSettings(
            globalDelaySeconds = globalDelay,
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
        // Duplicate accessibility events for the same launch should not re-trigger
        nowMs += 200L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        // Own package & system UI are ignored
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
    fun grantsCooldownAfterUserContinuesAndReTriggersAfterExpiry() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", cooldownMinutes = 5)

        // Switching away and returning within 5 minutes does not re-trigger
        nowMs += 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.android.launcher", state),
        )
        nowMs += 60_000L
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )

        // After 5 minutes expire, re-entering intercepts again
        nowMs += 4 * 60_000L
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }

    @Test
    fun zeroCooldownAllowsCurrentStayButReTriggersAfterLeavingApp() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 0)
        val transientWithIme = InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES + "com.google.android.inputmethod.latin"

        assertEquals(
            InterceptionDecision.Intercept("com.google.android.youtube", 15),
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
        engine.onUserContinued("com.google.android.youtube", cooldownMinutes = 0)

        // Immediate focus back on YouTube and keyboard popups stay allowed
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.inputmethod.latin", state, transientWithIme),
        )
        assertEquals(
            InterceptionDecision.Ignore,
            engine.onForegroundPackageChanged("com.google.android.youtube", state, transientWithIme),
        )

        // Going Home ends the single session; reopening YouTube intercepts immediately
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
    fun userLeaveDoesNotGrantCooldownAndScreenOffResetsCooldowns() {
        val engine = createEngine()
        val state = guardedState(cooldownMinutes = 5)

        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserLeft("com.instagram.android")

        // Trying again immediately after leaving intercepts again
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
        engine.onUserContinued("com.instagram.android", cooldownMinutes = 5)

        // Screen off with reset enabled clears active cooldown
        engine.onScreenOff(resetCooldownOnScreenOff = true)
        assertEquals(0L, engine.remainingCooldownMs("com.instagram.android"))
        assertEquals(
            InterceptionDecision.Intercept("com.instagram.android", 30),
            engine.onForegroundPackageChanged("com.instagram.android", state),
        )
    }
}
