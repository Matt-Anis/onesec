package com.mattanis.onesec.core.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AnalyticsCalculatorTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun computesDayWeekMonthAndAllTimeAverageRangesWith24HourCurves() {
        val now = ZonedDateTime.of(2026, 11, 30, 22, 0, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val events = listOf(
            // Today at 21:00 & 21:10 (2 events in hour 21, within last 24h)
            InterceptionEventRecord(1, "com.instagram.android", now.minusHours(1).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            InterceptionEventRecord(2, "com.instagram.android", now.minusHours(1).plusMinutes(10).toInstant().toEpochMilli(), 30, InterceptionOutcome.CONTINUED),
            // Today at 14:00 (1 event in last 24h)
            InterceptionEventRecord(3, "com.google.android.youtube", now.minusHours(8).toInstant().toEpochMilli(), 20, InterceptionOutcome.ABANDONED),
            // 4 days ago at 21:00 (within 7d & 30d)
            InterceptionEventRecord(4, "com.instagram.android", now.minusDays(4).minusHours(1).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            // 15 days ago at 09:00 (within 30d only)
            InterceptionEventRecord(5, "com.reddit.frontpage", now.minusDays(15).withHour(9).toInstant().toEpochMilli(), 15, InterceptionOutcome.LEFT),
            // 40 days ago at 21:00 (all-time average only)
            InterceptionEventRecord(6, "com.instagram.android", now.minusDays(40).withHour(21).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
        )

        val day = AnalyticsCalculator.computeForRange(events, AnalyticsRange.DAY, nowMs, utc)
        assertEquals(3, day.attempts)
        assertEquals(2, day.resisted)
        assertEquals(24, day.hourlyCurve.size)
        assertEquals(21, day.peakHour)
        assertEquals(2f, day.peakHourValue, 0.001f)
        assertEquals(1f, day.hourlyCurve[14].value, 0.001f)
        assertNull(day.trendTitle)

        val week = AnalyticsCalculator.computeForRange(events, AnalyticsRange.WEEK, nowMs, utc)
        assertEquals(4, week.attempts)
        assertEquals(7, week.trendBars.size)
        assertEquals(21, week.peakHour)
        assertEquals(3f / 7f, week.hourlyCurve[21].value, 0.001f)

        val month = AnalyticsCalculator.computeForRange(events, AnalyticsRange.MONTH, nowMs, utc)
        assertEquals(5, month.attempts)
        assertEquals(30, month.trendBars.size)
        assertEquals(21, month.peakHour)

        val avg = AnalyticsCalculator.computeForRange(events, AnalyticsRange.AVERAGE, nowMs, utc)
        assertEquals(6, avg.attempts)
        assertEquals(41, avg.activeDaysSpan)
        assertEquals(7, avg.trendBars.size)
        assertEquals("AVERAGE BY WEEKDAY", avg.trendTitle)
        assertEquals(21, avg.peakHour)
        assertEquals(4f / 41f, avg.allTimeHourlyAverageCurve[21].value, 0.001f)
        assertEquals("com.instagram.android", avg.appRows.first().packageName)
        assertEquals(4, avg.appRows.first().attempts)
    }

    @Test
    fun formatsHourAndMinutesSavedCleanly() {
        assertEquals("00:00", AnalyticsCalculator.formatHour(0))
        assertEquals("09:00", AnalyticsCalculator.formatHour(9))
        assertEquals("21:00", AnalyticsCalculator.formatHour(21))
        assertEquals("0m", AnalyticsCalculator.formatMinutesSaved(0))
        assertEquals("1h 15m", AnalyticsCalculator.formatMinutesSaved(75))
    }
}
