package com.mattanis.onesec.service

import com.mattanis.onesec.core.model.LiveForegroundSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CompletedUsageSession(
    val packageName: String,
    val startMs: Long,
    val endMs: Long,
)

class ForegroundUsageTracker(
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val _liveSession = MutableStateFlow<LiveForegroundSession?>(null)
    val liveSession: StateFlow<LiveForegroundSession?> = _liveSession.asStateFlow()

    @Synchronized
    fun onAppEntered(packageName: String): CompletedUsageSession? {
        val now = clockMs()
        val current = _liveSession.value
        if (current != null && current.packageName == packageName) {
            return null
        }
        val completed = current?.takeIf { now > it.startedAtMs }?.let {
            CompletedUsageSession(it.packageName, it.startedAtMs, now)
        }
        _liveSession.value = LiveForegroundSession(packageName = packageName, startedAtMs = now)
        return completed
    }

    @Synchronized
    fun stopCurrentSession(): CompletedUsageSession? {
        val now = clockMs()
        val current = _liveSession.value ?: return null
        _liveSession.value = null
        return if (now > current.startedAtMs) {
            CompletedUsageSession(current.packageName, current.startedAtMs, now)
        } else {
            null
        }
    }

    @Synchronized
    fun currentSession(): LiveForegroundSession? = _liveSession.value
}
