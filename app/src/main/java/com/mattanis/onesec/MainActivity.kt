package com.mattanis.onesec

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mattanis.onesec.core.analytics.AnalyticsCalculator
import com.mattanis.onesec.core.data.AndroidInstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.OneSecBottomBar
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecNavItem
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.feature.analytics.AnalyticsScreen
import com.mattanis.onesec.feature.apppicker.AppPickerScreen
import com.mattanis.onesec.feature.home.HomeScreen
import com.mattanis.onesec.feature.limits.LimitGroupEditorScreen
import com.mattanis.onesec.feature.limits.LimitsScreen
import com.mattanis.onesec.feature.onboarding.GuidedTourCatalog
import com.mattanis.onesec.feature.onboarding.GuidedTourScreen
import com.mattanis.onesec.feature.onboarding.PermissionsScreen
import com.mattanis.onesec.feature.settings.PauseScreenSettingsScreen
import com.mattanis.onesec.feature.settings.SettingsScreen
import com.mattanis.onesec.service.InterceptionContract
import com.mattanis.onesec.service.OneSecMonitorService
import com.mattanis.onesec.service.PermissionStatusProvider
import kotlinx.coroutines.launch

private enum class MainTab {
    Guard,
    Limits,
    Insights,
    Settings,
}

private sealed interface DetailScreen {
    data object AppPicker : DetailScreen
    data object Permissions : DetailScreen
    data object PauseScreenSettings : DetailScreen
    data class GuidedTour(val isFirstLaunch: Boolean) : DetailScreen
    data class LimitGroupEditor(val existingGroup: LimitGroup?) : DetailScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val app = OneSecApp.from(this)
        OneSecMonitorService.ensureRunning(this)
        val appVersionLabel = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }.getOrDefault("")
        val navItems = listOf(
            OneSecNavItem(MainTab.Guard, "Guard", OneSecIconType.Guard),
            OneSecNavItem(MainTab.Limits, "Limits", OneSecIconType.Limits),
            OneSecNavItem(MainTab.Insights, "Insights", OneSecIconType.Insights),
            OneSecNavItem(MainTab.Settings, "Settings", OneSecIconType.Settings),
        )

        setContent {
            val loadedState by app.repository.state.collectAsState(initial = null)
            val state = loadedState ?: OneSecState()
            val allEvents by app.analyticsRepository.observeAllEvents().collectAsState(initial = emptyList())
            val limitGroups by app.limitRepository.observeGroups().collectAsState(initial = emptyList())
            val usageSessions by app.limitRepository.observeUsageSessions().collectAsState(initial = emptyList())
            val blockEvents by app.limitRepository.observeBlockEvents().collectAsState(initial = emptyList())
            val phoneUnlocks by app.limitRepository.observePhoneUnlocks().collectAsState(initial = emptyList())
            val liveSession by app.usageTracker.liveSession.collectAsState()
            val excludedUsagePackages = remember {
                AndroidInstalledAppsProvider.resolveHomeLauncherPackages(this@MainActivity) + packageName
            }
            val scope = rememberCoroutineScope()

            var selectedTab by remember { mutableStateOf(MainTab.Guard) }
            var activeDetail by remember { mutableStateOf<DetailScreen?>(null) }
            var didEvaluateFirstLaunchTour by remember { mutableStateOf(false) }
            var permissionStatus by remember { mutableStateOf(PermissionStatusProvider.check(this)) }
            var resumeTimestampMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var openedSettingsFallback by remember { mutableStateOf(false) }

            LaunchedEffect(loadedState) {
                val resolved = loadedState ?: return@LaunchedEffect
                if (!didEvaluateFirstLaunchTour) {
                    didEvaluateFirstLaunchTour = true
                    if (!resolved.settings.hasCompletedOnboarding) {
                        activeDetail = DetailScreen.GuidedTour(isFirstLaunch = true)
                    }
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                permissionStatus = PermissionStatusProvider.check(this@MainActivity)
                if (granted) {
                    app.requestNotificationRefresh()
                } else if (openedSettingsFallback) {
                    openedSettingsFallback = false
                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                    ) {
                        runCatching {
                            startActivity(PermissionStatusProvider.notificationSettingsIntent(this@MainActivity))
                        }
                    }
                }
            }

            fun requestNotificationAccess(openSettingsOnManageOrDenied: Boolean) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val runtimeGranted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!runtimeGranted) {
                        openedSettingsFallback = openSettingsOnManageOrDenied
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return
                    }
                }
                if (openSettingsOnManageOrDenied) {
                    runCatching {
                        startActivity(PermissionStatusProvider.notificationSettingsIntent(this@MainActivity))
                    }
                }
            }

            LaunchedEffect(
                loadedState,
                state.settings.persistentNotificationEnabled,
                permissionStatus.allCorePermissionsGranted,
                activeDetail,
            ) {
                if (
                    loadedState != null &&
                    activeDetail !is DetailScreen.GuidedTour &&
                    !hasPromptedNotificationPermission &&
                    state.settings.persistentNotificationEnabled &&
                    permissionStatus.allCorePermissionsGranted &&
                    !permissionStatus.notificationsGranted
                ) {
                    hasPromptedNotificationPermission = true
                    requestNotificationAccess(openSettingsOnManageOrDenied = false)
                }
            }

            val overview = remember(allEvents, resumeTimestampMs) {
                AnalyticsCalculator.computeOverview(
                    events = allEvents,
                    nowMs = maxOf(System.currentTimeMillis(), resumeTimestampMs),
                )
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        permissionStatus = PermissionStatusProvider.check(this@MainActivity)
                        if (permissionStatus.usageAccessGranted) {
                            OneSecMonitorService.ensureRunning(this@MainActivity)
                        }
                        resumeTimestampMs = System.currentTimeMillis()
                        app.requestNotificationRefresh()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            BackHandler(enabled = activeDetail != null || selectedTab != MainTab.Guard) {
                if (activeDetail != null) {
                    activeDetail = null
                } else {
                    selectedTab = MainTab.Guard
                }
            }

            OneSecTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OneSecTheme.colors.canvas),
                ) {
                    AnimatedContent(
                        targetState = activeDetail,
                        transitionSpec = {
                            fadeIn(
                                tween(
                                    durationMillis = OneSecMotion.DurationShortMs,
                                    easing = OneSecMotion.EasingMeasured,
                                ),
                            ) togetherWith fadeOut(
                                tween(
                                    durationMillis = OneSecMotion.DurationShortMs,
                                    easing = OneSecMotion.EasingMeasured,
                                ),
                            )
                        },
                        label = "onesec_detail_transition",
                    ) { detail ->
                        when (detail) {
                            DetailScreen.AppPicker -> AppPickerScreen(
                                state = state,
                                installedAppsProvider = app.installedAppsProvider,
                                onToggleApp = { pkg, guarded ->
                                    scope.launch { app.repository.setAppGuarded(pkg, guarded) }
                                },
                                onSetCustomDelay = { pkg, customDelay ->
                                    scope.launch { app.repository.setAppCustomDelay(pkg, customDelay) }
                                },
                                onBack = { activeDetail = null },
                            )

                            DetailScreen.Permissions -> PermissionsScreen(
                                status = permissionStatus,
                                onOpenUsageAccessSettings = {
                                    runCatching {
                                        startActivity(
                                            PermissionStatusProvider.usageAccessSettingsIntent(this@MainActivity),
                                        )
                                    }
                                },
                                onOpenOverlaySettings = {
                                    runCatching {
                                        startActivity(
                                            PermissionStatusProvider.overlaySettingsIntent(this@MainActivity),
                                        )
                                    }
                                },
                                onOpenBatterySettings = {
                                    runCatching {
                                        startActivity(PermissionStatusProvider.batteryOptimizationSettingsIntent())
                                    }
                                },
                                onRequestNotifications = {
                                    requestNotificationAccess(openSettingsOnManageOrDenied = true)
                                },
                                onDone = { activeDetail = null },
                            )

                            DetailScreen.PauseScreenSettings -> PauseScreenSettingsScreen(
                                settings = state.settings,
                                onSelectAnimationStyle = { style ->
                                    scope.launch { app.repository.setPauseAnimationStyle(style) }
                                },
                                onToggleShowAttempts = { show ->
                                    scope.launch { app.repository.setShowAttemptsOnPause(show) }
                                },
                                onToggleShowSeconds = { show ->
                                    scope.launch { app.repository.setShowSecondsOnPause(show) }
                                },
                                onPreviewFullScreen = {
                                    val previewIntent = InterceptionContract.createInterceptIntent(
                                        context = this@MainActivity,
                                        targetPackage = packageName,
                                        delaySeconds = state.settings.globalDelaySeconds.coerceAtMost(10),
                                        isPreview = true,
                                    )
                                    startActivity(previewIntent)
                                },
                                onBack = { activeDetail = null },
                            )

                            is DetailScreen.GuidedTour -> GuidedTourScreen(
                                isFirstLaunch = detail.isFirstLaunch,
                                permissionStatus = permissionStatus,
                                onSkip = {
                                    if (detail.isFirstLaunch) {
                                        scope.launch { app.repository.setHasCompletedOnboarding(true) }
                                    }
                                    activeDetail = null
                                },
                                onFinish = {
                                    if (detail.isFirstLaunch) {
                                        scope.launch { app.repository.setHasCompletedOnboarding(true) }
                                    }
                                    activeDetail = null
                                },
                                onFinishAndSetupPermissions = {
                                    if (detail.isFirstLaunch) {
                                        scope.launch { app.repository.setHasCompletedOnboarding(true) }
                                    }
                                    activeDetail = DetailScreen.Permissions
                                },
                            )

                            is DetailScreen.LimitGroupEditor -> LimitGroupEditorScreen(
                                existingGroup = detail.existingGroup,
                                installedAppsProvider = app.installedAppsProvider,
                                onSave = { group ->
                                    scope.launch {
                                        app.limitRepository.saveGroup(group)
                                        activeDetail = null
                                    }
                                },
                                onBack = { activeDetail = null },
                            )

                            null -> Column(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            fadeIn(
                                                tween(
                                                    durationMillis = OneSecMotion.DurationShortMs,
                                                    easing = OneSecMotion.EasingMeasured,
                                                ),
                                            ) togetherWith fadeOut(
                                                tween(
                                                    durationMillis = OneSecMotion.DurationShortMs,
                                                    easing = OneSecMotion.EasingMeasured,
                                                ),
                                            )
                                        },
                                        label = "onesec_tab_transition",
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.Guard -> HomeScreen(
                                                state = state,
                                                overview = overview,
                                                permissionStatus = permissionStatus,
                                                installedAppsProvider = app.installedAppsProvider,
                                                onSetCustomDelay = { pkg, customDelay ->
                                                    scope.launch {
                                                        app.repository.setAppCustomDelay(pkg, customDelay)
                                                    }
                                                },
                                                onUnguardApp = { pkg ->
                                                    scope.launch {
                                                        app.repository.setAppGuarded(pkg, false)
                                                    }
                                                },
                                                onOpenAppPicker = { activeDetail = DetailScreen.AppPicker },
                                                onOpenPermissions = { activeDetail = DetailScreen.Permissions },
                                            )

                                            MainTab.Limits -> LimitsScreen(
                                                groups = limitGroups,
                                                sessions = usageSessions,
                                                blockEvents = blockEvents,
                                                liveSession = liveSession,
                                                installedAppsProvider = app.installedAppsProvider,
                                                onToggleGroup = { groupId, enabled ->
                                                    scope.launch {
                                                        app.limitRepository.setGroupEnabled(groupId, enabled)
                                                    }
                                                },
                                                onCreateGroup = {
                                                    activeDetail = DetailScreen.LimitGroupEditor(existingGroup = null)
                                                },
                                                onEditGroup = { group ->
                                                    activeDetail = DetailScreen.LimitGroupEditor(existingGroup = group)
                                                },
                                                onDeleteGroup = { groupId ->
                                                    scope.launch {
                                                        app.limitRepository.deleteGroup(groupId)
                                                    }
                                                },
                                            )

                                            MainTab.Insights -> AnalyticsScreen(
                                                events = allEvents,
                                                limitGroups = limitGroups,
                                                blockEvents = blockEvents,
                                                usageSessions = usageSessions,
                                                phoneUnlocks = phoneUnlocks,
                                                excludedUsagePackages = excludedUsagePackages,
                                                referenceNowMs = resumeTimestampMs,
                                                installedAppsProvider = app.installedAppsProvider,
                                            )

                                            MainTab.Settings -> SettingsScreen(
                                                state = state,
                                                permissionStatus = permissionStatus,
                                                hasAnalyticsHistory = overview.totalAttempts > 0 ||
                                                    blockEvents.isNotEmpty() ||
                                                    usageSessions.isNotEmpty() ||
                                                    phoneUnlocks.isNotEmpty(),
                                                appVersionLabel = appVersionLabel,
                                                onToggleGuarding = { enabled ->
                                                    scope.launch { app.repository.setGuardingEnabled(enabled) }
                                                },
                                                onGlobalDelayChange = { seconds ->
                                                    scope.launch { app.repository.setGlobalDelaySeconds(seconds) }
                                                },
                                                onSessionRecheckEnabledChange = { enabled ->
                                                    scope.launch { app.repository.setSessionRecheckEnabled(enabled) }
                                                },
                                                onCooldownMinutesChange = { minutes ->
                                                    scope.launch { app.repository.setCooldownMinutes(minutes) }
                                                },
                                                onReopenGraceSecondsChange = { seconds ->
                                                    scope.launch { app.repository.setReopenGraceSeconds(seconds) }
                                                },
                                                onResetOnScreenOffChange = { reset ->
                                                    scope.launch {
                                                        app.repository.setResetCooldownOnScreenOff(reset)
                                                    }
                                                },
                                                onPersistentNotificationChange = { enabled ->
                                                    scope.launch {
                                                        app.repository.setPersistentNotificationEnabled(enabled)
                                                    }
                                                },
                                                onRequestNotificationPermission = {
                                                    requestNotificationAccess(openSettingsOnManageOrDenied = true)
                                                },
                                                onOpenPauseScreenSettings = {
                                                    activeDetail = DetailScreen.PauseScreenSettings
                                                },
                                                onOpenPermissions = { activeDetail = DetailScreen.Permissions },
                                                onOpenGuidedTour = {
                                                    activeDetail = DetailScreen.GuidedTour(isFirstLaunch = false)
                                                },
                                                onReportIssue = {
                                                    val issueIntent = Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse(GuidedTourCatalog.GITHUB_NEW_ISSUE_URL),
                                                    ).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    runCatching { startActivity(issueIntent) }
                                                },
                                                onClearAnalytics = {
                                                    scope.launch {
                                                        app.analyticsRepository.clearAll()
                                                        app.limitRepository.clearHistory()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                OneSecBottomBar(
                                    items = navItems,
                                    selectedRoute = selectedTab,
                                    onSelect = { selectedTab = it },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private companion object {
        var hasPromptedNotificationPermission: Boolean = false
    }
}
