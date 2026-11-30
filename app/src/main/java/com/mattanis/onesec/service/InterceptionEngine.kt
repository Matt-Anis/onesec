package com.mattanis.onesec.service

import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver

sealed interface InterceptionDecision {
    data object Ignore : InterceptionDecision
    data class Intercept(
        val packageName: String,
        val delaySeconds: Int,
    ) : InterceptionDecision
}

class InterceptionEngine(
    private val selfPackageName: String,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val approvedCooldownUntilMs = HashMap<String, Long>()
    private var singleSessionAllowedPackage: String? = null
    private var activeInterceptionPackage: String? = null
    private var activeInterceptionStartedAtMs: Long = 0L

    @Synchronized
    fun onForegroundPackageChanged(
        packageName: String?,
        state: OneSecState,
        transientPackages: Set<String> = DEFAULT_TRANSIENT_PACKAGES,
    ): InterceptionDecision {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isEmpty()) return InterceptionDecision.Ignore

        // Ignore our own UI and transient system overlays (status bar, IME keyboards)
        // without disturbing an active user session.
        if (pkg == selfPackageName || pkg in transientPackages) {
            return InterceptionDecision.Ignore
        }

        val now = clockMs()

        // Leaving a single-session allowed app for any other real app clears the one-shot pass.
        if (singleSessionAllowedPackage != null && singleSessionAllowedPackage != pkg) {
            singleSessionAllowedPackage = null
        }

        // If an interception for this package is already active (or just fired), avoid re-launching.
        if (activeInterceptionPackage == pkg) {
            if (now - activeInterceptionStartedAtMs < ACTIVE_INTERCEPTION_STALE_MS) {
                return InterceptionDecision.Ignore
            }
            activeInterceptionPackage = null
        } else if (activeInterceptionPackage != null) {
            // User navigated away to a different app while an interception was active.
            activeInterceptionPackage = null
        }

        // Already allowed for the current uninterrupted stay in this app.
        if (singleSessionAllowedPackage == pkg) {
            return InterceptionDecision.Ignore
        }

        // Check active cooldown window.
        val cooldownExpiry = approvedCooldownUntilMs[pkg]
        if (cooldownExpiry != null) {
            if (now < cooldownExpiry) {
                return InterceptionDecision.Ignore
            } else {
                approvedCooldownUntilMs.remove(pkg)
            }
        }

        val delaySeconds = PauseConfigResolver.resolveEffectiveDelaySeconds(pkg, state)
            ?: return InterceptionDecision.Ignore

        activeInterceptionPackage = pkg
        activeInterceptionStartedAtMs = now
        return InterceptionDecision.Intercept(
            packageName = pkg,
            delaySeconds = delaySeconds,
        )
    }

    @Synchronized
    fun onUserContinued(packageName: String, cooldownMinutes: Int) {
        val now = clockMs()
        if (activeInterceptionPackage == packageName) {
            activeInterceptionPackage = null
        }
        singleSessionAllowedPackage = packageName
        val clampedCooldown = PauseConfigResolver.clampCooldownMinutes(cooldownMinutes)
        if (clampedCooldown > 0) {
            approvedCooldownUntilMs[packageName] = now + clampedCooldown * 60_000L
        } else {
            approvedCooldownUntilMs.remove(packageName)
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
        approvedCooldownUntilMs.remove(packageName)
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
        singleSessionAllowedPackage = null
        if (resetCooldownOnScreenOff) {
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
