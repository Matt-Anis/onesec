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
    private data class ApprovedSession(
        val recheckExpiresAtMs: Long?,
        val leftAtMs: Long? = null,
    )

    private val approvedSessions = HashMap<String, ApprovedSession>()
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

        // Mark departure timestamp when leaving an approved app so re-open grace can be measured.
        val previousPkg = currentForegroundPackage
        if (previousPkg != null && previousPkg != pkg) {
            val previousSession = approvedSessions[previousPkg]
            if (previousSession != null && previousSession.leftAtMs == null) {
                approvedSessions[previousPkg] = previousSession.copy(leftAtMs = now)
            }
        }
        currentForegroundPackage = pkg

        // Prevent duplicate launches while an interception for this app is already showing.
        if (activeInterceptionPackage == pkg) {
            if (now - activeInterceptionStartedAtMs < ACTIVE_INTERCEPTION_STALE_MS) {
                return InterceptionDecision.Ignore
            }
            activeInterceptionPackage = null
        } else if (activeInterceptionPackage != null) {
            activeInterceptionPackage = null
        }

        // Evaluate any previously approved session for this app.
        val session = approvedSessions[pkg]
        if (session != null) {
            var sessionValid = true

            // If user left this app and is now returning, check re-open grace interval.
            if (session.leftAtMs != null) {
                val awayMs = (now - session.leftAtMs).coerceAtLeast(0L)
                val graceMs = PauseConfigResolver.clampReopenGraceSeconds(
                    state.settings.reopenGraceSeconds,
                ) * 1_000L
                if (graceMs <= 0L || awayMs > graceMs) {
                    approvedSessions.remove(pkg)
                    sessionValid = false
                }
            }

            if (sessionValid) {
                val recheckExpiry = session.recheckExpiresAtMs
                if (recheckExpiry != null) {
                    if (!state.settings.sessionRecheckEnabled) {
                        approvedSessions[pkg] = ApprovedSession(
                            recheckExpiresAtMs = null,
                            leftAtMs = null,
                        )
                        _activeSessionWindow.value = null
                        return InterceptionDecision.Ignore
                    } else if (now < recheckExpiry) {
                        approvedSessions[pkg] = session.copy(leftAtMs = null)
                        _activeSessionWindow.value = ActiveSessionWindow(
                            packageName = pkg,
                            expiresAtMs = recheckExpiry,
                        )
                        return InterceptionDecision.Ignore
                    } else {
                        approvedSessions.remove(pkg)
                    }
                } else {
                    approvedSessions[pkg] = session.copy(leftAtMs = null)
                    _activeSessionWindow.value = null
                    return InterceptionDecision.Ignore
                }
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
            val existing = approvedSessions[packageName]
            if (existing != null) {
                approvedSessions[packageName] = existing.copy(recheckExpiresAtMs = null)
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

        val expiry = approvedSessions[packageName]?.recheckExpiresAtMs
        if (expiry != null && now < expiry) {
            return InterceptionDecision.Ignore
        }

        approvedSessions.remove(packageName)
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
            for (pkg in approvedSessions.keys.toList()) {
                val existing = approvedSessions[pkg] ?: continue
                approvedSessions[pkg] = existing.copy(recheckExpiresAtMs = null)
            }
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
            approvedSessions[packageName] = ApprovedSession(
                recheckExpiresAtMs = expiresAt,
                leftAtMs = null,
            )
            _activeSessionWindow.value = ActiveSessionWindow(
                packageName = packageName,
                expiresAtMs = expiresAt,
            )
        } else {
            approvedSessions[packageName] = ApprovedSession(
                recheckExpiresAtMs = null,
                leftAtMs = null,
            )
            _activeSessionWindow.value = null
        }
    }

    @Synchronized
    fun onUserLeft(packageName: String) {
        if (activeInterceptionPackage == packageName) {
            activeInterceptionPackage = null
        }
        if (currentForegroundPackage == packageName) {
            currentForegroundPackage = null
        }
        approvedSessions.remove(packageName)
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
            currentForegroundPackage = null
            approvedSessions.clear()
        }
    }

    @Synchronized
    fun remainingCooldownMs(packageName: String): Long {
        val expiry = approvedSessions[packageName]?.recheckExpiresAtMs ?: return 0L
        val remaining = expiry - clockMs()
        return remaining.coerceAtLeast(0L)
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
