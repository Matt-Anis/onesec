package com.mattanis.onesec.service

import com.mattanis.onesec.core.limits.LimitCheckResult
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusNotificationFormatterTest {

    private val nowMs = 1_700_000_000_000L

    @Test
    fun freezesScreenTimeWhenIdleAndCountsUpLiveWhenUsingApp() {
        val screenTimeMs = (1 * 3600 + 24 * 60) * 1_000L
        val idle = StatusNotificationFormatter.build(
            todayScreenTimeMs = screenTimeMs,
            todayUnlockCount = 12,
            guardingEnabled = true,
            activeAppLabel = null,
            activeLimitCheck = null,
            hasLiveSession = false,
            nowMs = nowMs,
        )
        assertEquals("Screen time today · 1h 24m", idle.title)
        assertEquals("12 unlocks · Guard active", idle.text)
        assertEquals(0, idle.progressMax)
        assertEquals(ChronometerMode.NONE, idle.chronometerMode)
        assertEquals(StatusNotificationFormatter.INTERVAL_IDLE_MS, idle.nextUpdateIntervalMs)

        val active = StatusNotificationFormatter.build(
            todayScreenTimeMs = screenTimeMs,
            todayUnlockCount = 1,
            guardingEnabled = false,
            activeAppLabel = null,
            activeLimitCheck = null,
            hasLiveSession = true,
            nowMs = nowMs,
        )
        assertEquals("Screen time today", active.title)
        assertEquals("1 unlock · Guard paused", active.text)
        assertEquals(ChronometerMode.COUNT_UP, active.chronometerMode)
        assertEquals(nowMs - screenTimeMs, active.chronometerBaseEpochMs)
        assertEquals(StatusNotificationFormatter.INTERVAL_ACTIVE_APP_MS, active.nextUpdateIntervalMs)
    }

    @Test
    fun countsDownLiveWhenLimitedAppIsOpenAndStopsWhenReached() {
        val group = LimitGroup(
            id = 1L,
            name = "Social Media",
            packageNames = setOf("com.instagram.android"),
            scope = LimitScope.COMBINED,
            period = LimitPeriod.PER_DAY,
            limitMinutes = 30,
        )
        val check = LimitCheckResult(
            isBlocked = false,
            matchedGroup = group,
            usedMs = 16 * 60_000L,
            limitMs = 30 * 60_000L,
            remainingMs = 14 * 60_000L,
            resetsAtMs = 0L,
        )

        val content = StatusNotificationFormatter.build(
            todayScreenTimeMs = 84 * 60_000L,
            todayUnlockCount = 5,
            guardingEnabled = true,
            activeAppLabel = "Instagram",
            activeLimitCheck = check,
            hasLiveSession = true,
            nowMs = nowMs,
        )

        assertEquals("Instagram · Social Media", content.title)
        assertEquals("Today: 1h 24m · 16m / 30m daily", content.text)
        assertEquals(1800, content.progressMax)
        assertEquals(960, content.progressCurrent)
        assertEquals(ChronometerMode.COUNT_DOWN, content.chronometerMode)
        assertEquals(nowMs + 14 * 60_000L, content.chronometerBaseEpochMs)
        assertEquals(StatusNotificationFormatter.INTERVAL_LIMIT_PROGRESS_MS, content.nextUpdateIntervalMs)

        // When group name matches app name, use period title instead of duplicating the name
        val sameNameGroup = group.copy(name = "YouTube", period = LimitPeriod.PER_HOUR, limitMinutes = 10)
        val hourlyCheck = LimitCheckResult(
            isBlocked = false,
            matchedGroup = sameNameGroup,
            usedMs = (9 * 60 + 15) * 1_000L,
            limitMs = 10 * 60_000L,
            remainingMs = 45_000L,
            resetsAtMs = 0L,
        )
        val sameNameContent = StatusNotificationFormatter.build(
            todayScreenTimeMs = 12 * 60_000L,
            todayUnlockCount = 2,
            guardingEnabled = true,
            activeAppLabel = "YouTube",
            activeLimitCheck = hourlyCheck,
            hasLiveSession = true,
            nowMs = nowMs,
        )
        assertEquals("YouTube · Hourly limit", sameNameContent.title)
        assertEquals(ChronometerMode.COUNT_DOWN, sameNameContent.chronometerMode)
        assertEquals(nowMs + 45_000L, sameNameContent.chronometerBaseEpochMs)

        // Limit reached stops chronometer
        val reached = StatusNotificationFormatter.build(
            todayScreenTimeMs = 30 * 60_000L,
            todayUnlockCount = 3,
            guardingEnabled = true,
            activeAppLabel = "Instagram",
            activeLimitCheck = check.copy(isBlocked = true, usedMs = 30 * 60_000L, remainingMs = 0L),
            hasLiveSession = true,
            nowMs = nowMs,
        )
        assertEquals("Instagram · Limit reached", reached.title)
        assertEquals(ChronometerMode.NONE, reached.chronometerMode)
    }
}
