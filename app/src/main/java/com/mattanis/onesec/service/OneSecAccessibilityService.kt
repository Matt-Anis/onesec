package com.mattanis.onesec.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.mattanis.onesec.OneSecApp
import com.mattanis.onesec.core.model.OneSecState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OneSecAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var latestState: OneSecState = OneSecState()

    private var screenOffReceiverRegistered = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                OneSecApp.from(this@OneSecAccessibilityService)
                    .interceptionEngine
                    .onScreenOff(latestState.settings.resetCooldownOnScreenOff)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = OneSecApp.from(this)
        serviceScope.launch {
            app.repository.state.collectLatest { state ->
                latestState = state
            }
        }
        if (!screenOffReceiverRegistered) {
            registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
            screenOffReceiverRegistered = true
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val targetPackage = event.packageName?.toString() ?: return

        val engine = OneSecApp.from(this).interceptionEngine
        val decision = engine.onForegroundPackageChanged(
            packageName = targetPackage,
            state = latestState,
            transientPackages = buildTransientPackages(),
        )

        if (decision is InterceptionDecision.Intercept) {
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
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (screenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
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
}
