package com.mattanis.onesec.feature.apppicker

import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPickerFilterTest {

    private val apps = listOf(
        InstalledApp("com.android.chrome", "Chrome"),
        InstalledApp("com.instagram.android", "Instagram"),
        InstalledApp("com.reddit.frontpage", "Reddit"),
        InstalledApp("com.google.android.youtube", "YouTube"),
    )

    @Test
    fun sortsGuardedAppsFirstThenAlphabetically() {
        val state = OneSecState(
            settings = PauseSettings(globalDelaySeconds = 30),
            guardedApps = mapOf(
                "com.google.android.youtube" to GuardedAppConfig("com.google.android.youtube", enabled = true, customDelaySeconds = 15),
                "com.instagram.android" to GuardedAppConfig("com.instagram.android", enabled = true, customDelaySeconds = null),
            ),
        )

        val items = AppPickerFilter.buildItems(apps, state, query = "")

        assertEquals(listOf("Instagram", "YouTube", "Chrome", "Reddit"), items.map { it.label })
        assertTrue(items[0].isGuarded)
        assertNull(items[0].customDelaySeconds)
        assertEquals(30, items[0].effectiveDelaySeconds)

        assertTrue(items[1].isGuarded)
        assertEquals(15, items[1].customDelaySeconds)
        assertEquals(15, items[1].effectiveDelaySeconds)

        assertFalse(items[2].isGuarded)
    }

    @Test
    fun filtersByLabelOrPackageNameCaseInsensitively() {
        val state = OneSecState()

        val byLabel = AppPickerFilter.buildItems(apps, state, query = "tube")
        assertEquals(listOf("YouTube"), byLabel.map { it.label })

        val byPackage = AppPickerFilter.buildItems(apps, state, query = "FRONTPAGE")
        assertEquals(listOf("Reddit"), byPackage.map { it.label })
    }
}
