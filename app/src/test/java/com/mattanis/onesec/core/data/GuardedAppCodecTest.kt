package com.mattanis.onesec.core.data

import com.mattanis.onesec.core.model.GuardedAppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedAppCodecTest {

    @Test
    fun roundTripsGuardedAppConfigsWithAndWithoutOverrides() {
        val original = mapOf(
            "com.instagram.android" to GuardedAppConfig("com.instagram.android", enabled = true, customDelaySeconds = null),
            "com.google.android.youtube" to GuardedAppConfig("com.google.android.youtube", enabled = true, customDelaySeconds = 20),
            "com.reddit.frontpage" to GuardedAppConfig("com.reddit.frontpage", enabled = false, customDelaySeconds = 45),
        )

        val encoded = GuardedAppCodec.encode(original)
        val decoded = GuardedAppCodec.decode(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun dropsMalformedEntriesAndClampsOutOfRangeDelays() {
        val decoded = GuardedAppCodec.decode(
            setOf(
                "malformed",
                "|1|30",
                "com.example.fast|1|1",
                "com.example.slow|1|999",
            ),
        )

        assertEquals(2, decoded.size)
        assertEquals(5, decoded["com.example.fast"]?.customDelaySeconds)
        assertEquals(300, decoded["com.example.slow"]?.customDelaySeconds)
    }

    @Test
    fun omitsDisabledEntriesWithoutCustomDelay() {
        val encoded = GuardedAppCodec.encode(
            mapOf(
                "com.example.off" to GuardedAppConfig("com.example.off", enabled = false, customDelaySeconds = null),
            ),
        )
        assertTrue(encoded.isEmpty())
    }
}
