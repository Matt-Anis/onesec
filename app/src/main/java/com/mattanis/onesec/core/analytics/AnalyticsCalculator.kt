package com.mattanis.onesec.core.analytics

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object AnalyticsCalculator {
    const val DAY_MS: Long = 24L * 60L * 60L * 1_000L
    const val WEEK_MS: Long = 7L * DAY_MS
    private const val ESTIMATED_MINUTES_PER_RESISTED_SESSION: Int = 5

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val weekdayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    fun computeOverview(
        events: List<InterceptionEventRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): AnalyticsOverview {
        val cutoff24h = nowMs - DAY_MS
        val cutoff7d = nowMs - WEEK_MS
        val events24h = events.filter { it.timestampMs >= cutoff24h }
        val events7d = events.filter { it.timestampMs >= cutoff7d }

        val appBreakdown = events
            .groupBy { it.packageName }
            .map { (pkg, pkgEvents) ->
                val pkg24h = pkgEvents.count { it.timestampMs >= cutoff24h }
                val pkg7d = pkgEvents.count { it.timestampMs >= cutoff7d }
                val pkgResisted = pkgEvents.count { it.outcome.isResisted }
                val rate = if (pkgEvents.isEmpty()) 0 else (pkgResisted * 100) / pkgEvents.size
                AppAnalyticsRow(
                    packageName = pkg,
                    attemptsLast24h = pkg24h,
                    attemptsLast7d = pkg7d,
                    totalAttempts = pkgEvents.size,
                    resisted = pkgResisted,
                    continued = pkgEvents.size - pkgResisted,
                    resistanceRatePercent = rate,
                )
            }
            .sortedByDescending { it.attemptsLast7d }

        return AnalyticsOverview(
            attemptsLast24h = events24h.size,
            attemptsLast7d = events7d.size,
            totalAttempts = events.size,
            resistedLast24h = events24h.count { it.outcome.isResisted },
            resistedLast7d = events7d.count { it.outcome.isResisted },
            totalResisted = events.count { it.outcome.isResisted },
            appBreakdown = appBreakdown,
        )
    }

    fun computeForRange(
        events: List<InterceptionEventRecord>,
        range: AnalyticsRange,
        periodOffset: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RangeAnalyticsSnapshot {
        val safeOffset = periodOffset.coerceAtLeast(0)
        val today: LocalDate = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val eventsByDate = events.groupBy { event ->
            Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).toLocalDate()
        }
        val earliestDate: LocalDate = eventsByDate.keys.minOrNull() ?: today
        val activeDaysSpan = (ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1).coerceAtLeast(1)

        val scopedEvents: List<InterceptionEventRecord>
        val spanDays: Int
        val periodLabel: String
        val trendTitle: String?
        val trendBars: List<TrendBar>

        when (range) {
            AnalyticsRange.DAY -> {
                val targetDate = today.minusDays(safeOffset.toLong())
                scopedEvents = eventsByDate[targetDate].orEmpty()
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
                scopedEvents = weekDates.flatMap { eventsByDate[it].orEmpty() }
                spanDays = 7
                periodLabel = if (safeOffset == 0) {
                    "Last 7 days · ${startDate.format(shortDateFormatter)} – ${endDate.format(shortDateFormatter)}"
                } else {
                    "${startDate.format(shortDateFormatter)} – ${endDate.format(shortDateFormatter)}"
                }
                trendTitle = "DAILY BREAKDOWN"
                trendBars = weekDates.map { date ->
                    val dayEvents = eventsByDate[date].orEmpty()
                    val label = if (date == today) {
                        "Today"
                    } else {
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
                    }
                    TrendBar(
                        label = label,
                        attempts = dayEvents.size.toFloat(),
                        resisted = dayEvents.count { it.outcome.isResisted }.toFloat(),
                        isHighlighted = date == today,
                    )
                }
            }

            AnalyticsRange.MONTH -> {
                val targetMonth = YearMonth.from(today).minusMonths(safeOffset.toLong())
                val daysInMonth = targetMonth.lengthOfMonth()
                val monthDates = (1..daysInMonth).map { targetMonth.atDay(it) }
                scopedEvents = monthDates.flatMap { eventsByDate[it].orEmpty() }
                spanDays = if (safeOffset == 0) today.dayOfMonth.coerceAtLeast(1) else daysInMonth
                periodLabel = targetMonth.format(monthYearFormatter)
                trendTitle = targetMonth.format(monthYearFormatter).uppercase(Locale.US)
                trendBars = monthDates.map { date ->
                    val dayEvents = eventsByDate[date].orEmpty()
                    TrendBar(
                        label = date.dayOfMonth.toString(),
                        attempts = dayEvents.size.toFloat(),
                        resisted = dayEvents.count { it.outcome.isResisted }.toFloat(),
                        isHighlighted = date == today,
                    )
                }
            }

            AnalyticsRange.AVERAGE -> {
                scopedEvents = events
                spanDays = activeDaysSpan
                periodLabel = "All-time · $activeDaysSpan ${if (activeDaysSpan == 1) "day" else "days"}"
                val weekdayOccurrences = IntArray(7)
                var cursor = earliestDate
                while (!cursor.isAfter(today)) {
                    weekdayOccurrences[cursor.dayOfWeek.value - 1]++
                    cursor = cursor.plusDays(1)
                }
                val eventsByWeekday = events.groupBy { event ->
                    Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).dayOfWeek
                }
                trendTitle = "AVERAGE BY WEEKDAY"
                trendBars = DayOfWeek.entries.map { dow ->
                    val countDays = weekdayOccurrences[dow.value - 1].coerceAtLeast(1)
                    val dowEvents = eventsByWeekday[dow].orEmpty()
                    TrendBar(
                        label = dow.getDisplayName(TextStyle.SHORT, Locale.US),
                        attempts = dowEvents.size.toFloat() / countDays.toFloat(),
                        resisted = dowEvents.count { it.outcome.isResisted }.toFloat() / countDays.toFloat(),
                        isHighlighted = dow == today.dayOfWeek,
                    )
                }
            }
        }

        val attempts = scopedEvents.size
        val resisted = scopedEvents.count { it.outcome.isResisted }
        val continued = attempts - resisted
        val resistanceRate = if (attempts == 0) 0 else (resisted * 100) / attempts
        val totalPauseSeconds = scopedEvents.sumOf { it.delaySeconds.coerceAtLeast(0) }
        val estimatedMinutesSaved = resisted * ESTIMATED_MINUTES_PER_RESISTED_SESSION

        // 24-hour continuous curves (normalized per day so selected period & all-time avg share the same Y scale)
        val allTimeHourlyCurve = buildHourlyCurve(events, divisorDays = activeDaysSpan, zoneId = zoneId)
        val hourlyCurve = when (range) {
            AnalyticsRange.AVERAGE -> allTimeHourlyCurve
            else -> buildHourlyCurve(scopedEvents, divisorDays = spanDays, zoneId = zoneId)
        }
        val peakPoint = hourlyCurve.maxByOrNull { it.value }?.takeIf { it.value > 0f }

        val appRows = scopedEvents
            .groupBy { it.packageName }
            .map { (pkg, pkgEvents) ->
                val pkgResisted = pkgEvents.count { it.outcome.isResisted }
                val rate = if (pkgEvents.isEmpty()) 0 else (pkgResisted * 100) / pkgEvents.size
                AppRangeRow(
                    packageName = pkg,
                    attempts = pkgEvents.size,
                    dailyAverage = pkgEvents.size.toFloat() / spanDays.toFloat(),
                    resisted = pkgResisted,
                    resistanceRatePercent = rate,
                )
            }
            .sortedWith(
                compareByDescending<AppRangeRow> { it.attempts }
                    .thenBy { it.packageName },
            )

        return RangeAnalyticsSnapshot(
            range = range,
            periodOffset = if (range == AnalyticsRange.AVERAGE) 0 else safeOffset,
            periodLabel = periodLabel,
            canStepForward = range != AnalyticsRange.AVERAGE && safeOffset > 0,
            totalAllTimeEvents = events.size,
            activeDaysSpan = activeDaysSpan,
            attempts = attempts,
            resisted = resisted,
            continued = continued,
            dailyAverageAttempts = attempts.toFloat() / spanDays.toFloat(),
            dailyAverageResisted = resisted.toFloat() / spanDays.toFloat(),
            resistanceRatePercent = resistanceRate,
            totalPauseSeconds = totalPauseSeconds,
            estimatedMinutesSaved = estimatedMinutesSaved,
            hourlyCurve = hourlyCurve,
            allTimeHourlyAverageCurve = allTimeHourlyCurve,
            peakHour = peakPoint?.hour,
            peakHourValue = peakPoint?.value ?: 0f,
            trendTitle = trendTitle,
            trendBars = trendBars,
            appRows = appRows,
        )
    }

    private fun buildHourlyCurve(
        events: List<InterceptionEventRecord>,
        divisorDays: Int,
        zoneId: ZoneId,
    ): List<HourlyPoint> {
        val counts = IntArray(24)
        for (event in events) {
            val hour = Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).hour
            if (hour in 0..23) {
                counts[hour]++
            }
        }
        val denom = divisorDays.coerceAtLeast(1).toFloat()
        return (0..23).map { hour ->
            HourlyPoint(hour = hour, value = counts[hour] / denom)
        }
    }

    fun formatHour(hour: Int): String =
        String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))

    fun formatMinutesSaved(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val remMin = safe % 60
        return when {
            hours == 0 -> "${remMin}m"
            remMin == 0 -> "${hours}h"
            else -> "${hours}h ${remMin}m"
        }
    }
}
