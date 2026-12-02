package com.mattanis.onesec.service

import com.mattanis.onesec.core.limits.LimitCheckResult
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitPeriod

data class StatusNotificationContent(
    val title: String,
    val text: String,
    val progressMax: Int = 0,
    val progressCurrent: Int = 0,
    val nextUpdateIntervalMs: Long = 0L,
)

object StatusNotificationFormatter {

    const val INTERVAL_FINAL_MINUTE_MS: Long = 5_000L
    const val INTERVAL_LOW_REMAINING_MS: Long = 15_000L
    const val INTERVAL_ACTIVE_APP_MS: Long = 30_000L
    const val INTERVAL_IDLE_MS: Long = 0L

    fun build(
        todayScreenTimeMs: Long,
        todayUnlockCount: Int,
        guardingEnabled: Boolean,
        activeAppLabel: String?,
        activeLimitCheck: LimitCheckResult?,
        hasLiveSession: Boolean,
    ): StatusNotificationContent {
        val screenTimeLabel = LimitEvaluationEngine.formatDurationMs(todayScreenTimeMs)
        val matchedGroup = activeLimitCheck?.matchedGroup

        if (activeLimitCheck != null && matchedGroup != null) {
            val appName = activeAppLabel?.takeIf { it.isNotBlank() } ?: matchedGroup.name
            val remainingText = if (activeLimitCheck.remainingMs <= 0L) {
                "Limit reached"
            } else {
                "${LimitEvaluationEngine.formatDurationMs(activeLimitCheck.remainingMs)} left"
            }
            val periodLabel = when (matchedGroup.period) {
                LimitPeriod.PER_HOUR -> "hourly"
                LimitPeriod.PER_DAY -> "daily"
            }
            val usedLabel = LimitEvaluationEngine.formatDurationMs(activeLimitCheck.usedMs)
            val limitLabel = LimitEvaluationEngine.formatDurationMs(activeLimitCheck.limitMs)

            val maxSec = (activeLimitCheck.limitMs / 1_000L)
                .coerceIn(1L, Int.MAX_VALUE.toLong())
                .toInt()
            val usedSec = (activeLimitCheck.usedMs / 1_000L)
                .coerceIn(0L, maxSec.toLong())
                .toInt()

            val intervalMs = when {
                activeLimitCheck.remainingMs <= 60_000L -> INTERVAL_FINAL_MINUTE_MS
                activeLimitCheck.remainingMs <= 5 * 60_000L -> INTERVAL_LOW_REMAINING_MS
                else -> INTERVAL_ACTIVE_APP_MS
            }

            return StatusNotificationContent(
                title = "$appName · $remainingText",
                text = "Today: $screenTimeLabel · ${matchedGroup.name} ($usedLabel / $limitLabel $periodLabel)",
                progressMax = maxSec,
                progressCurrent = usedSec,
                nextUpdateIntervalMs = intervalMs,
            )
        }

        val unlocksPart = when (todayUnlockCount) {
            0 -> "No unlocks yet"
            1 -> "1 unlock"
            else -> "$todayUnlockCount unlocks"
        }
        val guardPart = if (guardingEnabled) "Guard active" else "Guard paused"

        return StatusNotificationContent(
            title = "Screen time today · $screenTimeLabel",
            text = "$unlocksPart · $guardPart",
            progressMax = 0,
            progressCurrent = 0,
            nextUpdateIntervalMs = if (hasLiveSession) INTERVAL_ACTIVE_APP_MS else INTERVAL_IDLE_MS,
        )
    }
}
