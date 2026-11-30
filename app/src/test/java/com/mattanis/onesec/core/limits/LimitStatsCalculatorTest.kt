package com.mattanis.onesec.core.limits

import com.mattanis.onesec.core.analytics.AnalyticsRange
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class LimitStatsCalculatorTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun aggregatesBlocksAndUsageAcrossDayAndWeekRanges() {
        val now = ZonedDateTime.of(2026, 11, 30, 18, 0, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val social = LimitGroup(
            id = 1L,
            name = "Social",
            packageNames = setOf("com.instagram.android"),
            limitMinutes = 30,
            scope = LimitScope.COMBINED,
            period = LimitPeriod.PER_DAY,
        )

        val blocks = listOf(
            BlockEventRecord(1, 1L, "Social", "com.instagram.android", now.minusHours(2).toInstant().toEpochMilli()),
            BlockEventRecord(2, 1L, "Social", "com.instagram.android", now.minusHours(1).toInstant().toEpochMilli()),
            BlockEventRecord(3, 1L, "Social", "com.instagram.android", now.minusDays(1).withHour(14).toInstant().toEpochMilli()),
        )

        val sessions = listOf(
            // 20 min today
            AppUsageSessionRecord(1, "com.instagram.android", now.minusHours(3).toInstant().toEpochMilli(), now.minusHours(3).plusMinutes(20).toInstant().toEpochMilli()),
            // 15 min yesterday
            AppUsageSessionRecord(2, "com.instagram.android", now.minusDays(1).withHour(13).toInstant().toEpochMilli(), now.minusDays(1).withHour(13).plusMinutes(15).toInstant().toEpochMilli()),
        )

        val today = LimitStatsCalculator.computeForRange(listOf(social), blocks, sessions, AnalyticsRange.DAY, periodOffset = 0, nowMs = nowMs, zoneId = utc)
        assertEquals(2, today.totalBlocks)
        assertEquals(20 * 60_000L, today.totalUsageMs)
        assertEquals("Social", today.groupRows.first().groupName)

        val yesterday = LimitStatsCalculator.computeForRange(listOf(social), blocks, sessions, AnalyticsRange.DAY, periodOffset = 1, nowMs = nowMs, zoneId = utc)
        assertEquals(1, yesterday.totalBlocks)
        assertEquals(15 * 60_000L, yesterday.totalUsageMs)

        val week = LimitStatsCalculator.computeForRange(listOf(social), blocks, sessions, AnalyticsRange.WEEK, periodOffset = 0, nowMs = nowMs, zoneId = utc)
        assertEquals(3, week.totalBlocks)
        assertEquals(35 * 60_000L, week.totalUsageMs)
    }
}
