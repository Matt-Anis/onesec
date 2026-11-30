package com.mattanis.onesec.feature.interception

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mattanis.onesec.OneSecApp
import com.mattanis.onesec.core.analytics.AppAttemptSummary
import com.mattanis.onesec.core.analytics.InterceptionOutcome
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.service.InterceptionContract
import kotlinx.coroutines.launch

class InterceptionActivity : ComponentActivity() {

    private var targetPackage by mutableStateOf("")
    private var delaySeconds by mutableIntStateOf(PauseSettings.DEFAULT_GLOBAL_DELAY_SECONDS)
    private var appLabel by mutableStateOf("")
    private var isPreview by mutableStateOf(false)
    private var sessionNonce by mutableIntStateOf(0)
    private var currentEventId by mutableLongStateOf(0L)
    private var attemptSummary by mutableStateOf<AppAttemptSummary?>(null)
    private var handledByUserAction = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        if (!extractIntentExtras(intent)) {
            finish()
            return
        }

        // Pressing Back exits mindfully to Home rather than bypassing into the guarded app.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handleLeave()
                }
            },
        )

        val app = OneSecApp.from(this)

        setContent {
            val state by app.repository.state.collectAsState(initial = OneSecState())

            LaunchedEffect(targetPackage, isPreview, sessionNonce) {
                if (isPreview) {
                    appLabel = "Preview"
                    currentEventId = 0L
                    attemptSummary = AppAttemptSummary(attemptsLast24h = 4, attemptsLast7d = 19)
                } else {
                    val resolved = app.installedAppsProvider.loadAppLabel(targetPackage)
                    if (!resolved.isNullOrBlank()) {
                        appLabel = resolved
                    }
                    val eventId = app.analyticsRepository.recordAttemptStart(
                        packageName = targetPackage,
                        delaySeconds = delaySeconds,
                    )
                    currentEventId = eventId
                    attemptSummary = app.analyticsRepository.getAppAttemptSummary(targetPackage)
                }
            }

            OneSecTheme {
                InterceptionScreen(
                    appLabel = appLabel.ifBlank { targetPackage },
                    totalDelaySeconds = delaySeconds,
                    animationStyle = state.settings.animationStyle,
                    showAttempts = state.settings.showAttemptsOnPause,
                    showSeconds = state.settings.showSecondsOnPause,
                    attemptSummary = attemptSummary,
                    sessionKey = sessionNonce,
                    onLeave = { handleLeave() },
                    onContinue = { handleContinue(state.settings.cooldownMinutes) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handledByUserAction = false
        extractIntentExtras(intent)
    }

    override fun onDestroy() {
        if (!handledByUserAction && targetPackage.isNotBlank() && !isPreview) {
            OneSecApp.from(this).interceptionEngine.onInterceptionDismissed(targetPackage)
        }
        super.onDestroy()
    }

    private fun extractIntentExtras(intent: Intent?): Boolean {
        val pkg = intent?.getStringExtra(InterceptionContract.EXTRA_TARGET_PACKAGE)?.trim().orEmpty()
        if (pkg.isEmpty()) return false
        val delay = intent?.getIntExtra(
            InterceptionContract.EXTRA_DELAY_SECONDS,
            PauseSettings.DEFAULT_GLOBAL_DELAY_SECONDS,
        ) ?: PauseSettings.DEFAULT_GLOBAL_DELAY_SECONDS

        targetPackage = pkg
        delaySeconds = PauseConfigResolver.clampDelaySeconds(delay)
        isPreview = intent?.getBooleanExtra(InterceptionContract.EXTRA_IS_PREVIEW, false) ?: false
        appLabel = if (isPreview) "Preview" else pkg.substringAfterLast('.')
        currentEventId = 0L
        attemptSummary = null
        sessionNonce += 1
        return true
    }

    private fun handleLeave() {
        if (handledByUserAction) return
        handledByUserAction = true
        if (isPreview) {
            finish()
            return
        }
        val app = OneSecApp.from(this)
        val eventId = currentEventId
        app.interceptionEngine.onUserLeft(targetPackage)
        app.appScope.launch {
            app.analyticsRepository.updateOutcome(eventId, InterceptionOutcome.LEFT)
            app.repository.recordMindfulExit()
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun handleContinue(cooldownMinutes: Int) {
        if (handledByUserAction) return
        handledByUserAction = true
        if (isPreview) {
            finish()
            return
        }
        val app = OneSecApp.from(this)
        val eventId = currentEventId
        app.interceptionEngine.onUserContinued(targetPackage, cooldownMinutes)
        app.usageTracker.onAppEntered(targetPackage)
        app.appScope.launch {
            app.analyticsRepository.updateOutcome(eventId, InterceptionOutcome.CONTINUED)
            app.repository.recordContinuedSession()
        }
        finish()
    }
}
