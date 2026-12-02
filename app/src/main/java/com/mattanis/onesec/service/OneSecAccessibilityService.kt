package com.mattanis.onesec.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.mattanis.onesec.OneSecApp
import com.mattanis.onesec.core.analytics.PhoneUsageCalculator
import com.mattanis.onesec.core.data.AndroidInstalledAppsProvider
import com.mattanis.onesec.core.limits.LimitCheckResult
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PhoneUnlockRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OneSecAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var latestState: OneSecState = OneSecState()

    @Volatile
    private var latestGroups: List<LimitGroup> = emptyList()

    @Volatile
    private var latestSessions: List<AppUsageSessionRecord> = emptyList()

    @Volatile
    private var latestUnlocks: List<PhoneUnlockRecord> = emptyList()

    private var systemReceiverRegistered = false
    private var internalReceiverRegistered = false
    private var sessionTimerJob: Job? = null
    private var limitTimerJob: Job? = null
    private var notificationTickerJob: Job? = null
    private var launcherPackages: Set<String> = emptySet()
    private val appLabelCache = HashMap<String, String>()
    private val loadingLabels = HashSet<String>()

    private var lastBlockedPackage: String? = null
    private var lastBlockedAtMs: Long = 0L

    private val systemBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val app = OneSecApp.from(this@OneSecAccessibilityService)
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    sessionTimerJob?.cancel()
                    limitTimerJob?.cancel()
                    notificationTickerJob?.cancel()
                    flushUsageSession(app.usageTracker.stopCurrentSession())
                    app.interceptionEngine.onScreenOff(latestState.settings.resetCooldownOnScreenOff)
                    refreshStatusNotification(scheduleTicker = false)
                }

                Intent.ACTION_SCREEN_ON -> {
                    refreshStatusNotification(scheduleTicker = true)
                }

                Intent.ACTION_USER_PRESENT -> {
                    app.appScope.launch {
                        app.limitRepository.recordPhoneUnlock()
                    }
                    refreshStatusNotification(scheduleTicker = true)
                }
            }
        }
    }

    private val internalBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == StatusNotificationController.ACTION_NOTIFICATION_DISMISSED) {
                if (latestState.settings.persistentNotificationEnabled) {
                    refreshStatusNotification(scheduleTicker = true)
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = OneSecApp.from(this)
        launcherPackages = AndroidInstalledAppsProvider.resolveHomeLauncherPackages(this)
        serviceScope.launch {
            app.repository.state.collectLatest { state ->
                latestState = state
                app.interceptionEngine.onSettingsChanged(state.settings)
                refreshStatusNotification()
            }
        }
        serviceScope.launch {
            app.limitRepository.observeGroups().collectLatest { groups ->
                latestGroups = groups
                rearmLimitTimerForCurrentApp()
                refreshStatusNotification()
            }
        }
        serviceScope.launch {
            app.limitRepository.observeUsageSessions().collectLatest { sessions ->
                latestSessions = sessions
                refreshStatusNotification()
            }
        }
        serviceScope.launch {
            app.limitRepository.observePhoneUnlocks().collectLatest { unlocks ->
                latestUnlocks = unlocks
                refreshStatusNotification()
            }
        }
        serviceScope.launch {
            app.notificationRefreshTrigger.collectLatest {
                refreshStatusNotification()
            }
        }
        serviceScope.launch {
            app.interceptionEngine.activeSessionWindow.collectLatest { window ->
                scheduleSessionExpiration(window)
            }
        }
        serviceScope.launch {
            app.usageTracker.liveSession.collectLatest { live ->
                if (live == null) {
                    limitTimerJob?.cancel()
                } else {
                    rearmLimitTimerForCurrentApp()
                }
                refreshStatusNotification()
            }
        }
        // ACTION_USER_PRESENT is broadcast by com.android.systemui (non-system UID), so Android 13+
        // requires RECEIVER_EXPORTED for system broadcasts to be delivered.
        if (!systemReceiverRegistered) {
            val systemFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(systemBroadcastReceiver, systemFilter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(systemBroadcastReceiver, systemFilter)
            }
            systemReceiverRegistered = true
        }
        if (!internalReceiverRegistered) {
            val internalFilter = IntentFilter(StatusNotificationController.ACTION_NOTIFICATION_DISMISSED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(internalBroadcastReceiver, internalFilter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(internalBroadcastReceiver, internalFilter)
            }
            internalReceiverRegistered = true
        }
        refreshStatusNotification()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val targetPackage = event.packageName?.toString()?.trim().orEmpty()
        if (targetPackage.isEmpty()) return

        val app = OneSecApp.from(this)
        val transientPackages = buildTransientPackages()

        // Transient overlays (keyboards, SystemUI, permission dialogs) never disturb tracking
        if (targetPackage in transientPackages) return

        // Entering our own UI (OneSec settings, waiting screen, or block screen) pauses app usage tracking
        if (targetPackage == packageName) {
            limitTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            return
        }

        // 1. Check hard app-blocking limits FIRST (blocked apps skip the pause countdown)
        val limitCheck = LimitEvaluationEngine.evaluatePackage(
            packageName = targetPackage,
            groups = latestGroups,
            sessions = latestSessions,
            liveSession = app.usageTracker.currentSession(),
        )
        if (limitCheck.isBlocked && limitCheck.matchedGroup != null) {
            limitTimerJob?.cancel()
            sessionTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            triggerBlockScreen(targetPackage, limitCheck)
            return
        }

        // 2. Check Guard pause interception
        val decision = app.interceptionEngine.onForegroundPackageChanged(
            packageName = targetPackage,
            state = latestState,
            transientPackages = transientPackages,
        )

        if (decision is InterceptionDecision.Intercept) {
            limitTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            launchInterception(decision)
            return
        }

        // Home screen / launcher pauses active app usage tracking so idle launcher time doesn't inflate screen time
        if (targetPackage in launcherPackages) {
            limitTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            return
        }

        // 3. User is actively using this app -> start/continue foreground usage tracking & limit timer
        val completed = app.usageTracker.onAppEntered(targetPackage)
        flushUsageSession(completed)
        scheduleLimitCheck(targetPackage, limitCheck)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        sessionTimerJob?.cancel()
        limitTimerJob?.cancel()
        notificationTickerJob?.cancel()
        val app = OneSecApp.from(this)
        flushUsageSession(app.usageTracker.stopCurrentSession())
        app.statusNotificationController.cancel()
        if (systemReceiverRegistered) {
            runCatching { unregisterReceiver(systemBroadcastReceiver) }
            systemReceiverRegistered = false
        }
        if (internalReceiverRegistered) {
            runCatching { unregisterReceiver(internalBroadcastReceiver) }
            internalReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshStatusNotification(scheduleTicker: Boolean = true) {
        notificationTickerJob?.cancel()
        val app = OneSecApp.from(this)
        if (!latestState.settings.persistentNotificationEnabled) {
            app.statusNotificationController.cancel()
            return
        }

        val nowMs = System.currentTimeMillis()
        val excludedPackages = launcherPackages + packageName
        val live = app.usageTracker.currentSession()
        val activePkg = live?.packageName?.takeIf { it !in excludedPackages }

        val todayScreenTimeMs = PhoneUsageCalculator.computeTodayScreenTimeMs(
            sessions = latestSessions,
            liveSession = live,
            excludedPackages = excludedPackages,
            nowMs = nowMs,
        )
        val todayUnlockCount = PhoneUsageCalculator.computeTodayUnlockCount(
            unlocks = latestUnlocks,
            nowMs = nowMs,
        )

        val activeLimitCheck = if (activePkg != null) {
            LimitEvaluationEngine.evaluatePackage(
                packageName = activePkg,
                groups = latestGroups,
                sessions = latestSessions,
                liveSession = live,
                nowMs = nowMs,
            ).takeIf { it.matchedGroup != null }
        } else {
            null
        }

        val activeAppLabel = if (activePkg != null && activeLimitCheck != null) {
            resolveAppLabelAsync(activePkg)
        } else {
            null
        }

        val content = StatusNotificationFormatter.build(
            todayScreenTimeMs = todayScreenTimeMs,
            todayUnlockCount = todayUnlockCount,
            guardingEnabled = latestState.settings.guardingEnabled,
            activeAppLabel = activeAppLabel,
            activeLimitCheck = activeLimitCheck,
            hasLiveSession = activePkg != null,
            nowMs = nowMs,
        )

        app.statusNotificationController.update(content)

        if (scheduleTicker && content.nextUpdateIntervalMs > 0L) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (powerManager != null && !powerManager.isInteractive) return

            notificationTickerJob = serviceScope.launch {
                delay(content.nextUpdateIntervalMs)
                refreshStatusNotification(scheduleTicker = true)
            }
        }
    }

    private fun resolveAppLabelAsync(pkg: String): String {
        appLabelCache[pkg]?.let { return it }
        if (loadingLabels.add(pkg)) {
            val app = OneSecApp.from(this)
            serviceScope.launch {
                val resolved = runCatching { app.installedAppsProvider.loadAppLabel(pkg) }.getOrNull()
                loadingLabels.remove(pkg)
                if (!resolved.isNullOrBlank()) {
                    appLabelCache[pkg] = resolved
                    refreshStatusNotification()
                }
            }
        }
        return pkg.substringAfterLast('.')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private fun rearmLimitTimerForCurrentApp() {
        val app = OneSecApp.from(this)
        val live = app.usageTracker.currentSession() ?: run {
            limitTimerJob?.cancel()
            return
        }
        val check = LimitEvaluationEngine.evaluatePackage(
            packageName = live.packageName,
            groups = latestGroups,
            sessions = latestSessions,
            liveSession = live,
        )
        if (check.isBlocked && check.matchedGroup != null) {
            limitTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            triggerBlockScreen(live.packageName, check)
        } else {
            scheduleLimitCheck(live.packageName, check)
        }
    }

    private fun scheduleLimitCheck(packageName: String, check: LimitCheckResult) {
        limitTimerJob?.cancel()
        if (check.matchedGroup == null || check.isBlocked || check.remainingMs == Long.MAX_VALUE) {
            return
        }
        val waitMs = check.remainingMs.coerceAtLeast(0L) + 100L
        limitTimerJob = serviceScope.launch {
            delay(waitMs)
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (powerManager != null && !powerManager.isInteractive) return@launch

            val app = OneSecApp.from(this@OneSecAccessibilityService)
            val live = app.usageTracker.currentSession()
            if (live?.packageName != packageName) return@launch

            val nowCheck = LimitEvaluationEngine.evaluatePackage(
                packageName = packageName,
                groups = latestGroups,
                sessions = latestSessions,
                liveSession = live,
            )
            if (nowCheck.isBlocked && nowCheck.matchedGroup != null) {
                flushUsageSession(app.usageTracker.stopCurrentSession())
                triggerBlockScreen(packageName, nowCheck)
            } else {
                scheduleLimitCheck(packageName, nowCheck)
            }
        }
    }

    private fun triggerBlockScreen(targetPackage: String, check: LimitCheckResult) {
        val group = check.matchedGroup ?: return
        val now = System.currentTimeMillis()
        if (lastBlockedPackage == targetPackage && now - lastBlockedAtMs < BLOCK_DEBOUNCE_MS) {
            return
        }
        lastBlockedPackage = targetPackage
        lastBlockedAtMs = now

        val app = OneSecApp.from(this)
        app.appScope.launch {
            app.limitRepository.recordBlockEvent(
                groupId = group.id,
                groupName = group.name,
                packageName = targetPackage,
            )
        }

        val intent = BlockContract.createBlockedIntent(
            context = this,
            group = group,
            targetPackage = targetPackage,
            usedMs = check.usedMs,
            limitMs = check.limitMs,
            resetsAtMs = check.resetsAtMs,
        )
        runCatching { startActivity(intent) }
    }

    private fun flushUsageSession(completed: CompletedUsageSession?) {
        if (completed == null) return
        val app = OneSecApp.from(this)
        app.appScope.launch {
            app.limitRepository.recordUsageSession(
                packageName = completed.packageName,
                startMs = completed.startMs,
                endMs = completed.endMs,
            )
        }
    }

    private fun scheduleSessionExpiration(window: ActiveSessionWindow?) {
        sessionTimerJob?.cancel()
        if (window == null) return

        val delayMs = (window.expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L) + 50L
        sessionTimerJob = serviceScope.launch {
            delay(delayMs)
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (powerManager != null && !powerManager.isInteractive) return@launch

            val app = OneSecApp.from(this@OneSecAccessibilityService)
            val decision = app.interceptionEngine
                .onSessionWindowExpired(window.packageName, latestState)

            if (decision is InterceptionDecision.Intercept) {
                limitTimerJob?.cancel()
                flushUsageSession(app.usageTracker.stopCurrentSession())
                launchInterception(decision)
            }
        }
    }

    private fun launchInterception(decision: InterceptionDecision.Intercept) {
        val engine = OneSecApp.from(this).interceptionEngine
        val intent = InterceptionContract.createInterceptIntent(
            context = this,
            targetPackage = decision.packageName,
            delaySeconds = decision.delaySeconds,
        )
        val resolved = intent.resolveActivity(packageManager)
        if (resolved != null) {
            runCatching { startActivity(intent) }
                .onFailure { engine.onInterceptionDismissed(decision.packageName) }
        } else {
            engine.onInterceptionDismissed(decision.packageName)
        }
    }

    private fun buildTransientPackages(): Set<String> {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES
        val imePackages = runCatching {
            imm.enabledInputMethodList.mapNotNull { it.packageName }
        }.getOrDefault(emptyList())
        return if (imePackages.isEmpty()) {
            InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES
        } else {
            InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES + imePackages
        }
    }

    private companion object {
        const val BLOCK_DEBOUNCE_MS: Long = 1_500L
    }
}
