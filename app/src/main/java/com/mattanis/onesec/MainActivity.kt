package com.mattanis.onesec

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.feature.apppicker.AppPickerScreen
import com.mattanis.onesec.feature.home.HomeScreen
import com.mattanis.onesec.feature.onboarding.PermissionsScreen
import com.mattanis.onesec.feature.settings.SettingsScreen
import com.mattanis.onesec.service.InterceptionContract
import com.mattanis.onesec.service.PermissionStatusProvider
import kotlinx.coroutines.launch

private enum class OneSecDestination {
    Home,
    AppPicker,
    Settings,
    Permissions,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val app = OneSecApp.from(this)

        setContent {
            val state by app.repository.state.collectAsState(initial = OneSecState())
            val scope = rememberCoroutineScope()
            val backStack = remember { mutableStateListOf(OneSecDestination.Home) }
            val currentDestination = backStack.last()

            fun navigateTo(destination: OneSecDestination) {
                if (backStack.lastOrNull() != destination) {
                    backStack.add(destination)
                }
            }

            fun popBack() {
                if (backStack.size > 1) {
                    backStack.removeAt(backStack.lastIndex)
                }
            }

            var permissionStatus by remember { mutableStateOf(PermissionStatusProvider.check(this)) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        permissionStatus = PermissionStatusProvider.check(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            BackHandler(enabled = backStack.size > 1) {
                popBack()
            }

            OneSecTheme {
                AnimatedContent(
                    targetState = currentDestination,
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
                    label = "onesec_nav",
                ) { current ->
                    when (current) {
                        OneSecDestination.Home -> HomeScreen(
                            state = state,
                            permissionStatus = permissionStatus,
                            installedAppsProvider = app.installedAppsProvider,
                            onSetCustomDelay = { pkg, customDelay ->
                                scope.launch { app.repository.setAppCustomDelay(pkg, customDelay) }
                            },
                            onUnguardApp = { pkg ->
                                scope.launch { app.repository.setAppGuarded(pkg, false) }
                            },
                            onOpenAppPicker = { navigateTo(OneSecDestination.AppPicker) },
                            onOpenSettings = { navigateTo(OneSecDestination.Settings) },
                            onOpenPermissions = { navigateTo(OneSecDestination.Permissions) },
                        )

                        OneSecDestination.Settings -> SettingsScreen(
                            state = state,
                            permissionStatus = permissionStatus,
                            onToggleGuarding = { enabled ->
                                scope.launch { app.repository.setGuardingEnabled(enabled) }
                            },
                            onGlobalDelayChange = { seconds ->
                                scope.launch { app.repository.setGlobalDelaySeconds(seconds) }
                            },
                            onCooldownMinutesChange = { minutes ->
                                scope.launch { app.repository.setCooldownMinutes(minutes) }
                            },
                            onResetOnScreenOffChange = { reset ->
                                scope.launch { app.repository.setResetCooldownOnScreenOff(reset) }
                            },
                            onOpenPermissions = { navigateTo(OneSecDestination.Permissions) },
                            onPreviewPause = {
                                val previewIntent = InterceptionContract.createInterceptIntent(
                                    context = this@MainActivity,
                                    targetPackage = packageName,
                                    delaySeconds = state.settings.globalDelaySeconds.coerceAtMost(10),
                                    isPreview = true,
                                )
                                startActivity(previewIntent)
                            },
                            onBack = { popBack() },
                        )

                        OneSecDestination.AppPicker -> AppPickerScreen(
                            state = state,
                            installedAppsProvider = app.installedAppsProvider,
                            onToggleApp = { pkg, guarded ->
                                scope.launch { app.repository.setAppGuarded(pkg, guarded) }
                            },
                            onSetCustomDelay = { pkg, customDelay ->
                                scope.launch { app.repository.setAppCustomDelay(pkg, customDelay) }
                            },
                            onBack = { popBack() },
                        )

                        OneSecDestination.Permissions -> PermissionsScreen(
                            status = permissionStatus,
                            onOpenAccessibilitySettings = {
                                runCatching {
                                    startActivity(PermissionStatusProvider.accessibilitySettingsIntent())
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
                            onDone = { popBack() },
                        )
                    }
                }
            }
        }
    }
}
