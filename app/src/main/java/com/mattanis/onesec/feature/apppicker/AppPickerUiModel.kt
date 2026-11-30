package com.mattanis.onesec.feature.apppicker

import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver

data class AppPickerItem(
    val packageName: String,
    val label: String,
    val isGuarded: Boolean,
    val customDelaySeconds: Int?,
    val effectiveDelaySeconds: Int,
)

object AppPickerFilter {
    fun buildItems(
        installedApps: List<InstalledApp>,
        state: OneSecState,
        query: String,
    ): List<AppPickerItem> {
        val trimmedQuery = query.trim()
        return installedApps
            .asSequence()
            .filter { app ->
                trimmedQuery.isEmpty() ||
                    app.label.contains(trimmedQuery, ignoreCase = true) ||
                    app.packageName.contains(trimmedQuery, ignoreCase = true)
            }
            .map { app ->
                val config = state.guardedApps[app.packageName]
                val isGuarded = config?.enabled == true
                val customDelay = config?.customDelaySeconds
                val effectiveDelay = PauseConfigResolver.clampDelaySeconds(
                    customDelay ?: state.settings.globalDelaySeconds,
                )
                AppPickerItem(
                    packageName = app.packageName,
                    label = app.label,
                    isGuarded = isGuarded,
                    customDelaySeconds = customDelay,
                    effectiveDelaySeconds = effectiveDelay,
                )
            }
            .sortedWith(
                compareByDescending<AppPickerItem> { it.isGuarded }
                    .thenBy { it.label.lowercase() },
            )
            .toList()
    }
}
