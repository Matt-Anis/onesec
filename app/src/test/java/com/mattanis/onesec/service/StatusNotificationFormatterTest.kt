package com.mattanis.onesec.service

import com.mattanis.onesec.core.limits.LimitCheckResult
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusNotificationFormatterTest {

    @Test
    fun formatsDefaultDailyScreenTimeAndIdleCadence() {
        val idle = StatusNotificationFormatter.build(
            todayScreenTimeMs = (1 * 3600 + 24 * 60) * 1_000L,
            todayUnlockCount = 12,
            guardingEnabled = true,
            activeAppLabel = null,
            activeLimitCheck = null,
            hasLiveSession = false,
        )
        assertEquals("Screen time today · 1h 24m", idle.title)
        assertEquals("12 unlocks · Guard active", idle.text)
        assertEquals(0, idle.progressMax)
        assertEquals(StatusNotificationFormatter.INTERVAL_IDLE_MS, idle.nextUpdateIntervalMs)

        val pausedSingleUnlock = StatusNotificationFormatter.build(
            todayScreenTimeMs = 0L,
            todayUnlockCount = 1,
            guardingEnabled = false,
            activeAppLabel = null,
            activeLimitCheck = null,
            hasLiveSession = true,
        )
        assertEquals("Screen time today · 0m", pausedSingleUnlock.title)
        assertEquals("1 unlock · Guard paused", pausedSingleUnlock.text)
        assertEquals(StatusNotificationFormatter.INTERVAL_ACTIVE_APP_MS, pausedSingleUnlock.nextUpdateIntervalMs)
    }

    @Test
    fun formatsActiveLimitedAppWithRemainingTimeProgressAndFastFinalMinuteCadence() {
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
        )

        assertEquals("Instagram · 14m left", content.title)
        assertEquals("Today: 1h 24m · Social Media (16m / 30m daily)", content.text)
        assertEquals(1800, content.progressMax)
        assertEquals(960, content.progressCurrent)
        assertEquals(StatusNotificationFormatter.INTERVAL_ACTIVE_APP_MS, content.nextUpdateIntervalMs)

        // Final minute tightens update cadence to 5s and displays seconds remaining
        val hourlyGroup = group.copy(name = "Video", period = LimitPeriod.PER_HOUR, limitMinutes = 10)
        val finalMinuteCheck = LimitCheckResult(
            isBlocked = false,
            matchedGroup = hourlyGroup,
            usedMs = (9 * 60 + 15) * 1_000L,
            limitMs = 10 * 60_000L,
            remainingMs = 45_000L,
            resetsAtMs = 0L,
        )
        val urgent = StatusNotificationFormatter.build(
            todayScreenTimeMs = 12 * 60_000L,
            todayUnlockCount = 2,
            guardingEnabled = true,
            activeAppLabel = "YouTube",
            activeLimitCheck = finalMinuteCheck,
            hasLiveSession = true,
        )
        assertEquals("YouTube · 45s left", urgent.title)
        assertEquals("Today: 12m · Video (9m / 10m hourly)", urgent.text)
        assertEquals(StatusNotificationFormatter.INTERVAL_FINAL_MINUTE_MS, urgent.nextUpdateIntervalMs)
    }
}
