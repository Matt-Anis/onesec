package com.mattanis.onesec.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.mattanis.onesec.OneSecApp
import com.mattanis.onesec.R
import com.mattanis.onesec.core.analytics.AppAttemptSummary
import com.mattanis.onesec.core.analytics.InterceptionOutcome
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.feature.interception.InterceptionScreen
import com.mattanis.onesec.feature.limits.BlockedScreen
import kotlinx.coroutines.launch

/**
 * Renders full-screen Pause and Limit-Blocked overlays via WindowManager (TYPE_APPLICATION_OVERLAY).
 *
 * Hosting Compose UI directly in an overlay window bypasses OEM Background Activity Launch
 * restrictions (ColorOS / Realme UI, MIUI / HyperOS, OriginOS, etc.) that silently abort
 * startActivity() from background services even when SYSTEM_ALERT_WINDOW is granted.
 */
class OneSecOverlayController(
    private val serviceContext: Context,
) {
    enum class Mode {
        INTERCEPTION,
        BLOCKED,
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager =
        serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var rootView: OverlayHostLayout? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var pendingDismissRunnable: Runnable? = null

    var activeMode: Mode? = null
        private set

    var activeTargetPackage: String? = null
        private set

    val isShowing: Boolean
        get() = rootView != null

    fun isShowingFor(packageName: String): Boolean =
        rootView != null && activeTargetPackage == packageName

    fun showInterception(
        targetPackage: String,
        delaySeconds: Int,
        onContinued: (PauseSettings) -> Unit,
        onLeft: () -> Unit,
    ): Boolean {
        if (!Settings.canDrawOverlays(serviceContext)) return false

        val clampedDelay = PauseConfigResolver.clampDelaySeconds(delaySeconds)
        val app = OneSecApp.from(serviceContext)
        var handled = false
        var currentEventId = 0L

        fun handleLeave() {
            if (handled) return
            handled = true
            val eventId = currentEventId
            app.interceptionEngine.onUserLeft(targetPackage)
            app.appScope.launch {
                if (eventId > 0L) {
                    app.analyticsRepository.updateOutcome(eventId, InterceptionOutcome.LEFT)
                }
                app.repository.recordMindfulExit()
            }
            onLeft()
            launchHomeAndDismiss()
        }

        fun handleContinue(settings: PauseSettings) {
            if (handled) return
            handled = true
            val eventId = currentEventId
            app.interceptionEngine.onUserContinued(targetPackage, settings)
            app.appScope.launch {
                if (eventId > 0L) {
                    app.analyticsRepository.updateOutcome(eventId, InterceptionOutcome.CONTINUED)
                }
                app.repository.recordContinuedSession()
            }
            dismiss()
            onContinued(settings)
        }

        return attachOverlay(
            mode = Mode.INTERCEPTION,
            targetPackage = targetPackage,
            onBackPressed = { handleLeave() },
        ) {
            val state by app.repository.state.collectAsState(initial = OneSecState())
            var appLabel by remember(targetPackage) {
                mutableStateOf(fallbackLabel(targetPackage))
            }
            var attemptSummary by remember(targetPackage) {
                mutableStateOf<AppAttemptSummary?>(null)
            }

            LaunchedEffect(targetPackage, clampedDelay) {
                val resolved = runCatching {
                    app.installedAppsProvider.loadAppLabel(targetPackage)
                }.getOrNull()
                if (!resolved.isNullOrBlank()) {
                    appLabel = resolved
                }
                currentEventId = runCatching {
                    app.analyticsRepository.recordAttemptStart(
                        packageName = targetPackage,
                        delaySeconds = clampedDelay,
                    )
                }.getOrDefault(0L)
                attemptSummary = runCatching {
                    app.analyticsRepository.getAppAttemptSummary(targetPackage)
                }.getOrNull()
            }

            OneSecTheme {
                InterceptionScreen(
                    appLabel = appLabel.ifBlank { targetPackage },
                    totalDelaySeconds = clampedDelay,
                    animationStyle = state.settings.animationStyle,
                    showAttempts = state.settings.showAttemptsOnPause,
                    showSeconds = state.settings.showSecondsOnPause,
                    attemptSummary = attemptSummary,
                    sessionKey = 1,
                    onLeave = { handleLeave() },
                    onContinue = { handleContinue(state.settings) },
                )
            }
        }
    }

    fun showBlocked(
        group: LimitGroup,
        targetPackage: String,
        usedMs: Long,
        limitMs: Long,
        resetsAtMs: Long,
        onReturnHome: () -> Unit,
    ): Boolean {
        if (!Settings.canDrawOverlays(serviceContext)) return false

        val app = OneSecApp.from(serviceContext)
        var handled = false

        fun handleReturnHome() {
            if (handled) return
            handled = true
            onReturnHome()
            launchHomeAndDismiss()
        }

        return attachOverlay(
            mode = Mode.BLOCKED,
            targetPackage = targetPackage,
            onBackPressed = { handleReturnHome() },
        ) {
            var appLabel by remember(targetPackage) {
                mutableStateOf(fallbackLabel(targetPackage))
            }
            var blocksToday by remember(group.id, targetPackage) {
                mutableIntStateOf(0)
            }

            LaunchedEffect(group.id, targetPackage) {
                val resolved = runCatching {
                    app.installedAppsProvider.loadAppLabel(targetPackage)
                }.getOrNull()
                if (!resolved.isNullOrBlank()) {
                    appLabel = resolved
                }
                if (group.id > 0L) {
                    val (dayStartMs, _) = LimitEvaluationEngine.windowBounds(
                        period = LimitPeriod.PER_DAY,
                        nowMs = System.currentTimeMillis(),
                    )
                    blocksToday = runCatching {
                        app.limitRepository.countBlocksForGroupSince(group.id, dayStartMs)
                    }.getOrDefault(0)
                }
            }

            OneSecTheme {
                BlockedScreen(
                    groupName = group.name.ifBlank { "Limit" },
                    appLabel = appLabel.ifBlank { targetPackage },
                    scope = group.scope,
                    period = group.period,
                    usedMs = usedMs,
                    limitMs = limitMs,
                    resetsAtMs = resetsAtMs,
                    blocksToday = blocksToday,
                    onReturnHome = { handleReturnHome() },
                )
            }
        }
    }

    fun dismiss() {
        cancelPendingDismiss()
        val view = rootView
        val owner = lifecycleOwner
        rootView = null
        lifecycleOwner = null
        activeMode = null
        activeTargetPackage = null

        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        owner?.destroy()
    }

    private fun launchHomeAndDismiss() {
        // Launch Home while the overlay window is still attached and visible so the process holds
        // a visible window during the launcher transition, then remove the overlay cleanly.
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { serviceContext.startActivity(homeIntent) }

        cancelPendingDismiss()
        val runnable = Runnable {
            pendingDismissRunnable = null
            dismiss()
        }
        pendingDismissRunnable = runnable
        mainHandler.postDelayed(runnable, HOME_DISMISS_DELAY_MS)
    }

    private fun cancelPendingDismiss() {
        pendingDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDismissRunnable = null
    }

    private fun attachOverlay(
        mode: Mode,
        targetPackage: String,
        onBackPressed: () -> Unit,
        content: @Composable () -> Unit,
    ): Boolean {
        dismiss()

        val themedContext = ContextThemeWrapper(serviceContext, R.style.Theme_OneSec)
        val owner = OverlayLifecycleOwner()
        owner.createAndResume()

        val composeView = ComposeView(themedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent(content)
        }

        val host = OverlayHostLayout(themedContext, onBackPressed).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.OPAQUE,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }

        val added = runCatching {
            windowManager.addView(host, layoutParams)
            true
        }.getOrElse {
            owner.destroy()
            false
        }

        if (!added) return false

        rootView = host
        lifecycleOwner = owner
        activeMode = mode
        activeTargetPackage = targetPackage
        host.requestFocus()
        return true
    }

    private fun fallbackLabel(pkg: String): String =
        pkg.substringAfterLast('.')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    private class OverlayHostLayout(
        context: Context,
        private val onBackPressed: () -> Unit,
    ) : FrameLayout(context) {

        private var backInvokedCallback: OnBackInvokedCallback? = null

        init {
            isFocusable = true
            isFocusableInTouchMode = true
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            requestFocus()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val callback = OnBackInvokedCallback { onBackPressed() }
                backInvokedCallback = callback
                runCatching {
                    findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        callback,
                    )
                }
            }
        }

        override fun onDetachedFromWindow() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val callback = backInvokedCallback
                backInvokedCallback = null
                if (callback != null) {
                    runCatching {
                        findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
                    }
                }
            }
            super.onDetachedFromWindow()
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    onBackPressed()
                }
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        SavedStateRegistryOwner,
        ViewModelStoreOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun createAndResume() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun destroy() {
            if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            viewModelStore.clear()
        }
    }

    companion object {
        private const val HOME_DISMISS_DELAY_MS: Long = 180L
    }
}
