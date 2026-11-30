package com.mattanis.onesec.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecScaffold
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecVerticalHairline
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.feature.apppicker.AppIconFrame
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun HomeScreen(
    state: OneSecState,
    permissionStatus: PermissionStatus,
    installedAppsProvider: InstalledAppsProvider,
    onToggleGuarding: (Boolean) -> Unit,
    onGlobalDelayChange: (Int) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onResetOnScreenOffChange: (Boolean) -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenPermissions: () -> Unit,
    onPreviewPause: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }
    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }

    val activeGuarded = remember(state.guardedApps, installedAppMap) {
        state.activeGuardedApps.sortedBy { cfg ->
            (installedAppMap[cfg.packageName]?.label ?: cfg.packageName).lowercase()
        }
    }

    val statusText = when {
        !permissionStatus.allCorePermissionsGranted -> "Setup needed"
        !state.settings.guardingEnabled -> "Paused"
        activeGuarded.isEmpty() -> "No apps selected"
        else -> "Active"
    }

    OneSecScaffold(
        eyebrow = "onesec · $statusText",
        title = "Pause before impulse.",
        trailingAction = {
            OneSecToggle(
                checked = state.settings.guardingEnabled,
                onCheckedChange = onToggleGuarding,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            if (!permissionStatus.allCorePermissionsGranted) {
                OneSecSurface(
                    elevated = true,
                    borderColor = colors.accent.copy(alpha = 0.65f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        OneSecText(
                            text = "SETUP REQUIRED",
                            style = typography.label,
                            color = colors.accent,
                        )
                        OneSecText(
                            text = "Enable Accessibility & Display over apps so onesec can intercept guarded apps.",
                            style = typography.body,
                            color = colors.inkPrimary,
                        )
                        OneSecButton(
                            label = "Complete permissions",
                            onClick = onOpenPermissions,
                            style = OneSecButtonStyle.Primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Quiet editorial metrics bar
            OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(spacing.cardPadding),
                    ) {
                        OneSecText(
                            text = "MINDFUL EXITS",
                            style = typography.label,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OneSecText(
                            text = state.stats.mindfulExits.toString(),
                            style = typography.metric,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        OneSecText(
                            text = if (state.stats.totalInterceptions > 0) {
                                "${state.stats.mindfulExitRatePercent}% walked away"
                            } else {
                                "No pauses recorded yet"
                            },
                            style = typography.caption,
                            color = colors.inkTertiary,
                        )
                    }

                    OneSecVerticalHairline()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(spacing.cardPadding),
                    ) {
                        OneSecText(
                            text = "GUARDED APPS",
                            style = typography.label,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OneSecText(
                            text = activeGuarded.size.toString(),
                            style = typography.metric,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        OneSecText(
                            text = "Default ${DurationFormatting.formatCompact(state.settings.globalDelaySeconds)}",
                            style = typography.caption,
                            color = colors.inkTertiary,
                        )
                    }
                }
            }

            // Guarded apps list
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneSecText(
                        text = "GUARDED APPS",
                        style = typography.label,
                        color = colors.inkSecondary,
                    )
                    OneSecText(
                        text = if (activeGuarded.isEmpty()) "Select apps" else "Edit",
                        style = typography.caption,
                        color = colors.accent,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenAppPicker,
                        ),
                    )
                }

                if (activeGuarded.isEmpty()) {
                    OneSecSurface {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            OneSecText(
                                text = "Nothing guarded yet.",
                                style = typography.sectionTitle,
                                color = colors.inkPrimary,
                            )
                            OneSecText(
                                text = "Pick distracting apps like Instagram, YouTube, or X to introduce a calm breathing pause before they open.",
                                style = typography.body,
                                color = colors.inkSecondary,
                            )
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            OneSecButton(
                                label = "Select apps to guard",
                                onClick = onOpenAppPicker,
                                style = OneSecButtonStyle.Primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    OneSecSurface(
                        contentPadding = PaddingValues(0.dp),
                        onClick = onOpenAppPicker,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            activeGuarded.forEachIndexed { index, config ->
                                GuardedAppSummaryRow(
                                    config = config,
                                    appLabel = installedAppMap[config.packageName]?.label
                                        ?: config.packageName,
                                    globalDelaySeconds = state.settings.globalDelaySeconds,
                                    installedAppsProvider = installedAppsProvider,
                                )
                                if (index < activeGuarded.lastIndex) {
                                    OneSecHairline(
                                        modifier = Modifier.padding(horizontal = spacing.cardPadding),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Global pause duration
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "DEFAULT PAUSE DURATION",
                    style = typography.label,
                    color = colors.inkSecondary,
                )
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        OneSecText(
                            text = "Applies to every guarded app unless overridden individually.",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                        OneSecDurationSelector(
                            seconds = state.settings.globalDelaySeconds,
                            onSecondsChange = onGlobalDelayChange,
                        )
                    }
                }
            }

            // Cooldown / grace window
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "GRACE WINDOW AFTER CONTINUING",
                    style = typography.label,
                    color = colors.inkSecondary,
                )
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        OneSecText(
                            text = "Avoid re-triggering the pause during quick app switches.",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                        CooldownSelectorRow(
                            selectedMinutes = state.settings.cooldownMinutes,
                            onSelect = onCooldownMinutesChange,
                        )
                        OneSecHairline()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                OneSecText(
                                    text = "Reset on screen lock",
                                    style = typography.bodyMedium,
                                    color = colors.inkPrimary,
                                )
                                OneSecText(
                                    text = "Clear active grace windows when your phone locks.",
                                    style = typography.caption,
                                    color = colors.inkSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.sm))
                            OneSecToggle(
                                checked = state.settings.resetCooldownOnScreenOff,
                                onCheckedChange = onResetOnScreenOffChange,
                            )
                        }
                    }
                }
            }

            // Bottom utilities
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                OneSecButton(
                    label = "Preview pause",
                    onClick = onPreviewPause,
                    style = OneSecButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                )
                OneSecButton(
                    label = "Permissions",
                    onClick = onOpenPermissions,
                    style = OneSecButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun GuardedAppSummaryRow(
    config: GuardedAppConfig,
    appLabel: String,
    globalDelaySeconds: Int,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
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
            .padding(horizontal = spacing.cardPadding, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconFrame(label = appLabel, icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        OneSecText(
            text = appLabel,
            style = typography.bodyMedium,
            color = colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        OneSecText(
            text = if (isCustom) {
                "${DurationFormatting.formatCompact(effectiveDelay)} · custom"
            } else {
                DurationFormatting.formatCompact(effectiveDelay)
            },
            style = typography.caption,
            color = if (isCustom) colors.accent else colors.inkSecondary,
        )
    }
}

@Composable
private fun CooldownSelectorRow(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        PauseSettings.CooldownPresetsMinutes.forEach { minutes ->
            val selected = selectedMinutes == minutes
            val shape = RoundedCornerShape(spacing.radiusSm)
            val background by animateColorAsState(
                targetValue = if (selected) colors.accentSubtle else colors.canvas,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "cooldown_bg",
            )
            val border by animateColorAsState(
                targetValue = if (selected) colors.accent else colors.hairline,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "cooldown_border",
            )
            val labelColor by animateColorAsState(
                targetValue = if (selected) colors.accent else colors.inkSecondary,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "cooldown_text",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(shape)
                    .background(background, shape)
                    .border(spacing.borderWidth, border, shape)
                    .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(minutes) },
                    )
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                OneSecText(
                    text = if (minutes == 0) "Always" else "${minutes}m",
                    style = OneSecTheme.typography.caption,
                    color = labelColor,
                )
            }
        }
    }
}
