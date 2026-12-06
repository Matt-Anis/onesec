package com.mattanis.onesec.core.data

import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseAnimationStyle
import kotlinx.coroutines.flow.Flow

interface OneSecRepository {
    val state: Flow<OneSecState>

    suspend fun setGuardingEnabled(enabled: Boolean)
    suspend fun setGlobalDelaySeconds(seconds: Int)
    suspend fun setSessionRecheckEnabled(enabled: Boolean)
    suspend fun setCooldownMinutes(minutes: Int)
    suspend fun setReopenGraceSeconds(seconds: Int)
    suspend fun setResetCooldownOnScreenOff(reset: Boolean)
    suspend fun setPersistentNotificationEnabled(enabled: Boolean)
    suspend fun setPauseAnimationStyle(style: PauseAnimationStyle)
    suspend fun setShowAttemptsOnPause(show: Boolean)
    suspend fun setShowSecondsOnPause(show: Boolean)
    suspend fun setHasCompletedOnboarding(completed: Boolean)
    suspend fun setAppGuarded(packageName: String, guarded: Boolean)
    suspend fun setAppCustomDelay(packageName: String, customDelaySeconds: Int?)
    suspend fun recordMindfulExit()
    suspend fun recordContinuedSession()
}
