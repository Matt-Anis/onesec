package com.mattanis.onesec.core.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AnalyticsCalculatorTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun computesDayYesterdayWeekMonthAndAllTimeAverageRangesWith24HourCurves() {
        val now = ZonedDateTime.of(2026, 11, 30, 22, 0, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val events = listOf(
            // Today (Nov 30) at 21:00 & 21:10
            InterceptionEventRecord(1, "com.instagram.android", now.withHour(21).withMinute(0).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            InterceptionEventRecord(2, "com.instagram.android", now.withHour(21).withMinute(10).toInstant().toEpochMilli(), 30, InterceptionOutcome.CONTINUED),
            // Yesterday (Nov 29) at 14:00
            InterceptionEventRecord(3, "com.google.android.youtube", now.minusDays(1).withHour(14).toInstant().toEpochMilli(), 20, InterceptionOutcome.ABANDONED),
            // 4 days ago (Nov 26) at 21:00
            InterceptionEventRecord(4, "com.instagram.android", now.minusDays(4).withHour(21).toInstant().toEpochMilli(), 30, InterceptionOutcome.LEFT),
            // Previous month (Oct 15) at 09:00
            InterceptionEventRecord(5, "com.reddit.frontpage", ZonedDateTime.of(2026, 10, 15, 9, 0, 0, 0, utc).toInstant().toEpochMilli(), 15, InterceptionOutcome.LEFT),
        )

        // Day offset 0 = Today (Nov 30)
        val todaySnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.DAY, periodOffset = 0, nowMs = nowMs, zoneId = utc)
        assertEquals("Today · Nov 30", todaySnap.periodLabel)
        assertFalse(todaySnap.canStepForward)
        assertEquals(2, todaySnap.attempts)
        assertEquals(21, todaySnap.peakHour)
        assertEquals(2f, todaySnap.peakHourValue, 0.001f)
        assertNull(todaySnap.trendTitle)

        // Day offset 1 = Yesterday (Nov 29)
        val yesterdaySnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.DAY, periodOffset = 1, nowMs = nowMs, zoneId = utc)
        assertEquals("Yesterday · Nov 29", yesterdaySnap.periodLabel)
        assertTrue(yesterdaySnap.canStepForward)
        assertEquals(1, yesterdaySnap.attempts)
        assertEquals(14, yesterdaySnap.peakHour)
        assertEquals("com.google.android.youtube", yesterdaySnap.appRows.first().packageName)

        // Week offset 0 = Nov 24 – Nov 30
        val weekSnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.WEEK, periodOffset = 0, nowMs = nowMs, zoneId = utc)
        assertEquals(4, weekSnap.attempts)
        assertEquals(7, weekSnap.trendBars.size)
        assertEquals(21, weekSnap.peakHour)

        // Month offset 0 = November 2026 (4 events), offset 1 = October 2026 (1 event)
        val novSnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.MONTH, periodOffset = 0, nowMs = nowMs, zoneId = utc)
        assertEquals("November 2026", novSnap.periodLabel)
        assertEquals(4, novSnap.attempts)
        assertEquals(30, novSnap.trendBars.size)

        val octSnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.MONTH, periodOffset = 1, nowMs = nowMs, zoneId = utc)
        assertEquals("October 2026", octSnap.periodLabel)
        assertTrue(octSnap.canStepForward)
        assertEquals(1, octSnap.attempts)
        assertEquals(31, octSnap.trendBars.size)
        assertEquals(9, octSnap.peakHour)

        // All-time Average
        val avgSnap = AnalyticsCalculator.computeForRange(events, AnalyticsRange.AVERAGE, nowMs = nowMs, zoneId = utc)
        assertEquals(5, avgSnap.attempts)
        assertEquals(47, avgSnap.activeDaysSpan)
        assertEquals(7, avgSnap.trendBars.size)
        assertEquals("AVERAGE BY WEEKDAY", avgSnap.trendTitle)
        assertEquals(21, avgSnap.peakHour)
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
