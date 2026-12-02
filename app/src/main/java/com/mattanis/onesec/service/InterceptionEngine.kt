package com.mattanis.onesec.service

import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface InterceptionDecision {
    data object Ignore : InterceptionDecision
    data class Intercept(
        val packageName: String,
        val delaySeconds: Int,
    ) : InterceptionDecision
}

data class ActiveSessionWindow(
    val packageName: String,
    val expiresAtMs: Long,
)

class InterceptionEngine(
    private val selfPackageName: String,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val approvedCooldownUntilMs = HashMap<String, Long>()
    private var singleSessionAllowedPackage: String? = null
    private var currentForegroundPackage: String? = null
    private var activeInterceptionPackage: String? = null
    private var activeInterceptionStartedAtMs: Long = 0L

    private val _activeSessionWindow = MutableStateFlow<ActiveSessionWindow?>(null)
    val activeSessionWindow: StateFlow<ActiveSessionWindow?> = _activeSessionWindow.asStateFlow()

    @Synchronized
    fun onForegroundPackageChanged(
        packageName: String?,
        state: OneSecState,
        transientPackages: Set<String> = DEFAULT_TRANSIENT_PACKAGES,
    ): InterceptionDecision {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isEmpty()) return InterceptionDecision.Ignore

        // Ignore our own UI and transient overlays (SystemUI, IME keyboards)
        // without disturbing the active foreground session or its timer.
        if (pkg == selfPackageName || pkg in transientPackages) {
            return InterceptionDecision.Ignore
        }

        val now = clockMs()
        currentForegroundPackage = pkg

        // Leaving a single-session allowed app (cooldown == 0) clears the one-shot pass.
        if (singleSessionAllowedPackage != null && singleSessionAllowedPackage != pkg) {
            singleSessionAllowedPackage = null
        }

        // Prevent duplicate launches while an interception for this app is already showing.
        if (activeInterceptionPackage == pkg) {
            if (now - activeInterceptionStartedAtMs < ACTIVE_INTERCEPTION_STALE_MS) {
                return InterceptionDecision.Ignore
            }
            activeInterceptionPackage = null
        } else if (activeInterceptionPackage != null) {
            activeInterceptionPackage = null
        }

        // Already allowed for the current uninterrupted stay when session re-check is off.
        if (singleSessionAllowedPackage == pkg) {
            _activeSessionWindow.value = null
            return InterceptionDecision.Ignore
        }

        // Check active timed session re-check window.
        val cooldownExpiry = approvedCooldownUntilMs[pkg]
        if (cooldownExpiry != null) {
            if (!state.settings.sessionRecheckEnabled) {
                approvedCooldownUntilMs.remove(pkg)
                singleSessionAllowedPackage = pkg
                _activeSessionWindow.value = null
                return InterceptionDecision.Ignore
            }
            if (now < cooldownExpiry) {
                _activeSessionWindow.value = ActiveSessionWindow(
                    packageName = pkg,
                    expiresAtMs = cooldownExpiry,
                )
                return InterceptionDecision.Ignore
            } else {
                approvedCooldownUntilMs.remove(pkg)
            }
        }

        // User moved to an app without an active timed session window; stop any prior timer.
        if (_activeSessionWindow.value?.packageName != pkg) {
            _activeSessionWindow.value = null
        }

        val delaySeconds = PauseConfigResolver.resolveEffectiveDelaySeconds(pkg, state)
            ?: return InterceptionDecision.Ignore

        activeInterceptionPackage = pkg
        activeInterceptionStartedAtMs = now
        _activeSessionWindow.value = null
        return InterceptionDecision.Intercept(
            packageName = pkg,
            delaySeconds = delaySeconds,
        )
    }

    @Synchronized
    fun onSessionWindowExpired(
        packageName: String,
        state: OneSecState,
    ): InterceptionDecision {
        if (!state.settings.sessionRecheckEnabled) {
            approvedCooldownUntilMs.remove(packageName)
            if (currentForegroundPackage == packageName) {
                singleSessionAllowedPackage = packageName
            }
            if (_activeSessionWindow.value?.packageName == packageName) {
                _activeSessionWindow.value = null
            }
            return InterceptionDecision.Ignore
        }

        val now = clockMs()
        if (currentForegroundPackage != packageName) {
            if (_activeSessionWindow.value?.packageName == packageName) {
                _activeSessionWindow.value = null
            }
            return InterceptionDecision.Ignore
        }

        if (activeInterceptionPackage == packageName) {
            return InterceptionDecision.Ignore
        }

        val expiry = approvedCooldownUntilMs[packageName]
        if (expiry != null && now < expiry) {
            return InterceptionDecision.Ignore
        }

        approvedCooldownUntilMs.remove(packageName)
        if (_activeSessionWindow.value?.packageName == packageName) {
            _activeSessionWindow.value = null
        }

        val delaySeconds = PauseConfigResolver.resolveEffectiveDelaySeconds(packageName, state)
            ?: return InterceptionDecision.Ignore

        activeInterceptionPackage = packageName
        activeInterceptionStartedAtMs = now
        return InterceptionDecision.Intercept(
            packageName = packageName,
            delaySeconds = delaySeconds,
        )
    }

    @Synchronized
    fun onSettingsChanged(settings: PauseSettings) {
        if (!settings.guardingEnabled) {
            activeInterceptionPackage = null
            _activeSessionWindow.value = null
        }
        if (!settings.sessionRecheckEnabled) {
            val activePkg = currentForegroundPackage
            if (activePkg != null && approvedCooldownUntilMs.containsKey(activePkg)) {
                singleSessionAllowedPackage = activePkg
            }
            approvedCooldownUntilMs.clear()
            _activeSessionWindow.value = null
        }
    }

    @Synchronized
    fun onUserContinued(packageName: String, settings: PauseSettings) {
        onUserContinued(
            packageName = packageName,
            sessionRecheckEnabled = settings.sessionRecheckEnabled,
            cooldownMinutes = settings.cooldownMinutes,
        )
    }

    @Synchronized
    fun onUserContinued(
        packageName: String,
        sessionRecheckEnabled: Boolean,
        cooldownMinutes: Int,
    ) {
        val now = clockMs()
        if (activeInterceptionPackage == packageName) {
            activeInterceptionPackage = null
        }
        currentForegroundPackage = packageName
        if (sessionRecheckEnabled) {
            val clampedCooldown = PauseConfigResolver.clampCooldownMinutes(cooldownMinutes)
            val expiresAt = now + clampedCooldown * 60_000L
            approvedCooldownUntilMs[packageName] = expiresAt
            singleSessionAllowedPackage = null
            _activeSessionWindow.value = ActiveSessionWindow(
                packageName = packageName,
                expiresAtMs = expiresAt,
            )
        } else {
            approvedCooldownUntilMs.remove(packageName)
            singleSessionAllowedPackage = packageName
            _activeSessionWindow.value = null
        }
    }

    @Synchronized
    fun onUserLeft(packageName: String) {
        if (activeInterceptionPackage == packageName) {
            activeInterceptionPackage = null
        }
        if (singleSessionAllowedPackage == packageName) {
            singleSessionAllowedPackage = null
        }
        if (currentForegroundPackage == packageName) {
            currentForegroundPackage = null
        }
        approvedCooldownUntilMs.remove(packageName)
        if (_activeSessionWindow.value?.packageName == packageName) {
            _activeSessionWindow.value = null
        }
    }

    @Synchronized
    fun onInterceptionDismissed(packageName: String) {
        if (activeInterceptionPackage == packageName) {
            activeInterceptionPackage = null
        }
    }

    @Synchronized
    fun onScreenOff(resetCooldownOnScreenOff: Boolean) {
        activeInterceptionPackage = null
        _activeSessionWindow.value = null
        if (resetCooldownOnScreenOff) {
            singleSessionAllowedPackage = null
            currentForegroundPackage = null
            approvedCooldownUntilMs.clear()
        }
    }

    @Synchronized
    fun remainingCooldownMs(packageName: String): Long {
        val expiry = approvedCooldownUntilMs[packageName] ?: return 0L
        val remaining = expiry - clockMs()
        if (remaining <= 0L) {
            approvedCooldownUntilMs.remove(packageName)
            return 0L
        }
        return remaining
    }

    companion object {
        private const val ACTIVE_INTERCEPTION_STALE_MS: Long = 10 * 60_000L

        val DEFAULT_TRANSIENT_PACKAGES: Set<String> = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
        )
    }
}
