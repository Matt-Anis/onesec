package com.mattanis.onesec.feature.limits

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mattanis.onesec.OneSecApp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.service.BlockContract

class BlockedActivity : ComponentActivity() {

    private var groupId by mutableLongStateOf(0L)
    private var groupName by mutableStateOf("Limit")
    private var targetPackage by mutableStateOf("")
    private var appLabel by mutableStateOf("")
    private var scope by mutableStateOf(LimitScope.COMBINED)
    private var period by mutableStateOf(LimitPeriod.PER_DAY)
    private var usedMs by mutableLongStateOf(0L)
    private var limitMs by mutableLongStateOf(0L)
    private var resetsAtMs by mutableLongStateOf(0L)
    private var blocksToday by mutableIntStateOf(0)
    private var sessionNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        if (!extractExtras(intent)) {
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    returnHome()
                }
            },
        )

        val app = OneSecApp.from(this)

        setContent {
            LaunchedEffect(targetPackage, groupId, sessionNonce) {
                val resolved = app.installedAppsProvider.loadAppLabel(targetPackage)
                if (!resolved.isNullOrBlank()) {
                    appLabel = resolved
                }
                if (groupId > 0L) {
                    val (dayStartMs, _) = LimitEvaluationEngine.windowBounds(
                        period = LimitPeriod.PER_DAY,
                        nowMs = System.currentTimeMillis(),
                    )
                    blocksToday = app.limitRepository.countBlocksForGroupSince(groupId, dayStartMs)
                }
            }

            OneSecTheme {
                BlockedScreen(
                    groupName = groupName,
                    appLabel = appLabel.ifBlank { targetPackage },
                    scope = scope,
                    period = period,
                    usedMs = usedMs,
                    limitMs = limitMs,
                    resetsAtMs = resetsAtMs,
                    blocksToday = blocksToday,
                    onReturnHome = { returnHome() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractExtras(intent)
    }

    private fun extractExtras(intent: Intent?): Boolean {
        val pkg = intent?.getStringExtra(BlockContract.EXTRA_TARGET_PACKAGE)?.trim().orEmpty()
        if (pkg.isEmpty()) return false
        groupId = intent?.getLongExtra(BlockContract.EXTRA_GROUP_ID, 0L) ?: 0L
        groupName = intent?.getStringExtra(BlockContract.EXTRA_GROUP_NAME)?.ifBlank { "Limit" } ?: "Limit"
        targetPackage = pkg
        appLabel = pkg.substringAfterLast('.')
        scope = LimitScope.fromRaw(intent?.getStringExtra(BlockContract.EXTRA_SCOPE))
        period = LimitPeriod.fromRaw(intent?.getStringExtra(BlockContract.EXTRA_PERIOD))
        usedMs = intent?.getLongExtra(BlockContract.EXTRA_USED_MS, 0L) ?: 0L
        limitMs = intent?.getLongExtra(BlockContract.EXTRA_LIMIT_MS, 0L) ?: 0L
        resetsAtMs = intent?.getLongExtra(BlockContract.EXTRA_RESETS_AT_MS, 0L) ?: 0L
        blocksToday = 0
        sessionNonce += 1
        return true
    }

    private fun returnHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}
