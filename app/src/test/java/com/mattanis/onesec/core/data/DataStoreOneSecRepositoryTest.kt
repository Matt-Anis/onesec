package com.mattanis.onesec.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.mattanis.onesec.core.model.PauseAnimationStyle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreOneSecRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): DataStoreOneSecRepository {
        val file = File(tempFolder.newFolder(), "onesec_test.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file },
        )
        return DataStoreOneSecRepository(dataStore)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun persistsSettingsGuardedAppsAndStats() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)

        val initial = repo.state.first()
        assertEquals(30, initial.settings.globalDelaySeconds)
        assertTrue(initial.settings.sessionRecheckEnabled)
        assertEquals(5, initial.settings.cooldownMinutes)
        assertEquals(15, initial.settings.reopenGraceSeconds)
        assertTrue(initial.settings.guardingEnabled)
        assertTrue(initial.settings.persistentNotificationEnabled)
        assertEquals(PauseAnimationStyle.LIQUID, initial.settings.animationStyle)
        assertTrue(initial.settings.showAttemptsOnPause)
        assertFalse(initial.settings.showSecondsOnPause)
        assertFalse(initial.settings.hasCompletedOnboarding)
        assertTrue(initial.guardedApps.isEmpty())

        repo.setGlobalDelaySeconds(45)
        repo.setSessionRecheckEnabled(false)
        repo.setCooldownMinutes(10)
        repo.setReopenGraceSeconds(30)
        repo.setResetCooldownOnScreenOff(false)
        repo.setPersistentNotificationEnabled(false)
        repo.setPauseAnimationStyle(PauseAnimationStyle.DRAW)
        repo.setShowAttemptsOnPause(false)
        repo.setShowSecondsOnPause(true)
        repo.setHasCompletedOnboarding(true)
        repo.setAppGuarded("com.instagram.android", true)
        repo.setAppCustomDelay("com.instagram.android", 20)
        repo.recordMindfulExit()
        repo.recordMindfulExit()
        repo.recordContinuedSession()

        val updated = repo.state.first()
        assertEquals(45, updated.settings.globalDelaySeconds)
        assertFalse(updated.settings.sessionRecheckEnabled)
        assertEquals(10, updated.settings.cooldownMinutes)
        assertEquals(30, updated.settings.reopenGraceSeconds)
        assertFalse(updated.settings.resetCooldownOnScreenOff)
        assertFalse(updated.settings.persistentNotificationEnabled)
        assertEquals(PauseAnimationStyle.DRAW, updated.settings.animationStyle)
        assertFalse(updated.settings.showAttemptsOnPause)
        assertTrue(updated.settings.showSecondsOnPause)
        assertTrue(updated.settings.hasCompletedOnboarding)
        assertEquals(20, updated.guardedApps["com.instagram.android"]?.customDelaySeconds)
        assertTrue(updated.guardedApps["com.instagram.android"]?.enabled == true)
        assertEquals(2, updated.stats.mindfulExits)
        assertEquals(1, updated.stats.continuedSessions)

        // Toggling off preserves custom delay so re-enabling restores it
        repo.setAppGuarded("com.instagram.android", false)
        val afterDisable = repo.state.first()
        assertFalse(afterDisable.guardedApps["com.instagram.android"]!!.enabled)
        assertEquals(20, afterDisable.guardedApps["com.instagram.android"]?.customDelaySeconds)

        // Clearing custom delay on a disabled app cleans up the entry
        repo.setAppCustomDelay("com.instagram.android", null)
        val afterClear = repo.state.first()
        assertNull(afterClear.guardedApps["com.instagram.android"])
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun migratesLegacyZeroCooldownToDisabledSessionRecheck() = runTest(UnconfinedTestDispatcher()) {
        val file = File(tempFolder.newFolder(), "onesec_legacy.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file },
        )
        dataStore.edit { prefs ->
            prefs[intPreferencesKey("cooldown_minutes")] = 0
        }

        val repo = DataStoreOneSecRepository(dataStore)
        val migrated = repo.state.first()
        assertFalse(migrated.settings.sessionRecheckEnabled)
        assertEquals(5, migrated.settings.cooldownMinutes)
    }
}
