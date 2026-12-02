package com.mattanis.onesec.service

import com.mattanis.onesec.core.limits.LimitCheckResult
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitPeriod

enum class ChronometerMode {
    NONE,
    COUNT_UP,
    COUNT_DOWN,
}

data class StatusNotificationContent(
    val title: String,
    val text: String,
    val progressMax: Int = 0,
    val progressCurrent: Int = 0,
    val chronometerMode: ChronometerMode = ChronometerMode.NONE,
    val chronometerBaseEpochMs: Long = 0L,
    val nextUpdateIntervalMs: Long = 0L,
)

object StatusNotificationFormatter {

    const val INTERVAL_LIMIT_PROGRESS_MS: Long = 30_000L
    const val INTERVAL_ACTIVE_APP_MS: Long = 60_000L
    const val INTERVAL_IDLE_MS: Long = 0L

    fun build(
        todayScreenTimeMs: Long,
        todayUnlockCount: Int,
        guardingEnabled: Boolean,
        activeAppLabel: String?,
        activeLimitCheck: LimitCheckResult?,
        hasLiveSession: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): StatusNotificationContent {
        val safeTodayMs = todayScreenTimeMs.coerceAtLeast(0L)
        val screenTimeLabel = LimitEvaluationEngine.formatDurationMs(safeTodayMs)
        val matchedGroup = activeLimitCheck?.matchedGroup

        if (activeLimitCheck != null && matchedGroup != null) {
            val appName = activeAppLabel?.takeIf { it.isNotBlank() } ?: matchedGroup.name
            val periodLabel = when (matchedGroup.period) {
                LimitPeriod.PER_HOUR -> "hourly"
                LimitPeriod.PER_DAY -> "daily"
            }
            val periodTitle = when (matchedGroup.period) {
                LimitPeriod.PER_HOUR -> "Hourly limit"
                LimitPeriod.PER_DAY -> "Daily limit"
            }
            val usedLabel = LimitEvaluationEngine.formatDurationMs(activeLimitCheck.usedMs)
            val limitLabel = LimitEvaluationEngine.formatDurationMs(activeLimitCheck.limitMs)

            val maxSec = (activeLimitCheck.limitMs / 1_000L)
                .coerceIn(1L, Int.MAX_VALUE.toLong())
                .toInt()
            val usedSec = (activeLimitCheck.usedMs / 1_000L)
                .coerceIn(0L, maxSec.toLong())
                .toInt()

            if (activeLimitCheck.remainingMs <= 0L) {
                return StatusNotificationContent(
                    title = "$appName · Limit reached",
                    text = "Today: $screenTimeLabel · ${matchedGroup.name} ($usedLabel / $limitLabel $periodLabel)",
                    progressMax = maxSec,
                    progressCurrent = maxSec,
                    chronometerMode = ChronometerMode.NONE,
                    chronometerBaseEpochMs = 0L,
                    nextUpdateIntervalMs = INTERVAL_IDLE_MS,
                )
            }

            val titleQualifier = if (appName.equals(matchedGroup.name, ignoreCase = true)) {
                periodTitle
            } else {
                matchedGroup.name
            }

            return StatusNotificationContent(
                title = "$appName · $titleQualifier",
                text = "Today: $screenTimeLabel · $usedLabel / $limitLabel $periodLabel",
                progressMax = maxSec,
                progressCurrent = usedSec,
                chronometerMode = ChronometerMode.COUNT_DOWN,
                chronometerBaseEpochMs = nowMs + activeLimitCheck.remainingMs,
                nextUpdateIntervalMs = INTERVAL_LIMIT_PROGRESS_MS,
            )
        }

        val unlocksPart = when (todayUnlockCount) {
            0 -> "No unlocks yet"
            1 -> "1 unlock"
            else -> "$todayUnlockCount unlocks"
        }
        val guardPart = if (guardingEnabled) "Guard active" else "Guard paused"

        return if (hasLiveSession) {
            StatusNotificationContent(
                title = "Screen time today",
                text = "$unlocksPart · $guardPart",
                progressMax = 0,
                progressCurrent = 0,
                chronometerMode = ChronometerMode.COUNT_UP,
                chronometerBaseEpochMs = (nowMs - safeTodayMs).coerceAtLeast(0L),
                nextUpdateIntervalMs = INTERVAL_ACTIVE_APP_MS,
            )
        } else {
            StatusNotificationContent(
                title = "Screen time today · $screenTimeLabel",
                text = "$unlocksPart · $guardPart",
                progressMax = 0,
                progressCurrent = 0,
                chronometerMode = ChronometerMode.NONE,
                chronometerBaseEpochMs = 0L,
                nextUpdateIntervalMs = INTERVAL_IDLE_MS,
            )
        }
    }
}
