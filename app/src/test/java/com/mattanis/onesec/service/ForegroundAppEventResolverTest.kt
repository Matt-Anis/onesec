package com.mattanis.onesec.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundAppEventResolverTest {

    @Test
    fun selectsLatestNonTransientResumedPackageAfterWatermark() {
        val events = listOf(
            UsageForegroundEvent("com.instagram.android", ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED, 1_000L),
            UsageForegroundEvent("com.android.systemui", ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED, 1_500L),
            UsageForegroundEvent("com.google.android.youtube", 2 /* ACTIVITY_PAUSED */, 2_000L),
            UsageForegroundEvent("com.google.android.youtube", ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED, 2_500L),
            UsageForegroundEvent("com.google.android.inputmethod.latin", ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED, 3_000L),
        )
        val transients = InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES + "com.google.android.inputmethod.latin"

        val result = ForegroundAppEventResolver.resolveLatestResumed(
            events = events,
            lastProcessedTimestampMs = 1_000L,
            transientPackages = transients,
        )

        assertEquals("com.google.android.youtube", result.latestResumedPackage)
        assertEquals(2_500L, result.latestTimestampMs)
    }

    @Test
    fun returnsNullWhenNoNewEventsAfterWatermark() {
        val events = listOf(
            UsageForegroundEvent("com.instagram.android", ForegroundAppEventResolver.EVENT_ACTIVITY_RESUMED, 5_000L),
        )

        val result = ForegroundAppEventResolver.resolveLatestResumed(
            events = events,
            lastProcessedTimestampMs = 5_000L,
        )

        assertNull(result.latestResumedPackage)
        assertEquals(5_000L, result.latestTimestampMs)
    }
}
