package com.mattanis.onesec.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.InterceptionStats
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseAnimationStyle
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreOneSecRepository(
    private val dataStore: DataStore<Preferences>,
) : OneSecRepository {

    override val state: Flow<OneSecState> = dataStore.data.map { prefs ->
        val rawCooldown = prefs[KEY_COOLDOWN_MINUTES]
        val sessionRecheckEnabled = prefs[KEY_SESSION_RECHECK_ENABLED] ?: (rawCooldown != 0)
        val cooldownMinutes = if (rawCooldown == null || rawCooldown <= 0) {
            PauseSettings.DEFAULT_COOLDOWN_MINUTES
        } else {
            PauseConfigResolver.clampCooldownMinutes(rawCooldown)
        }
        val settings = PauseSettings(
            globalDelaySeconds = PauseConfigResolver.clampDelaySeconds(
                prefs[KEY_GLOBAL_DELAY_SECONDS] ?: PauseSettings.DEFAULT_GLOBAL_DELAY_SECONDS,
            ),
            sessionRecheckEnabled = sessionRecheckEnabled,
            cooldownMinutes = cooldownMinutes,
            reopenGraceSeconds = PauseConfigResolver.clampReopenGraceSeconds(
                prefs[KEY_REOPEN_GRACE_SECONDS] ?: PauseSettings.DEFAULT_REOPEN_GRACE_SECONDS,
            ),
            resetCooldownOnScreenOff = prefs[KEY_RESET_COOLDOWN_SCREEN_OFF] ?: true,
            guardingEnabled = prefs[KEY_GUARDING_ENABLED] ?: true,
            persistentNotificationEnabled = prefs[KEY_PERSISTENT_NOTIFICATION_ENABLED] ?: true,
            animationStyle = PauseAnimationStyle.fromRaw(prefs[KEY_PAUSE_ANIMATION_STYLE]),
            showAttemptsOnPause = prefs[KEY_SHOW_ATTEMPTS_ON_PAUSE] ?: true,
            showSecondsOnPause = prefs[KEY_SHOW_SECONDS_ON_PAUSE] ?: false,
            hasCompletedOnboarding = prefs[KEY_HAS_COMPLETED_ONBOARDING] ?: false,
        )
        val guardedApps = GuardedAppCodec.decode(prefs[KEY_GUARDED_APPS].orEmpty())
        val stats = InterceptionStats(
            mindfulExits = (prefs[KEY_MINDFUL_EXITS] ?: 0).coerceAtLeast(0),
            continuedSessions = (prefs[KEY_CONTINUED_SESSIONS] ?: 0).coerceAtLeast(0),
        )
        OneSecState(
            settings = settings,
            guardedApps = guardedApps,
            stats = stats,
        )
    }

    override suspend fun setGuardingEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_GUARDING_ENABLED] = enabled
        }
    }

    override suspend fun setGlobalDelaySeconds(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_GLOBAL_DELAY_SECONDS] = PauseConfigResolver.clampDelaySeconds(seconds)
        }
    }

    override suspend fun setSessionRecheckEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SESSION_RECHECK_ENABLED] = enabled
        }
    }

    override suspend fun setCooldownMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_COOLDOWN_MINUTES] = PauseConfigResolver.clampCooldownMinutes(minutes)
        }
    }

    override suspend fun setReopenGraceSeconds(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_REOPEN_GRACE_SECONDS] = PauseConfigResolver.clampReopenGraceSeconds(seconds)
        }
    }

    override suspend fun setResetCooldownOnScreenOff(reset: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_RESET_COOLDOWN_SCREEN_OFF] = reset
        }
    }

    override suspend fun setPersistentNotificationEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PERSISTENT_NOTIFICATION_ENABLED] = enabled
        }
    }

    override suspend fun setPauseAnimationStyle(style: PauseAnimationStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_PAUSE_ANIMATION_STYLE] = style.name
        }
    }

    override suspend fun setShowAttemptsOnPause(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_ATTEMPTS_ON_PAUSE] = show
        }
    }

    override suspend fun setShowSecondsOnPause(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_SECONDS_ON_PAUSE] = show
        }
    }

    override suspend fun setHasCompletedOnboarding(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    override suspend fun setAppGuarded(packageName: String, guarded: Boolean) {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { prefs ->
            val current = GuardedAppCodec.decode(prefs[KEY_GUARDED_APPS].orEmpty()).toMutableMap()
            val existing = current[trimmed]
            if (guarded) {
                current[trimmed] = GuardedAppConfig(
                    packageName = trimmed,
                    enabled = true,
                    customDelaySeconds = existing?.customDelaySeconds,
                )
            } else if (existing?.customDelaySeconds != null) {
                current[trimmed] = existing.copy(enabled = false)
            } else {
                current.remove(trimmed)
            }
            prefs[KEY_GUARDED_APPS] = GuardedAppCodec.encode(current)
        }
    }

    override suspend fun setAppCustomDelay(packageName: String, customDelaySeconds: Int?) {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return
        val normalized = customDelaySeconds?.let { PauseConfigResolver.clampDelaySeconds(it) }
        dataStore.edit { prefs ->
            val current = GuardedAppCodec.decode(prefs[KEY_GUARDED_APPS].orEmpty()).toMutableMap()
            val existing = current[trimmed]
            if (existing != null) {
                if (!existing.enabled && normalized == null) {
                    current.remove(trimmed)
                } else {
                    current[trimmed] = existing.copy(customDelaySeconds = normalized)
                }
            } else if (normalized != null) {
                current[trimmed] = GuardedAppConfig(
                    packageName = trimmed,
                    enabled = true,
                    customDelaySeconds = normalized,
                )
            }
            prefs[KEY_GUARDED_APPS] = GuardedAppCodec.encode(current)
        }
    }

    override suspend fun recordMindfulExit() {
        dataStore.edit { prefs ->
            prefs[KEY_MINDFUL_EXITS] = (prefs[KEY_MINDFUL_EXITS] ?: 0) + 1
        }
    }

    override suspend fun recordContinuedSession() {
        dataStore.edit { prefs ->
            prefs[KEY_CONTINUED_SESSIONS] = (prefs[KEY_CONTINUED_SESSIONS] ?: 0) + 1
        }
    }

    private companion object {
        val KEY_GUARDING_ENABLED = booleanPreferencesKey("guarding_enabled")
        val KEY_GLOBAL_DELAY_SECONDS = intPreferencesKey("global_delay_seconds")
        val KEY_SESSION_RECHECK_ENABLED = booleanPreferencesKey("session_recheck_enabled")
        val KEY_COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val KEY_REOPEN_GRACE_SECONDS = intPreferencesKey("reopen_grace_seconds")
        val KEY_RESET_COOLDOWN_SCREEN_OFF = booleanPreferencesKey("reset_cooldown_screen_off")
        val KEY_PERSISTENT_NOTIFICATION_ENABLED = booleanPreferencesKey("persistent_notification_enabled")
        val KEY_PAUSE_ANIMATION_STYLE = stringPreferencesKey("pause_animation_style")
        val KEY_SHOW_ATTEMPTS_ON_PAUSE = booleanPreferencesKey("show_attempts_on_pause")
        val KEY_SHOW_SECONDS_ON_PAUSE = booleanPreferencesKey("show_seconds_on_pause")
        val KEY_HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val KEY_GUARDED_APPS = stringSetPreferencesKey("guarded_apps")
        val KEY_MINDFUL_EXITS = intPreferencesKey("stats_mindful_exits")
        val KEY_CONTINUED_SESSIONS = intPreferencesKey("stats_continued_sessions")
    }
}
