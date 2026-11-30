package com.mattanis.onesec.core.analytics

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AnalyticsCalculatorTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun computes24h7dResistanceDailyTrendAppBreakdownAndPeakWindow() {
        val now = ZonedDateTime.of(2026, 11, 30, 20, 0, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val events = listOf(
            // Today (evening, within 24h)
            InterceptionEventRecord(1, "com.instagram.android", now.minusHours(1).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            InterceptionEventRecord(2, "com.instagram.android", now.minusHours(2).toInstant().toEpochMilli(), 30, InterceptionOutcome.CONTINUED),
            InterceptionEventRecord(3, "com.google.android.youtube", now.minusHours(3).toInstant().toEpochMilli(), 20, InterceptionOutcome.ABANDONED),
            // 3 days ago (evening, within 7d)
            InterceptionEventRecord(4, "com.instagram.android", now.minusDays(3).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            // 10 days ago (older than 7d, counts in all-time)
            InterceptionEventRecord(5, "com.reddit.frontpage", now.minusDays(10).toInstant().toEpochMilli(), 15, InterceptionOutcome.LEFT),
        )

        val overview = AnalyticsCalculator.computeOverview(events, nowMs = nowMs, zoneId = utc)

        assertEquals(3, overview.attemptsLast24h)
        assertEquals(4, overview.attemptsLast7d)
        assertEquals(5, overview.totalAttempts)
        assertEquals(2, overview.resistedLast24h)
        assertEquals(3, overview.resistedLast7d)
        assertEquals(4, overview.totalResisted)
        assertEquals(1, overview.totalContinued)
        assertEquals(80, overview.resistanceRatePercent)
        assertEquals(125, overview.totalPauseSeconds)
        assertEquals(20, overview.estimatedMinutesSaved)

        assertEquals(7, overview.dailyTrend.size)
        assertEquals("Today", overview.dailyTrend.last().dayLabel)
        assertEquals(3, overview.dailyTrend.last().attempts)
        assertEquals(2, overview.dailyTrend.last().resisted)

        assertEquals("com.instagram.android", overview.appBreakdown[0].packageName)
        assertEquals(2, overview.appBreakdown[0].attemptsLast24h)
        assertEquals(3, overview.appBreakdown[0].attemptsLast7d)
        assertEquals(66, overview.appBreakdown[0].resistanceRatePercent)

        assertEquals("Evening", overview.peakTimeOfDay?.label)
    }

    @Test
    fun formatsMinutesSavedCompactly() {
        assertEquals("0m", AnalyticsCalculator.formatMinutesSaved(0))
        assertEquals("35m", AnalyticsCalculator.formatMinutesSaved(35))
        assertEquals("1h", AnalyticsCalculator.formatMinutesSaved(60))
        assertEquals("2h 15m", AnalyticsCalculator.formatMinutesSaved(135))
    }
}
