package com.mattanis.onesec.core.analytics

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object AnalyticsCalculator {
    const val DAY_MS: Long = 24L * 60L * 60L * 1_000L
    const val WEEK_MS: Long = 7L * DAY_MS
    const val MONTH_MS: Long = 30L * DAY_MS
    private const val ESTIMATED_MINUTES_PER_RESISTED_SESSION: Int = 5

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
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RangeAnalyticsSnapshot {
        val today: LocalDate = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val earliestDate: LocalDate = events
            .minOfOrNull { Instant.ofEpochMilli(it.timestampMs).atZone(zoneId).toLocalDate() }
            ?: today
        val activeDaysSpan = (ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1).coerceAtLeast(1)

        val scopedEvents = when (range) {
            AnalyticsRange.DAY -> events.filter { it.timestampMs >= nowMs - DAY_MS }
            AnalyticsRange.WEEK -> events.filter { it.timestampMs >= nowMs - WEEK_MS }
            AnalyticsRange.MONTH -> events.filter { it.timestampMs >= nowMs - MONTH_MS }
            AnalyticsRange.AVERAGE -> events
        }

        val spanDays = when (range) {
            AnalyticsRange.DAY -> 1
            AnalyticsRange.WEEK -> 7
            AnalyticsRange.MONTH -> 30
            AnalyticsRange.AVERAGE -> activeDaysSpan
        }

        val attempts = scopedEvents.size
        val resisted = scopedEvents.count { it.outcome.isResisted }
        val continued = attempts - resisted
        val resistanceRate = if (attempts == 0) 0 else (resisted * 100) / attempts
        val totalPauseSeconds = scopedEvents.sumOf { it.delaySeconds.coerceAtLeast(0) }
        val estimatedMinutesSaved = resisted * ESTIMATED_MINUTES_PER_RESISTED_SESSION

        // 24-hour continuous curves (per-day normalized so selected period & all-time avg share the same scale)
        val allTimeHourlyCurve = buildHourlyCurve(events, divisorDays = activeDaysSpan, zoneId = zoneId)
        val hourlyCurve = when (range) {
            AnalyticsRange.AVERAGE -> allTimeHourlyCurve
            else -> buildHourlyCurve(scopedEvents, divisorDays = spanDays, zoneId = zoneId)
        }

        val peakPoint = hourlyCurve.maxByOrNull { it.value }?.takeIf { it.value > 0f }

        // Range-adaptive trend chart
        val eventsByDate = events.groupBy { event ->
            Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).toLocalDate()
        }
        val (trendTitle, trendBars) = when (range) {
            AnalyticsRange.DAY -> null to emptyList()
            AnalyticsRange.WEEK -> {
                val bars = (6 downTo 0).map { daysAgo ->
                    val date = today.minusDays(daysAgo.toLong())
                    val dayEvents = eventsByDate[date].orEmpty()
                    val label = if (daysAgo == 0) {
                        "Today"
                    } else {
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
                    }
                    TrendBar(
                        label = label,
                        attempts = dayEvents.size.toFloat(),
                        resisted = dayEvents.count { it.outcome.isResisted }.toFloat(),
                        isHighlighted = daysAgo == 0,
                    )
                }
                "PAST 7 DAYS" to bars
            }

            AnalyticsRange.MONTH -> {
                val bars = (29 downTo 0).map { daysAgo ->
                    val date = today.minusDays(daysAgo.toLong())
                    val dayEvents = eventsByDate[date].orEmpty()
                    val label = when (daysAgo) {
                        0 -> "Today"
                        14 -> "15d"
                        29 -> "30d"
                        else -> ""
                    }
                    TrendBar(
                        label = label,
                        attempts = dayEvents.size.toFloat(),
                        resisted = dayEvents.count { it.outcome.isResisted }.toFloat(),
                        isHighlighted = daysAgo == 0,
                    )
                }
                "PAST 30 DAYS" to bars
            }

            AnalyticsRange.AVERAGE -> {
                // Count how many occurrences of each weekday exist between earliestDate and today
                val weekdayOccurrences = IntArray(7)
                var cursor = earliestDate
                while (!cursor.isAfter(today)) {
                    weekdayOccurrences[cursor.dayOfWeek.value - 1]++
                    cursor = cursor.plusDays(1)
                }
                val eventsByWeekday = events.groupBy { event ->
                    Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).dayOfWeek
                }
                val bars = DayOfWeek.entries.map { dow ->
                    val countDays = weekdayOccurrences[dow.value - 1].coerceAtLeast(1)
                    val dowEvents = eventsByWeekday[dow].orEmpty()
                    TrendBar(
                        label = dow.getDisplayName(TextStyle.SHORT, Locale.US),
                        attempts = dowEvents.size.toFloat() / countDays.toFloat(),
                        resisted = dowEvents.count { it.outcome.isResisted }.toFloat() / countDays.toFloat(),
                        isHighlighted = dow == today.dayOfWeek,
                    )
                }
                "AVERAGE BY WEEKDAY" to bars
            }
        }

        // Per-app breakdown for selected range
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
