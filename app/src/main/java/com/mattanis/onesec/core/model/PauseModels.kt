package com.mattanis.onesec.core.model

import com.mattanis.onesec.core.designsystem.component.DurationFormatting

enum class PauseAnimationStyle {
    LIQUID,
    DRAW;

    companion object {
        fun fromRaw(raw: String?): PauseAnimationStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIQUID
    }
}

data class GuardedAppConfig(
    val packageName: String,
    val enabled: Boolean = true,
    val customDelaySeconds: Int? = null,
)

data class PauseSettings(
    val globalDelaySeconds: Int = DEFAULT_GLOBAL_DELAY_SECONDS,
    val sessionRecheckEnabled: Boolean = true,
    val cooldownMinutes: Int = DEFAULT_COOLDOWN_MINUTES,
    val reopenGraceSeconds: Int = DEFAULT_REOPEN_GRACE_SECONDS,
    val resetCooldownOnScreenOff: Boolean = true,
    val guardingEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = true,
    val animationStyle: PauseAnimationStyle = PauseAnimationStyle.LIQUID,
    val showAttemptsOnPause: Boolean = true,
    val showSecondsOnPause: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
) {
    companion object {
        const val DEFAULT_GLOBAL_DELAY_SECONDS: Int = 30
        const val DEFAULT_COOLDOWN_MINUTES: Int = 5
        const val MIN_COOLDOWN_MINUTES: Int = 1
        const val MAX_COOLDOWN_MINUTES: Int = 60
        val CooldownPresetsMinutes: List<Int> = listOf(1, 5, 10, 15)

        const val DEFAULT_REOPEN_GRACE_SECONDS: Int = 15
        const val MIN_REOPEN_GRACE_SECONDS: Int = 0
        const val MAX_REOPEN_GRACE_SECONDS: Int = 60
        const val REOPEN_GRACE_STEP_SECONDS: Int = 5
        val ReopenGracePresetsSeconds: List<Int> = listOf(0, 15, 30, 60)
    }
}

data class InterceptionStats(
    val mindfulExits: Int = 0,
    val continuedSessions: Int = 0,
) {
    val totalInterceptions: Int
        get() = mindfulExits + continuedSessions

    val mindfulExitRatePercent: Int
        get() = if (totalInterceptions == 0) 0 else (mindfulExits * 100) / totalInterceptions
}

data class OneSecState(
    val settings: PauseSettings = PauseSettings(),
    val guardedApps: Map<String, GuardedAppConfig> = emptyMap(),
    val stats: InterceptionStats = InterceptionStats(),
) {
    val activeGuardedApps: List<GuardedAppConfig>
        get() = guardedApps.values
            .filter { it.enabled }
            .sortedBy { it.packageName }
}

object PauseConfigResolver {
    fun clampDelaySeconds(seconds: Int): Int = DurationFormatting.clamp(seconds)

    fun clampCooldownMinutes(minutes: Int): Int =
        minutes.coerceIn(PauseSettings.MIN_COOLDOWN_MINUTES, PauseSettings.MAX_COOLDOWN_MINUTES)

    fun clampReopenGraceSeconds(seconds: Int): Int =
        seconds.coerceIn(PauseSettings.MIN_REOPEN_GRACE_SECONDS, PauseSettings.MAX_REOPEN_GRACE_SECONDS)

    fun stepReopenGraceSeconds(currentSeconds: Int, deltaSeconds: Int): Int =
        clampReopenGraceSeconds(currentSeconds + deltaSeconds)

    fun resolveEffectiveDelaySeconds(
        config: GuardedAppConfig,
        settings: PauseSettings,
    ): Int {
        val raw = config.customDelaySeconds ?: settings.globalDelaySeconds
        return clampDelaySeconds(raw)
    }

    fun resolveEffectiveDelaySeconds(
        packageName: String,
        state: OneSecState,
    ): Int? {
        if (!state.settings.guardingEnabled) return null
        val config = state.guardedApps[packageName] ?: return null
        if (!config.enabled) return null
        return resolveEffectiveDelaySeconds(config, state.settings)
    }

    fun formatCooldownLabel(minutes: Int): String {
        val clamped = clampCooldownMinutes(minutes)
        return when (clamped) {
            1 -> "1 min"
            else -> "$clamped min"
        }
    }

    fun formatSessionRecheckLabel(enabled: Boolean, minutes: Int): String =
        if (!enabled) "Off" else formatCooldownLabel(minutes)

    fun formatReopenGraceChip(seconds: Int): String = when (val clamped = clampReopenGraceSeconds(seconds)) {
        0 -> "Always"
        60 -> "1m"
        else -> "${clamped}s"
    }

    fun formatReopenGraceVerbose(seconds: Int): String = when (val clamped = clampReopenGraceSeconds(seconds)) {
        0 -> "Always check"
        60 -> "1 minute"
        else -> "$clamped seconds"
    }
}
