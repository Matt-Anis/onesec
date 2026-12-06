package com.mattanis.onesec.service

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.view.inputmethod.InputMethodManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OneSecMonitorService : Service() {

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
    private var pollJob: Job? = null
    private var sessionTimerJob: Job? = null
    private var limitTimerJob: Job? = null
    private var notificationTickerJob: Job? = null
    private lateinit var overlayController: OneSecOverlayController
    private var launcherPackages: Set<String> = emptySet()
    private val appLabelCache = HashMap<String, String>()
    private val loadingLabels = HashSet<String>()

    private var lastProcessedEventTsMs: Long = 0L
    private var lastBlockedPackage: String? = null
    private var lastBlockedAtMs: Long = 0L

    private val systemBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val app = OneSecApp.from(this@OneSecMonitorService)
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    pollJob?.cancel()
                    sessionTimerJob?.cancel()
                    limitTimerJob?.cancel()
                    notificationTickerJob?.cancel()
                    dismissOverlayIfAny(notifyInterceptionDismissed = true)
                    flushUsageSession(app.usageTracker.stopCurrentSession())
                    app.interceptionEngine.onScreenOff(latestState.settings.resetCooldownOnScreenOff)
                    refreshStatusNotification(scheduleTicker = false)
                }

                Intent.ACTION_SCREEN_ON -> {
                    startPollingIfInteractive(initialLookbackMs = WAKE_LOOKBACK_MS)
                    refreshStatusNotification(scheduleTicker = true)
                }

                Intent.ACTION_USER_PRESENT -> {
                    app.appScope.launch {
                        app.limitRepository.recordPhoneUnlock()
                    }
                    startPollingIfInteractive(initialLookbackMs = WAKE_LOOKBACK_MS)
                    refreshStatusNotification(scheduleTicker = true)
                }
            }
        }
    }

    private val internalBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == StatusNotificationController.ACTION_NOTIFICATION_DISMISSED) {
                refreshStatusNotification(scheduleTicker = true)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        val app = OneSecApp.from(this)
        overlayController = OneSecOverlayController(this)
        launcherPackages = AndroidInstalledAppsProvider.resolveHomeLauncherPackages(this)
        lastProcessedEventTsMs = System.currentTimeMillis() - STARTUP_LOOKBACK_MS

        promoteToForeground()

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

        startPollingIfInteractive(initialLookbackMs = STARTUP_LOOKBACK_MS)
        refreshStatusNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        if (!PermissionStatusProvider.isUsageAccessGranted(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (pollJob?.isActive != true) {
            startPollingIfInteractive(initialLookbackMs = WAKE_LOOKBACK_MS)
        }
        refreshStatusNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        pollJob?.cancel()
        sessionTimerJob?.cancel()
        limitTimerJob?.cancel()
        notificationTickerJob?.cancel()
        if (::overlayController.isInitialized) {
            dismissOverlayIfAny(notifyInterceptionDismissed = true)
        }
        val app = OneSecApp.from(this)
        flushUsageSession(app.usageTracker.stopCurrentSession())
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

    private fun promoteToForeground() {
        val app = OneSecApp.from(this)
        val notification = app.statusNotificationController
            .buildMinimalServiceNotification(latestState.settings.guardingEnabled)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                StatusNotificationController.NOTIFICATION_ID,
                notification,
                fgType,
            )
        }
    }

    private fun startPollingIfInteractive(initialLookbackMs: Long) {
        pollJob?.cancel()
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return

        pollJob = serviceScope.launch {
            val nowOnStart = System.currentTimeMillis()
            if (nowOnStart - lastProcessedEventTsMs > initialLookbackMs) {
                lastProcessedEventTsMs = nowOnStart - initialLookbackMs
            }

            while (isActive) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                if (pm != null && !pm.isInteractive) break

                if (!PermissionStatusProvider.isUsageAccessGranted(this@OneSecMonitorService)) {
                    delay(IDLE_POLL_INTERVAL_MS)
                    continue
                }

                val transientPackages = buildTransientPackages()
                val queryEnd = System.currentTimeMillis()
                val queryStart = (lastProcessedEventTsMs - EVENT_OVERLAP_MS)
                    .coerceAtLeast(queryEnd - MAX_QUERY_WINDOW_MS)

                val pollResult = withContext(Dispatchers.IO) {
                    queryLatestResumedPackage(
                        startMs = queryStart,
                        endMs = queryEnd,
                        watermarkMs = lastProcessedEventTsMs,
                        transientPackages = transientPackages,
                    )
                }

                lastProcessedEventTsMs = pollResult.latestTimestampMs
                val resumedPkg = pollResult.latestResumedPackage
                if (resumedPkg != null) {
                    handleForegroundPackage(resumedPkg, transientPackages)
                }

                val hasActiveRules = latestState.activeGuardedApps.isNotEmpty() ||
                    latestGroups.any { it.enabled }
                val intervalMs = if (hasActiveRules) ACTIVE_POLL_INTERVAL_MS else IDLE_POLL_INTERVAL_MS
                delay(intervalMs)
            }
        }
    }

    private fun queryLatestResumedPackage(
        startMs: Long,
        endMs: Long,
        watermarkMs: Long,
        transientPackages: Set<String>,
    ): ForegroundAppPollResult {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return ForegroundAppPollResult(null, watermarkMs)

        val events = runCatching { usageStatsManager.queryEvents(startMs, endMs) }.getOrNull()
            ?: return ForegroundAppPollResult(null, watermarkMs)

        val collected = ArrayList<UsageForegroundEvent>(8)
        val reusableEvent = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(reusableEvent)
            if (reusableEvent.eventType == ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED) {
                val pkg = reusableEvent.packageName ?: continue
                collected.add(
                    UsageForegroundEvent(
                        packageName = pkg,
                        eventType = reusableEvent.eventType,
                        timestampMs = reusableEvent.timeStamp,
                    ),
                )
            }
        }

        return ForegroundAppEventResolver.resolveLatestResumed(
            events = collected,
            lastProcessedTimestampMs = watermarkMs,
            transientPackages = transientPackages,
        )
    }

    private fun handleForegroundPackage(
        targetPackage: String,
        transientPackages: Set<String>,
    ) {
        val app = OneSecApp.from(this)

        // If our overlay is already covering this app, ignore duplicate resume events from it
        // so we don't start usage tracking or disturb the active pause/block screen.
        if (overlayController.isShowingFor(targetPackage)) {
            return
        }

        // If user navigated away (e.g. swiped Home or switched apps) while an overlay was up,
        // dismiss the overlay cleanly so it never lingers over another app or the launcher.
        if (overlayController.isShowing && overlayController.activeTargetPackage != targetPackage) {
            dismissOverlayIfAny(notifyInterceptionDismissed = true)
        }

        // Entering our own UI (OneSec settings, waiting screen, or block screen) pauses app usage tracking
        if (targetPackage == packageName) {
            lastBlockedPackage = null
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
            lastBlockedPackage = null
            limitTimerJob?.cancel()
            flushUsageSession(app.usageTracker.stopCurrentSession())
            return
        }

        // 3. User is actively using this app -> start/continue foreground usage tracking & limit timer
        val completed = app.usageTracker.onAppEntered(targetPackage)
        flushUsageSession(completed)
        scheduleLimitCheck(targetPackage, limitCheck)
    }

    private fun dismissOverlayIfAny(notifyInterceptionDismissed: Boolean) {
        val prevPkg = overlayController.activeTargetPackage
        val wasInterception = overlayController.activeMode == OneSecOverlayController.Mode.INTERCEPTION
        overlayController.dismiss()
        if (notifyInterceptionDismissed && wasInterception && prevPkg != null) {
            OneSecApp.from(this).interceptionEngine.onInterceptionDismissed(prevPkg)
        }
    }

    private fun refreshStatusNotification(scheduleTicker: Boolean = true) {
        notificationTickerJob?.cancel()
        val app = OneSecApp.from(this)

        if (!latestState.settings.persistentNotificationEnabled) {
            // Foreground service must keep a valid notification; fall back to a minimal quiet status.
            val minimal = app.statusNotificationController
                .buildMinimalServiceNotification(latestState.settings.guardingEnabled)
            app.statusNotificationController.updateNotification(minimal)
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

            val app = OneSecApp.from(this@OneSecMonitorService)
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

        val shownOverlay = overlayController.showBlocked(
            group = group,
            targetPackage = targetPackage,
            usedMs = check.usedMs,
            limitMs = check.limitMs,
            resetsAtMs = check.resetsAtMs,
            onReturnHome = {
                lastBlockedPackage = null
                refreshStatusNotification()
            },
        )
        if (!shownOverlay) {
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

            val app = OneSecApp.from(this@OneSecMonitorService)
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
        val app = OneSecApp.from(this)
        val shownOverlay = overlayController.showInterception(
            targetPackage = decision.packageName,
            delaySeconds = decision.delaySeconds,
            onContinued = {
                val completed = app.usageTracker.onAppEntered(decision.packageName)
                flushUsageSession(completed)
                rearmLimitTimerForCurrentApp()
                refreshStatusNotification()
            },
            onLeft = {
                limitTimerJob?.cancel()
                flushUsageSession(app.usageTracker.stopCurrentSession())
                refreshStatusNotification()
            },
        )
        if (shownOverlay) return

        val engine = app.interceptionEngine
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

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        private const val ACTIVE_POLL_INTERVAL_MS: Long = 350L
        private const val IDLE_POLL_INTERVAL_MS: Long = 1_000L
        private const val STARTUP_LOOKBACK_MS: Long = 3_000L
        private const val WAKE_LOOKBACK_MS: Long = 8_000L
        private const val EVENT_OVERLAP_MS: Long = 1_000L
        private const val MAX_QUERY_WINDOW_MS: Long = 10_000L
        private const val BLOCK_DEBOUNCE_MS: Long = 1_500L

        fun ensureRunning(context: Context) {
            val appContext = context.applicationContext
            if (!PermissionStatusProvider.isUsageAccessGranted(appContext)) return
            val intent = Intent(appContext, OneSecMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }
        }
    }
}
