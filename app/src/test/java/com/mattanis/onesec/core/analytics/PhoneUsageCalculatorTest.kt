package com.mattanis.onesec.core.analytics

import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.LiveForegroundSession
import com.mattanis.onesec.core.model.PhoneUnlockRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PhoneUsageCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 6, 15, 22, 0, 0, 0, zone)
    private val nowMs = now.toInstant().toEpochMilli()

    @Test
    fun `empty inputs return safe zero snapshot`() {
        val snapshot = PhoneUsageCalculator.computeForRange(
            sessions = emptyList(),
            unlocks = emptyList(),
            range = AnalyticsRange.DAY,
            nowMs = nowMs,
            zoneId = zone,
        )

        assertEquals(0L, snapshot.totalScreenTimeMs)
        assertEquals(0, snapshot.unlocksCount)
        assertEquals(0L, snapshot.avgSessionPerUnlockMs)
        assertEquals(0, snapshot.uniqueAppsUsed)
        assertNull(snapshot.peakUnlockHour)
        assertTrue(snapshot.topApps.isEmpty())
        assertEquals(24, snapshot.hourlyUnlocksCurve.size)
        assertFalse(snapshot.canStepForward)
    }

    @Test
    fun `day range computes screen time, unlocks, avg per unlock, and excludes launcher`() {
        val todayMorning = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val todayEvening = ZonedDateTime.of(2026, 6, 15, 20, 15, 0, 0, zone).toInstant().toEpochMilli()
        val yesterdayEvening = ZonedDateTime.of(2026, 6, 14, 19, 0, 0, 0, zone).toInstant().toEpochMilli()

        val sessions = listOf(
            // 30m Instagram today
            AppUsageSessionRecord(1, "com.instagram.android", todayMorning, todayMorning + 30 * 60_000L),
            // 15m YouTube today
            AppUsageSessionRecord(2, "com.youtube", todayEvening, todayEvening + 15 * 60_000L),
            // 45m launcher today (must be excluded)
            AppUsageSessionRecord(3, "com.android.launcher", todayMorning, todayMorning + 45 * 60_000L),
            // 60m Instagram yesterday (outside Today)
            AppUsageSessionRecord(4, "com.instagram.android", yesterdayEvening, yesterdayEvening + 60 * 60_000L),
        )
        val unlocks = listOf(
            PhoneUnlockRecord(1, todayMorning),
            PhoneUnlockRecord(2, todayEvening),
            PhoneUnlockRecord(3, todayEvening + 5 * 60_000L),
            PhoneUnlockRecord(4, yesterdayEvening),
        )

        val todaySnapshot = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = unlocks,
            range = AnalyticsRange.DAY,
            periodOffset = 0,
            excludedPackages = setOf("com.android.launcher"),
            nowMs = nowMs,
            zoneId = zone,
        )

        assertEquals(45 * 60_000L, todaySnapshot.totalScreenTimeMs)
        assertEquals(3, todaySnapshot.unlocksCount)
        assertEquals(15 * 60_000L, todaySnapshot.avgSessionPerUnlockMs)
        assertEquals(2, todaySnapshot.uniqueAppsUsed)
        assertEquals(20, todaySnapshot.peakUnlockHour)
        assertEquals(2f, todaySnapshot.peakUnlockHourValue, 0.01f)
        assertEquals(2, todaySnapshot.topApps.size)
        assertEquals("com.instagram.android", todaySnapshot.topApps[0].packageName)
        assertEquals(30 * 60_000L, todaySnapshot.topApps[0].usageMs)
        assertEquals(66, todaySnapshot.topApps[0].sharePercent)
        assertEquals("com.youtube", todaySnapshot.topApps[1].packageName)
        assertEquals(33, todaySnapshot.topApps[1].sharePercent)

        // Stepping back to Yesterday sees yesterday's session and unlock
        val yesterdaySnapshot = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = unlocks,
            range = AnalyticsRange.DAY,
            periodOffset = 1,
            excludedPackages = setOf("com.android.launcher"),
            nowMs = nowMs,
            zoneId = zone,
        )
        assertTrue(yesterdaySnapshot.canStepForward)
        assertTrue(yesterdaySnapshot.periodLabel.startsWith("Yesterday"))
        assertEquals(60 * 60_000L, yesterdaySnapshot.totalScreenTimeMs)
        assertEquals(1, yesterdaySnapshot.unlocksCount)
        assertEquals(19, yesterdaySnapshot.peakUnlockHour)
    }

    @Test
    fun `midnight crossing session is clamped cleanly across both days`() {
        val start = ZonedDateTime.of(2026, 6, 14, 23, 40, 0, 0, zone).toInstant().toEpochMilli()
        val end = ZonedDateTime.of(2026, 6, 15, 0, 20, 0, 0, zone).toInstant().toEpochMilli()
        val sessions = listOf(AppUsageSessionRecord(1, "com.reddit.frontpage", start, end))

        val todaySnap = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = emptyList(),
            range = AnalyticsRange.DAY,
            periodOffset = 0,
            nowMs = nowMs,
            zoneId = zone,
        )
        val yesterdaySnap = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = emptyList(),
            range = AnalyticsRange.DAY,
            periodOffset = 1,
            nowMs = nowMs,
            zoneId = zone,
        )

        assertEquals(20 * 60_000L, todaySnap.totalScreenTimeMs)
        assertEquals(20 * 60_000L, yesterdaySnap.totalScreenTimeMs)
    }

    @Test
    fun `week and average ranges build daily and weekday screen time trend bars`() {
        val twoDaysAgo = ZonedDateTime.of(2026, 6, 13, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        val todayNoon = ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, zone).toInstant().toEpochMilli()

        val sessions = listOf(
            AppUsageSessionRecord(1, "com.app.a", twoDaysAgo, twoDaysAgo + 60 * 60_000L),
            AppUsageSessionRecord(2, "com.app.b", todayNoon, todayNoon + 30 * 60_000L),
        )
        val unlocks = listOf(
            PhoneUnlockRecord(1, twoDaysAgo),
            PhoneUnlockRecord(2, todayNoon),
            PhoneUnlockRecord(3, todayNoon + 60_000L),
        )

        val weekSnap = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = unlocks,
            range = AnalyticsRange.WEEK,
            nowMs = nowMs,
            zoneId = zone,
        )
        assertEquals(7, weekSnap.screenTimeTrendBars.size)
        assertEquals(90 * 60_000L, weekSnap.totalScreenTimeMs)
        assertEquals(3, weekSnap.unlocksCount)
        assertEquals("Today", weekSnap.screenTimeTrendBars.last().label)
        assertEquals(30 * 60_000L, weekSnap.screenTimeTrendBars.last().durationMs)

        val avgSnap = PhoneUsageCalculator.computeForRange(
            sessions = sessions,
            unlocks = unlocks,
            range = AnalyticsRange.AVERAGE,
            nowMs = nowMs,
            zoneId = zone,
        )
        assertEquals(3, avgSnap.activeDaysSpan)
        assertEquals(30 * 60_000L, avgSnap.dailyAverageScreenTimeMs)
        assertEquals(1f, avgSnap.dailyAverageUnlocks, 0.01f)
        assertEquals(7, avgSnap.screenTimeTrendBars.size)
    }

    @Test
    fun `live today screen time includes active session and excludes launcher`() {
        val todayMorning = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val yesterdayEvening = ZonedDateTime.of(2026, 6, 14, 19, 0, 0, 0, zone).toInstant().toEpochMilli()
        val sessions = listOf(
            AppUsageSessionRecord(1, "com.instagram.android", todayMorning, todayMorning + 20 * 60_000L),
            AppUsageSessionRecord(2, "com.android.launcher", todayMorning, todayMorning + 10 * 60_000L),
            AppUsageSessionRecord(3, "com.youtube", yesterdayEvening, yesterdayEvening + 40 * 60_000L),
        )
        val live = LiveForegroundSession(
            packageName = "com.youtube",
            startedAtMs = nowMs - 5 * 60_000L,
        )
        val unlocks = listOf(
            PhoneUnlockRecord(1, yesterdayEvening),
            PhoneUnlockRecord(2, todayMorning),
            PhoneUnlockRecord(3, nowMs - 1_000L),
        )

        val totalToday = PhoneUsageCalculator.computeTodayScreenTimeMs(
            sessions = sessions,
            liveSession = live,
            excludedPackages = setOf("com.android.launcher"),
            nowMs = nowMs,
            zoneId = zone,
        )
        assertEquals(25 * 60_000L, totalToday)
        assertEquals(2, PhoneUsageCalculator.computeTodayUnlockCount(unlocks, nowMs = nowMs, zoneId = zone))
    }
}
