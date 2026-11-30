package com.mattanis.onesec.core.limits

import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.core.model.LiveForegroundSession
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class GroupLimitStatus(
    val group: LimitGroup,
    val usedMs: Long,
    val limitMs: Long,
    val remainingMs: Long,
    val isExceeded: Boolean,
    val resetsAtMs: Long,
    val perAppUsageMs: Map<String, Long>,
) {
    val progress: Float
        get() = if (limitMs <= 0L) 1f else (usedMs.toFloat() / limitMs.toFloat()).coerceIn(0f, 1f)
}

data class LimitCheckResult(
    val isBlocked: Boolean,
    val matchedGroup: LimitGroup?,
    val usedMs: Long,
    val limitMs: Long,
    val remainingMs: Long,
    val resetsAtMs: Long,
)

object LimitEvaluationEngine {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun windowBounds(
        period: LimitPeriod,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<Long, Long> {
        val zoned = Instant.ofEpochMilli(nowMs).atZone(zoneId)
        return when (period) {
            LimitPeriod.PER_HOUR -> {
                val start = zoned.withMinute(0).withSecond(0).withNano(0)
                val end = start.plusHours(1)
                start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
            }

            LimitPeriod.PER_DAY -> {
                val start = zoned.toLocalDate().atStartOfDay(zoneId)
                val end = start.plusDays(1)
                start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
            }
        }
    }

    fun computeUsageMsInWindow(
        sessions: List<AppUsageSessionRecord>,
        liveSession: LiveForegroundSession?,
        targetPackages: Set<String>,
        windowStartMs: Long,
        nowMs: Long,
    ): Long {
        if (targetPackages.isEmpty() || nowMs <= windowStartMs) return 0L
        var total = 0L

        for (session in sessions) {
            if (session.packageName !in targetPackages) continue
            val start = maxOf(session.startMs, windowStartMs)
            val end = minOf(session.endMs, nowMs)
            if (end > start) {
                total += (end - start)
            }
        }

        if (liveSession != null && liveSession.packageName in targetPackages) {
            val start = maxOf(liveSession.startedAtMs, windowStartMs)
            if (nowMs > start) {
                total += (nowMs - start)
            }
        }

        return total
    }

    fun evaluateGroupStatus(
        group: LimitGroup,
        sessions: List<AppUsageSessionRecord>,
        liveSession: LiveForegroundSession?,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): GroupLimitStatus {
        val (windowStart, windowEnd) = windowBounds(group.period, nowMs, zoneId)
        val perApp = LinkedHashMap<String, Long>(group.packageNames.size)
        for (pkg in group.packageNames) {
            perApp[pkg] = computeUsageMsInWindow(
                sessions = sessions,
                liveSession = liveSession,
                targetPackages = setOf(pkg),
                windowStartMs = windowStart,
                nowMs = nowMs,
            )
        }

        val effectiveUsedMs = when (group.scope) {
            LimitScope.COMBINED -> perApp.values.sum()
            LimitScope.PER_APP -> perApp.values.maxOrNull() ?: 0L
        }
        val limitMs = group.limitMs
        val remainingMs = (limitMs - effectiveUsedMs).coerceAtLeast(0L)

        return GroupLimitStatus(
            group = group,
            usedMs = effectiveUsedMs,
            limitMs = limitMs,
            remainingMs = remainingMs,
            isExceeded = effectiveUsedMs >= limitMs,
            resetsAtMs = windowEnd,
            perAppUsageMs = perApp,
        )
    }

    fun evaluatePackage(
        packageName: String,
        groups: List<LimitGroup>,
        sessions: List<AppUsageSessionRecord>,
        liveSession: LiveForegroundSession?,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LimitCheckResult {
        val matching = groups.filter { it.enabled && packageName in it.packageNames }
        if (matching.isEmpty()) {
            return LimitCheckResult(
                isBlocked = false,
                matchedGroup = null,
                usedMs = 0L,
                limitMs = 0L,
                remainingMs = Long.MAX_VALUE,
                resetsAtMs = 0L,
            )
        }

        var tightest: LimitCheckResult? = null

        for (group in matching) {
            val (windowStart, windowEnd) = windowBounds(group.period, nowMs, zoneId)
            val targetSet = when (group.scope) {
                LimitScope.COMBINED -> group.packageNames
                LimitScope.PER_APP -> setOf(packageName)
            }
            val usedMs = computeUsageMsInWindow(
                sessions = sessions,
                liveSession = liveSession,
                targetPackages = targetSet,
                windowStartMs = windowStart,
                nowMs = nowMs,
            )
            val limitMs = group.limitMs
            val remainingMs = (limitMs - usedMs).coerceAtLeast(0L)
            val blocked = usedMs >= limitMs

            val candidate = LimitCheckResult(
                isBlocked = blocked,
                matchedGroup = group,
                usedMs = usedMs,
                limitMs = limitMs,
                remainingMs = remainingMs,
                resetsAtMs = windowEnd,
            )

            if (blocked) {
                return candidate
            }

            if (tightest == null || candidate.remainingMs < tightest.remainingMs) {
                tightest = candidate
            }
        }

        return tightest ?: LimitCheckResult(
            isBlocked = false,
            matchedGroup = null,
            usedMs = 0L,
            limitMs = 0L,
            remainingMs = Long.MAX_VALUE,
            resetsAtMs = 0L,
        )
    }

    fun formatDurationMs(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1_000L).toInt()
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            totalSec > 0 -> "${seconds}s"
            else -> "0m"
        }
    }

    fun formatResetDescription(
        period: LimitPeriod,
        resetsAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val remainingMs = (resetsAtMs - nowMs).coerceAtLeast(0L)
        val remainingLabel = formatDurationMs(remainingMs)
        return when (period) {
            LimitPeriod.PER_DAY -> "Resets at midnight · in $remainingLabel"
            LimitPeriod.PER_HOUR -> {
                val resetTime = Instant.ofEpochMilli(resetsAtMs).atZone(zoneId).format(timeFormatter)
                "Resets at $resetTime · in $remainingLabel"
            }
        }
    }
}
