package com.mattanis.onesec.core.analytics

import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.LiveForegroundSession
import com.mattanis.onesec.core.model.PhoneUnlockRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class AppUsageBreakdownRow(
    val packageName: String,
    val usageMs: Long,
    val dailyAverageMs: Long,
    val sharePercent: Int,
)

data class ScreenTimeTrendBar(
    val label: String,
    val durationMs: Long,
    val isHighlighted: Boolean = false,
)

data class PhoneUsageSnapshot(
    val range: AnalyticsRange = AnalyticsRange.DAY,
    val periodOffset: Int = 0,
    val periodLabel: String = "",
    val canStepForward: Boolean = false,
    val activeDaysSpan: Int = 1,
    val totalAllTimeUnlocks: Int = 0,
    val totalAllTimeSessions: Int = 0,
    val totalScreenTimeMs: Long = 0L,
    val dailyAverageScreenTimeMs: Long = 0L,
    val unlocksCount: Int = 0,
    val dailyAverageUnlocks: Float = 0f,
    val avgSessionPerUnlockMs: Long = 0L,
    val uniqueAppsUsed: Int = 0,
    val hourlyUnlocksCurve: List<HourlyPoint> = List(24) { HourlyPoint(it, 0f) },
    val allTimeHourlyUnlocksCurve: List<HourlyPoint> = List(24) { HourlyPoint(it, 0f) },
    val peakUnlockHour: Int? = null,
    val peakUnlockHourValue: Float = 0f,
    val trendTitle: String? = null,
    val screenTimeTrendBars: List<ScreenTimeTrendBar> = emptyList(),
    val topApps: List<AppUsageBreakdownRow> = emptyList(),
)

object PhoneUsageCalculator {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val weekdayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    fun computeForRange(
        sessions: List<AppUsageSessionRecord>,
        unlocks: List<PhoneUnlockRecord>,
        range: AnalyticsRange,
        periodOffset: Int = 0,
        excludedPackages: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PhoneUsageSnapshot {
        val safeOffset = periodOffset.coerceAtLeast(0)
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()

        val validSessions = sessions.filter { session ->
            session.packageName.isNotBlank() &&
                session.packageName !in excludedPackages &&
                session.endMs > session.startMs
        }

        val earliestSessionDate = validSessions.minOfOrNull {
            Instant.ofEpochMilli(it.startMs).atZone(zoneId).toLocalDate()
        }
        val earliestUnlockDate = unlocks.minOfOrNull {
            Instant.ofEpochMilli(it.timestampMs).atZone(zoneId).toLocalDate()
        }
        val earliestDate = listOfNotNull(earliestSessionDate, earliestUnlockDate).minOrNull() ?: today
        val activeDaysSpan = (ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1).coerceAtLeast(1)

        val windowStartMs: Long
        val windowEndMs: Long
        val spanDays: Int
        val periodLabel: String
        val trendTitle: String?
        val trendBars: List<ScreenTimeTrendBar>

        when (range) {
            AnalyticsRange.DAY -> {
                val targetDate = today.minusDays(safeOffset.toLong())
                windowStartMs = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(nowMs, targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli())
                spanDays = 1
                periodLabel = when (safeOffset) {
                    0 -> "Today · ${targetDate.format(shortDateFormatter)}"
                    1 -> "Yesterday · ${targetDate.format(shortDateFormatter)}"
                    else -> targetDate.format(weekdayDateFormatter)
                }
                trendTitle = null
                trendBars = emptyList()
            }

            AnalyticsRange.WEEK -> {
                val endDate = today.minusDays(safeOffset * 7L)
                val startDate = endDate.minusDays(6L)
                val weekDates = (0L..6L).map { startDate.plusDays(it) }
                windowStartMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(nowMs, endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli())
                spanDays = 7
                periodLabel = if (safeOffset == 0) {
                    "Last 7 days · ${startDate.format(shortDateFormatter)} – ${endDate.format(shortDateFormatter)}"
                } else {
                    "${startDate.format(shortDateFormatter)} – ${endDate.format(shortDateFormatter)}"
                }
                trendTitle = "DAILY SCREEN TIME"
                trendBars = weekDates.map { date ->
                    val label = if (date == today) {
                        "Today"
                    } else {
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
                    }
                    ScreenTimeTrendBar(
                        label = label,
                        durationMs = totalDurationForDate(validSessions, date, nowMs, zoneId),
                        isHighlighted = date == today,
                    )
                }
            }

            AnalyticsRange.MONTH -> {
                val targetMonth = YearMonth.from(today).minusMonths(safeOffset.toLong())
                val daysInMonth = targetMonth.lengthOfMonth()
                val monthDates = (1..daysInMonth).map { targetMonth.atDay(it) }
                windowStartMs = targetMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = minOf(
                    nowMs,
                    targetMonth.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                )
                spanDays = if (safeOffset == 0) today.dayOfMonth.coerceAtLeast(1) else daysInMonth
                periodLabel = targetMonth.format(monthYearFormatter)
                trendTitle = "${targetMonth.format(monthYearFormatter).uppercase(Locale.US)} · SCREEN TIME"
                trendBars = monthDates.map { date ->
                    ScreenTimeTrendBar(
                        label = date.dayOfMonth.toString(),
                        durationMs = totalDurationForDate(validSessions, date, nowMs, zoneId),
                        isHighlighted = date == today,
                    )
                }
            }

            AnalyticsRange.AVERAGE -> {
                windowStartMs = earliestDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                windowEndMs = nowMs
                spanDays = activeDaysSpan
                periodLabel = "All-time · $activeDaysSpan ${if (activeDaysSpan == 1) "day" else "days"}"
                trendTitle = "AVG SCREEN TIME BY WEEKDAY"

                val weekdayTotalsMs = LongArray(7)
                val weekdayOccurrences = IntArray(7)
                var cursor = earliestDate
                while (!cursor.isAfter(today)) {
                    val idx = cursor.dayOfWeek.value - 1
                    weekdayOccurrences[idx]++
                    weekdayTotalsMs[idx] += totalDurationForDate(validSessions, cursor, nowMs, zoneId)
                    cursor = cursor.plusDays(1)
                }
                trendBars = DayOfWeek.entries.map { dow ->
                    val idx = dow.value - 1
                    val days = weekdayOccurrences[idx].coerceAtLeast(1)
                    ScreenTimeTrendBar(
                        label = dow.getDisplayName(TextStyle.SHORT, Locale.US),
                        durationMs = weekdayTotalsMs[idx] / days.toLong(),
                        isHighlighted = dow == today.dayOfWeek,
                    )
                }
            }
        }

        val scopedUnlocks = unlocks.filter { it.timestampMs in windowStartMs until windowEndMs }
        val unlocksCount = scopedUnlocks.size

        // Aggregate clamped foreground duration per app within the window
        val usageByPackage = LinkedHashMap<String, Long>()
        var totalScreenTimeMs = 0L
        for (session in validSessions) {
            val dur = clampedDurationMs(session, windowStartMs, windowEndMs)
            if (dur > 0L) {
                totalScreenTimeMs += dur
                usageByPackage[session.packageName] = (usageByPackage[session.packageName] ?: 0L) + dur
            }
        }

        val topApps = usageByPackage.entries
            .map { (pkg, ms) ->
                val share = if (totalScreenTimeMs > 0L) {
                    ((ms * 100L) / totalScreenTimeMs).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                AppUsageBreakdownRow(
                    packageName = pkg,
                    usageMs = ms,
                    dailyAverageMs = ms / spanDays.toLong(),
                    sharePercent = share,
                )
            }
            .sortedWith(
                compareByDescending<AppUsageBreakdownRow> { it.usageMs }
                    .thenBy { it.packageName },
            )

        // 24-hour unlock curves (normalized per day so selected period & all-time avg share the Y scale)
        val allTimeHourlyUnlocksCurve = buildHourlyUnlocksCurve(
            unlocks = unlocks,
            divisorDays = activeDaysSpan,
            zoneId = zoneId,
        )
        val hourlyUnlocksCurve = when (range) {
            AnalyticsRange.AVERAGE -> allTimeHourlyUnlocksCurve
            else -> buildHourlyUnlocksCurve(
                unlocks = scopedUnlocks,
                divisorDays = spanDays,
                zoneId = zoneId,
            )
        }
        val peakUnlock = hourlyUnlocksCurve.maxByOrNull { it.value }?.takeIf { it.value > 0f }

        return PhoneUsageSnapshot(
            range = range,
            periodOffset = if (range == AnalyticsRange.AVERAGE) 0 else safeOffset,
            periodLabel = periodLabel,
            canStepForward = range != AnalyticsRange.AVERAGE && safeOffset > 0,
            activeDaysSpan = activeDaysSpan,
            totalAllTimeUnlocks = unlocks.size,
            totalAllTimeSessions = validSessions.size,
            totalScreenTimeMs = totalScreenTimeMs,
            dailyAverageScreenTimeMs = totalScreenTimeMs / spanDays.toLong(),
            unlocksCount = unlocksCount,
            dailyAverageUnlocks = unlocksCount.toFloat() / spanDays.toFloat(),
            avgSessionPerUnlockMs = if (unlocksCount > 0) totalScreenTimeMs / unlocksCount.toLong() else 0L,
            uniqueAppsUsed = topApps.size,
            hourlyUnlocksCurve = hourlyUnlocksCurve,
            allTimeHourlyUnlocksCurve = allTimeHourlyUnlocksCurve,
            peakUnlockHour = peakUnlock?.hour,
            peakUnlockHourValue = peakUnlock?.value ?: 0f,
            trendTitle = trendTitle,
            screenTimeTrendBars = trendBars,
            topApps = topApps,
        )
    }

    fun computeTodayScreenTimeMs(
        sessions: List<AppUsageSessionRecord>,
        liveSession: LiveForegroundSession?,
        excludedPackages: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        if (nowMs <= startMs) return 0L

        var total = 0L
        for (session in sessions) {
            if (session.packageName.isBlank() || session.packageName in excludedPackages) continue
            total += clampedDurationMs(session, startMs, nowMs)
        }

        if (liveSession != null &&
            liveSession.packageName.isNotBlank() &&
            liveSession.packageName !in excludedPackages
        ) {
            val liveStart = maxOf(liveSession.startedAtMs, startMs)
            if (nowMs > liveStart) {
                total += (nowMs - liveStart)
            }
        }
        return total
    }

    fun computeTodayUnlockCount(
        unlocks: List<PhoneUnlockRecord>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        if (nowMs <= startMs) return 0
        return unlocks.count { it.timestampMs in startMs..nowMs }
    }

    fun formatShortDurationBar(durationMs: Long): String {
        val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
        if (totalMinutes <= 0L) return ""
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours == 0L -> "${mins}m"
            mins == 0L -> "${hours}h"
            else -> String.format(Locale.US, "%.1fh", totalMinutes / 60f)
        }
    }

    private fun totalDurationForDate(
        sessions: List<AppUsageSessionRecord>,
        date: LocalDate,
        nowMs: Long,
        zoneId: ZoneId,
    ): Long {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = minOf(nowMs, date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli())
        if (endMs <= startMs) return 0L
        var total = 0L
        for (session in sessions) {
            total += clampedDurationMs(session, startMs, endMs)
        }
        return total
    }

    private fun clampedDurationMs(
        session: AppUsageSessionRecord,
        windowStartMs: Long,
        windowEndMs: Long,
    ): Long {
        val clampedStart = maxOf(session.startMs, windowStartMs)
        val clampedEnd = minOf(session.endMs, windowEndMs)
        return (clampedEnd - clampedStart).coerceAtLeast(0L)
    }

    private fun buildHourlyUnlocksCurve(
        unlocks: List<PhoneUnlockRecord>,
        divisorDays: Int,
        zoneId: ZoneId,
    ): List<HourlyPoint> {
        val counts = IntArray(24)
        for (unlock in unlocks) {
            val hour = Instant.ofEpochMilli(unlock.timestampMs).atZone(zoneId).hour
            if (hour in 0..23) {
                counts[hour]++
            }
        }
        val denom = divisorDays.coerceAtLeast(1).toFloat()
        return (0..23).map { hour ->
            HourlyPoint(hour = hour, value = counts[hour] / denom)
        }
    }
}
