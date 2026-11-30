package com.mattanis.onesec.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.analytics.AnalyticsOverview
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.feature.apppicker.AppIconFrame
import com.mattanis.onesec.feature.apppicker.PerAppDelayOverlay
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun HomeScreen(
    state: OneSecState,
    overview: AnalyticsOverview,
    permissionStatus: PermissionStatus,
    installedAppsProvider: InstalledAppsProvider,
    onSetCustomDelay: (packageName: String, customDelaySeconds: Int?) -> Unit,
    onUnguardApp: (packageName: String) -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }
    var editingApp by remember { mutableStateOf<Pair<GuardedAppConfig, String>?>(null) }

    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }

    val activeGuarded = remember(state.guardedApps, installedAppMap) {
        state.activeGuardedApps.sortedBy { cfg ->
            (installedAppMap[cfg.packageName]?.label ?: cfg.packageName).lowercase()
        }
    }
    val attempts24hByPkg = remember(overview.appBreakdown) {
        overview.appBreakdown.associate { it.packageName to it.attemptsLast24h }
    }

    val isActive = permissionStatus.allCorePermissionsGranted &&
        state.settings.guardingEnabled &&
        activeGuarded.isNotEmpty()

    val statusText = when {
        !permissionStatus.allCorePermissionsGranted -> "Setup needed"
        !state.settings.guardingEnabled -> "Paused"
        activeGuarded.isEmpty() -> "Idle"
        else -> "Active"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding(),
        ) {
            // Top bar: signature italic wordmark on left, understated status indicator on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OneSecText(
                    text = "onesec",
                    style = typography.brandWordmark,
                    color = colors.inkPrimary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isActive) colors.accent else colors.inkTertiary),
                    )
                    OneSecText(
                        text = statusText,
                        style = typography.caption,
                        color = if (isActive) colors.accent else colors.inkSecondary,
                    )
                }
            }

            OneSecHairline()

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = spacing.screenHorizontal,
                    vertical = 24.dp,
                ),
            ) {
                item(key = "hero") {
                    val headline = when {
                        !permissionStatus.allCorePermissionsGranted -> "Finish setup to begin"
                        !state.settings.guardingEnabled -> "Guarding is paused"
                        activeGuarded.isEmpty() -> "Choose apps to pause"
                        else -> "${DurationFormatting.formatVerbose(state.settings.globalDelaySeconds)} before opening"
                    }

                    val subline = when {
                        !permissionStatus.allCorePermissionsGranted ->
                            "Grant Accessibility & display permissions so guarded apps pause automatically."
                        !state.settings.guardingEnabled ->
                            "Re-enable anytime in Settings."
                        overview.attemptsLast24h > 0 ->
                            "${overview.attemptsLast24h} attempts in 24h · ${overview.resistedLast24h} walked away"
                        activeGuarded.isNotEmpty() ->
                            "Tap an app below to customize its pause or remove it."
                        else ->
                            "Add distracting apps to place a calm pause between impulse and scrolling."
                    }

                    OneSecText(
                        text = headline,
                        style = typography.screenTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OneSecText(
                        text = subline,
                        style = typography.body,
                        color = colors.inkSecondary,
                    )

                    if (!permissionStatus.allCorePermissionsGranted) {
                        Spacer(modifier = Modifier.height(18.dp))
                        OneSecSurface(
                            borderColor = colors.accent.copy(alpha = 0.6f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            onClick = onOpenPermissions,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OneSecText(
                                    text = "Complete permissions",
                                    style = typography.bodyMedium,
                                    color = colors.accent,
                                )
                                OneSecIcon(
                                    type = OneSecIconType.ChevronRight,
                                    color = colors.accent,
                                    size = 16.dp,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                }

                if (activeGuarded.isNotEmpty()) {
                    item(key = "guarded_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OneSecText(
                                text = "GUARDED · ${activeGuarded.size}",
                                style = typography.label,
                                color = colors.inkTertiary,
                            )
                            OneSecText(
                                text = "Add / Edit",
                                style = typography.caption,
                                color = colors.accent,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onOpenAppPicker,
                                    )
                                    .padding(vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OneSecHairline()
                    }

                    itemsIndexed(
                        items = activeGuarded,
                        key = { _, config -> config.packageName },
                    ) { _, config ->
                        val label = installedAppMap[config.packageName]?.label
                            ?: config.packageName
                        HomeGuardedAppRow(
                            config = config,
                            appLabel = label,
                            attempts24h = attempts24hByPkg[config.packageName] ?: 0,
                            globalDelaySeconds = state.settings.globalDelaySeconds,
                            installedAppsProvider = installedAppsProvider,
                            onClick = { editingApp = config to label },
                        )
                        OneSecHairline()
                    }
                } else {
                    item(key = "empty_cta") {
                        OneSecButton(
                            label = "Select apps to guard",
                            onClick = onOpenAppPicker,
                            style = OneSecButtonStyle.Primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = editingApp != null,
            enter = fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
            exit = fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
        ) {
            val target = editingApp
            if (target != null) {
                val (config, label) = target
                PerAppDelayOverlay(
                    appLabel = label,
                    packageName = config.packageName,
                    currentCustomDelaySeconds = config.customDelaySeconds,
                    globalDelaySeconds = state.settings.globalDelaySeconds,
                    onDismiss = { editingApp = null },
                    onSave = { customDelay ->
                        onSetCustomDelay(config.packageName, customDelay)
                        editingApp = null
                    },
                    onRemove = {
                        onUnguardApp(config.packageName)
                        editingApp = null
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeGuardedAppRow(
    config: GuardedAppConfig,
    appLabel: String,
    attempts24h: Int,
    globalDelaySeconds: Int,
    installedAppsProvider: InstalledAppsProvider,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = config.packageName) {
        value = installedAppsProvider.loadAppIcon(config.packageName)
    }

    val effectiveDelay = PauseConfigResolver.clampDelaySeconds(
        config.customDelaySeconds ?: globalDelaySeconds,
    )
    val isCustom = config.customDelaySeconds != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconFrame(label = appLabel, icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = appLabel,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (attempts24h > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                OneSecText(
                    text = "$attempts24h ${if (attempts24h == 1) "attempt" else "attempts"} in 24h",
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        OneSecText(
            text = DurationFormatting.formatCompact(effectiveDelay),
            style = typography.caption,
            color = if (isCustom) colors.accent else colors.inkSecondary,
        )
    }
}
