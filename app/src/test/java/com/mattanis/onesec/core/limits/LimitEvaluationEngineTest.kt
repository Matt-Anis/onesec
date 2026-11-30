package com.mattanis.onesec.core.limits

import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.core.model.LiveForegroundSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class LimitEvaluationEngineTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun enforcesCombinedLimitAcrossMultipleAppsInGroup() {
        val now = ZonedDateTime.of(2026, 11, 30, 15, 30, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val socialGroup = LimitGroup(
            id = 1L,
            name = "Social",
            packageNames = setOf("com.instagram.android", "com.twitter.android"),
            limitMinutes = 30,
            scope = LimitScope.COMBINED,
            period = LimitPeriod.PER_DAY,
            enabled = true,
        )

        // 18 min Instagram + 12 min X = 30 min combined -> BOTH should be blocked!
        val sessions = listOf(
            AppUsageSessionRecord(1, "com.instagram.android", now.minusMinutes(60).toInstant().toEpochMilli(), now.minusMinutes(42).toInstant().toEpochMilli()),
            AppUsageSessionRecord(2, "com.twitter.android", now.minusMinutes(25).toInstant().toEpochMilli(), now.minusMinutes(13).toInstant().toEpochMilli()),
        )

        val igCheck = LimitEvaluationEngine.evaluatePackage("com.instagram.android", listOf(socialGroup), sessions, null, nowMs, utc)
        val xCheck = LimitEvaluationEngine.evaluatePackage("com.twitter.android", listOf(socialGroup), sessions, null, nowMs, utc)

        assertTrue(igCheck.isBlocked)
        assertTrue(xCheck.isBlocked)
        assertEquals(30 * 60_000L, igCheck.usedMs)
        assertEquals(0L, igCheck.remainingMs)
    }

    @Test
    fun enforcesPerAppLimitIndependentlyWithinGroup() {
        val now = ZonedDateTime.of(2026, 11, 30, 15, 30, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val videoGroup = LimitGroup(
            id = 2L,
            name = "Video",
            packageNames = setOf("com.google.android.youtube", "com.zhiliaoapp.musically"),
            limitMinutes = 20,
            scope = LimitScope.PER_APP,
            period = LimitPeriod.PER_DAY,
            enabled = true,
        )

        // 20 min YouTube (blocked), 5 min TikTok (15 min remaining)
        val sessions = listOf(
            AppUsageSessionRecord(1, "com.google.android.youtube", now.minusMinutes(40).toInstant().toEpochMilli(), now.minusMinutes(20).toInstant().toEpochMilli()),
            AppUsageSessionRecord(2, "com.zhiliaoapp.musically", now.minusMinutes(10).toInstant().toEpochMilli(), now.minusMinutes(5).toInstant().toEpochMilli()),
        )

        val ytCheck = LimitEvaluationEngine.evaluatePackage("com.google.android.youtube", listOf(videoGroup), sessions, null, nowMs, utc)
        val ttCheck = LimitEvaluationEngine.evaluatePackage("com.zhiliaoapp.musically", listOf(videoGroup), sessions, null, nowMs, utc)

        assertTrue(ytCheck.isBlocked)
        assertFalse(ttCheck.isBlocked)
        assertEquals(15 * 60_000L, ttCheck.remainingMs)
    }

    @Test
    fun clampsSessionsStraddlingHourlyWindowAndIncludesLiveSession() {
        val now = ZonedDateTime.of(2026, 11, 30, 15, 25, 0, 0, utc)
        val nowMs = now.toInstant().toEpochMilli()

        val hourlyGroup = LimitGroup(
            id = 3L,
            name = "Hourly Social",
            packageNames = setOf("com.instagram.android"),
            limitMinutes = 15,
            scope = LimitScope.COMBINED,
            period = LimitPeriod.PER_HOUR,
            enabled = true,
        )

        // Session from 14:50 to 15:10 -> only 10 min falls inside 15:00–16:00!
        val sessions = listOf(
            AppUsageSessionRecord(
                id = 1,
                packageName = "com.instagram.android",
                startMs = ZonedDateTime.of(2026, 11, 30, 14, 50, 0, 0, utc).toInstant().toEpochMilli(),
                endMs = ZonedDateTime.of(2026, 11, 30, 15, 10, 0, 0, utc).toInstant().toEpochMilli(),
            ),
        )

        // Live session started 4 minutes ago -> 14 min total -> 1 min left
        val live4m = LiveForegroundSession("com.instagram.android", now.minusMinutes(4).toInstant().toEpochMilli())
        val beforeLimit = LimitEvaluationEngine.evaluatePackage("com.instagram.android", listOf(hourlyGroup), sessions, live4m, nowMs, utc)
        assertFalse(beforeLimit.isBlocked)
        assertEquals(14 * 60_000L, beforeLimit.usedMs)
        assertEquals(60_000L, beforeLimit.remainingMs)

        // Live session started 5 minutes ago -> 15 min total -> blocked!
        val live5m = LiveForegroundSession("com.instagram.android", now.minusMinutes(5).toInstant().toEpochMilli())
        val atLimit = LimitEvaluationEngine.evaluatePackage("com.instagram.android", listOf(hourlyGroup), sessions, live5m, nowMs, utc)
        assertTrue(atLimit.isBlocked)
    }

    @Test
    fun formatsDurationsAndResetDescriptions() {
        val now = ZonedDateTime.of(2026, 11, 30, 15, 42, 0, 0, utc).toInstant().toEpochMilli()
        val (_, hourEnd) = LimitEvaluationEngine.windowBounds(LimitPeriod.PER_HOUR, now, utc)

        assertEquals("0m", LimitEvaluationEngine.formatDurationMs(0L))
        assertEquals("45s", LimitEvaluationEngine.formatDurationMs(45_000L))
        assertEquals("18m", LimitEvaluationEngine.formatDurationMs(18 * 60_000L))
        assertEquals("1h 30m", LimitEvaluationEngine.formatDurationMs(90 * 60_000L))
        assertEquals(
            "Resets at 16:00 · in 18m",
            LimitEvaluationEngine.formatResetDescription(LimitPeriod.PER_HOUR, hourEnd, now, utc),
        )
    }
}
