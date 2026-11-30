package com.mattanis.onesec.core.limits

import com.mattanis.onesec.core.analytics.AnalyticsRange
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class GroupBlockStatRow(
    val groupId: Long,
    val groupName: String,
    val blocksCount: Int,
    val usageMs: Long,
)

data class LimitRangeStats(
    val totalBlocks: Int = 0,
    val totalUsageMs: Long = 0L,
    val dailyAverageBlocks: Float = 0f,
    val dailyAverageUsageMs: Long = 0L,
    val groupRows: List<GroupBlockStatRow> = emptyList(),
)

object LimitStatsCalculator {

    fun computeForRange(
        groups: List<LimitGroup>,
        blockEvents: List<BlockEventRecord>,
        usageSessions: List<AppUsageSessionRecord>,
        range: AnalyticsRange,
        periodOffset: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LimitRangeStats {
        val safeOffset = periodOffset.coerceAtLeast(0)
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()

        val earliestBlockDate = blockEvents.minOfOrNull {
            Instant.ofEpochMilli(it.timestampMs).atZone(zoneId).toLocalDate()
        }
        val earliestSessionDate = usageSessions.minOfOrNull {
            Instant.ofEpochMilli(it.startMs).atZone(zoneId).toLocalDate()
        }
        val earliestDate = listOfNotNull(earliestBlockDate, earliestSessionDate).minOrNull() ?: today
        val activeDaysSpan = (ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1).coerceAtLeast(1)

        val windowStartMs: Long
        val windowEndMs: Long
        val spanDays: Int

        when (range) {
            AnalyticsRange.DAY -> {
                val targetDate = today.minusDays(safeOffset.toLong())
                windowStartMs = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(nowMs, targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli())
                spanDays = 1
            }

            AnalyticsRange.WEEK -> {
                val endDate = today.minusDays(safeOffset * 7L)
                val startDate = endDate.minusDays(6L)
                windowStartMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(nowMs, endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli())
                spanDays = 7
            }

            AnalyticsRange.MONTH -> {
                val targetMonth = YearMonth.from(today).minusMonths(safeOffset.toLong())
                val startDate = targetMonth.atDay(1)
                val endExclusive = targetMonth.plusMonths(1).atDay(1)
                windowStartMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(nowMs, endExclusive.atStartOfDay(zoneId).toInstant().toEpochMilli())
                spanDays = if (safeOffset == 0) today.dayOfMonth.coerceAtLeast(1) else targetMonth.lengthOfMonth()
            }

            AnalyticsRange.AVERAGE -> {
                windowStartMs = earliestDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = nowMs
                spanDays = activeDaysSpan
            }
        }

        val scopedBlocks = blockEvents.filter { it.timestampMs in windowStartMs..windowEndMs }
        val allLimitedPackages = groups.flatMap { it.packageNames }.toSet()
        val totalUsageMs = if (allLimitedPackages.isEmpty()) {
            0L
        } else {
            LimitEvaluationEngine.computeUsageMsInWindow(
                sessions = usageSessions,
                liveSession = null,
                targetPackages = allLimitedPackages,
                windowStartMs = windowStartMs,
                nowMs = windowEndMs,
            )
        }

        val blocksByGroup = scopedBlocks.groupBy { it.groupId }
        val knownGroupIds = groups.map { it.id }.toSet()

        val rows = mutableListOf<GroupBlockStatRow>()
        for (group in groups) {
            val groupUsage = LimitEvaluationEngine.computeUsageMsInWindow(
                sessions = usageSessions,
                liveSession = null,
                targetPackages = group.packageNames,
                windowStartMs = windowStartMs,
                nowMs = windowEndMs,
            )
            val blockCount = blocksByGroup[group.id]?.size ?: 0
            if (groupUsage > 0L || blockCount > 0) {
                rows.add(
                    GroupBlockStatRow(
                        groupId = group.id,
                        groupName = group.name,
                        blocksCount = blockCount,
                        usageMs = groupUsage,
                    ),
                )
            }
        }

        // Preserve historical block counts for deleted groups if present in this window
        for ((groupId, events) in blocksByGroup) {
            if (groupId !in knownGroupIds && events.isNotEmpty()) {
                rows.add(
                    GroupBlockStatRow(
                        groupId = groupId,
                        groupName = events.first().groupName,
                        blocksCount = events.size,
                        usageMs = 0L,
                    ),
                )
            }
        }

        val sortedRows = rows.sortedWith(
            compareByDescending<GroupBlockStatRow> { it.blocksCount }
                .thenByDescending { it.usageMs }
                .thenBy { it.groupName.lowercase() },
        )

        return LimitRangeStats(
            totalBlocks = scopedBlocks.size,
            totalUsageMs = totalUsageMs,
            dailyAverageBlocks = scopedBlocks.size.toFloat() / spanDays.toFloat(),
            dailyAverageUsageMs = totalUsageMs / spanDays.toLong(),
            groupRows = sortedRows,
        )
    }
}
