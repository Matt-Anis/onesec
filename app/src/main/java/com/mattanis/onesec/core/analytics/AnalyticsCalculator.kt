package com.mattanis.onesec.core.analytics

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object AnalyticsCalculator {
    const val DAY_MS: Long = 24L * 60L * 60L * 1_000L
    const val WEEK_MS: Long = 7L * DAY_MS
    private const val ESTIMATED_MINUTES_PER_RESISTED_SESSION: Int = 5

    fun computeOverview(
        events: List<InterceptionEventRecord>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): AnalyticsOverview {
        val cutoff24h = nowMs - DAY_MS
        val cutoff7d = nowMs - WEEK_MS

        val events24h = events.filter { it.timestampMs >= cutoff24h }
        val events7d = events.filter { it.timestampMs >= cutoff7d }

        val totalAttempts = events.size
        val totalResisted = events.count { it.outcome.isResisted }
        val totalContinued = events.count { !it.outcome.isResisted }
        val resistanceRate = if (totalAttempts == 0) 0 else (totalResisted * 100) / totalAttempts
        val totalPauseSeconds = events.sumOf { it.delaySeconds.coerceAtLeast(0) }
        val estimatedMinutesSaved = totalResisted * ESTIMATED_MINUTES_PER_RESISTED_SESSION

        // 7-day calendar daily trend ending today
        val today: LocalDate = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val eventsByDate = events.groupBy { event ->
            Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).toLocalDate()
        }
        val dailyTrend = (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val dayEvents = eventsByDate[date].orEmpty()
            val label = if (daysAgo == 0) {
                "Today"
            } else {
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            }
            DayBucket(
                dayLabel = label,
                attempts = dayEvents.size,
                resisted = dayEvents.count { it.outcome.isResisted },
                continued = dayEvents.count { !it.outcome.isResisted },
            )
        }

        // Per-app breakdown ranked by 7d attempts, then 24h, then total
        val appBreakdown = events
            .groupBy { it.packageName }
            .map { (pkg, pkgEvents) ->
                val pkg24h = pkgEvents.count { it.timestampMs >= cutoff24h }
                val pkg7d = pkgEvents.count { it.timestampMs >= cutoff7d }
                val pkgResisted = pkgEvents.count { it.outcome.isResisted }
                val pkgContinued = pkgEvents.size - pkgResisted
                val rate = if (pkgEvents.isEmpty()) 0 else (pkgResisted * 100) / pkgEvents.size
                AppAnalyticsRow(
                    packageName = pkg,
                    attemptsLast24h = pkg24h,
                    attemptsLast7d = pkg7d,
                    totalAttempts = pkgEvents.size,
                    resisted = pkgResisted,
                    continued = pkgContinued,
                    resistanceRatePercent = rate,
                )
            }
            .sortedWith(
                compareByDescending<AppAnalyticsRow> { it.attemptsLast7d }
                    .thenByDescending { it.attemptsLast24h }
                    .thenByDescending { it.totalAttempts }
                    .thenBy { it.packageName },
            )

        // Time-of-day distribution (past 7 days if available, else all-time)
        val distributionSource = if (events7d.isNotEmpty()) events7d else events
        var morning = 0
        var afternoon = 0
        var evening = 0
        var night = 0
        for (event in distributionSource) {
            val hour = Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).hour
            when (hour) {
                in 5..11 -> morning++
                in 12..16 -> afternoon++
                in 17..21 -> evening++
                else -> night++
            }
        }
        val timeBuckets = listOf(
            TimeOfDayBucket("Morning", "05:00 – 12:00", morning),
            TimeOfDayBucket("Afternoon", "12:00 – 17:00", afternoon),
            TimeOfDayBucket("Evening", "17:00 – 22:00", evening),
            TimeOfDayBucket("Night", "22:00 – 05:00", night),
        )
        val peak = timeBuckets.maxByOrNull { it.attempts }?.takeIf { it.attempts > 0 }

        return AnalyticsOverview(
            attemptsLast24h = events24h.size,
            attemptsLast7d = events7d.size,
            totalAttempts = totalAttempts,
            resistedLast24h = events24h.count { it.outcome.isResisted },
            resistedLast7d = events7d.count { it.outcome.isResisted },
            totalResisted = totalResisted,
            totalContinued = totalContinued,
            resistanceRatePercent = resistanceRate,
            totalPauseSeconds = totalPauseSeconds,
            estimatedMinutesSaved = estimatedMinutesSaved,
            dailyAverage7d = events7d.size / 7.0,
            dailyTrend = dailyTrend,
            appBreakdown = appBreakdown,
            timeOfDayBuckets = timeBuckets,
            peakTimeOfDay = peak,
        )
    }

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
