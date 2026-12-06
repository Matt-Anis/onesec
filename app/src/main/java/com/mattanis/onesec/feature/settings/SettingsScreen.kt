package com.mattanis.onesec.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseAnimationStyle
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun SettingsScreen(
    state: OneSecState,
    permissionStatus: PermissionStatus,
    hasAnalyticsHistory: Boolean,
    appVersionLabel: String,
    onToggleGuarding: (Boolean) -> Unit,
    onGlobalDelayChange: (Int) -> Unit,
    onSessionRecheckEnabledChange: (Boolean) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onReopenGraceSecondsChange: (Int) -> Unit,
    onResetOnScreenOffChange: (Boolean) -> Unit,
    onPersistentNotificationChange: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenPauseScreenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenGuidedTour: () -> Unit,
    onReportIssue: () -> Unit,
    onClearAnalytics: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        OneSecTopBar(title = "Settings")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // 1. Protection
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "PROTECTION",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            OneSecText(
                                text = "Pause guarded apps",
                                style = typography.bodyMedium,
                                color = colors.inkPrimary,
                            )
                            OneSecText(
                                text = if (state.settings.guardingEnabled) {
                                    "Active across ${state.activeGuardedApps.size} apps"
                                } else {
                                    "Temporarily paused"
                                },
                                style = typography.caption,
                                color = colors.inkSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(spacing.sm))
                        OneSecToggle(
                            checked = state.settings.guardingEnabled,
                            onCheckedChange = onToggleGuarding,
                        )
                    }
                }
            }

            // 2. Default pause duration
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "DEFAULT PAUSE",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    OneSecDurationSelector(
                        seconds = state.settings.globalDelaySeconds,
                        onSecondsChange = onGlobalDelayChange,
                    )
                }
            }

            // 3. Session re-check window
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "SESSION RE-CHECK WINDOW",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                OneSecText(
                                    text = "Periodic re-check",
                                    style = typography.bodyMedium,
                                    color = colors.inkPrimary,
                                )
                                OneSecText(
                                    text = if (state.settings.sessionRecheckEnabled) {
                                        "Pause again every ${state.settings.cooldownMinutes}m while staying in an app"
                                    } else {
                                        "Off · won't interrupt while you stay in an app"
                                    },
                                    style = typography.caption,
                                    color = colors.inkSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.sm))
                            OneSecToggle(
                                checked = state.settings.sessionRecheckEnabled,
                                onCheckedChange = onSessionRecheckEnabledChange,
                            )
                        }
                        AnimatedVisibility(
                            visible = state.settings.sessionRecheckEnabled,
                            enter = fadeIn(
                                tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                            ) + expandVertically(
                                tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                            ),
                            exit = fadeOut(
                                tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                            ) + shrinkVertically(
                                tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                            ),
                        ) {
                            CooldownChipsRow(
                                selectedMinutes = state.settings.cooldownMinutes,
                                onSelect = onCooldownMinutesChange,
                            )
                        }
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
                                    text = "Pause again after locking your phone",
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

            // 4. Re-open grace interval
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "RE-OPEN GRACE",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    ReopenGraceSelector(
                        seconds = state.settings.reopenGraceSeconds,
                        onSecondsChange = onReopenGraceSecondsChange,
                    )
                }
            }

            // 5. Pause screen & system
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "APPEARANCE & SYSTEM",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.cardPadding, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                OneSecText(
                                    text = "Live status notification",
                                    style = typography.bodyMedium,
                                    color = colors.inkPrimary,
                                )
                                OneSecText(
                                    text = when {
                                        !state.settings.persistentNotificationEnabled ->
                                            "Minimal status notification only"
                                        !permissionStatus.notificationsGranted ->
                                            "Allow notifications to display live status"
                                        else ->
                                            "Shows today's screen time & active limit left"
                                    },
                                    style = typography.caption,
                                    color = if (
                                        state.settings.persistentNotificationEnabled &&
                                        !permissionStatus.notificationsGranted
                                    ) {
                                        colors.accent
                                    } else {
                                        colors.inkSecondary
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.sm))
                            OneSecToggle(
                                checked = state.settings.persistentNotificationEnabled,
                                onCheckedChange = { enabled ->
                                    onPersistentNotificationChange(enabled)
                                    if (enabled && !permissionStatus.notificationsGranted) {
                                        onRequestNotificationPermission()
                                    }
                                },
                            )
                        }
                        if (
                            state.settings.persistentNotificationEnabled &&
                            !permissionStatus.notificationsGranted
                        ) {
                            OneSecHairline(
                                modifier = Modifier.padding(horizontal = spacing.cardPadding),
                            )
                            SettingsActionRow(
                                label = "Allow notifications",
                                trailingLabel = "Permission needed",
                                highlightTrailing = true,
                                onClick = onRequestNotificationPermission,
                            )
                        }
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        SettingsActionRow(
                            label = "Pause screen",
                            trailingLabel = when (state.settings.animationStyle) {
                                PauseAnimationStyle.LIQUID -> "Liquid fill"
                                PauseAnimationStyle.DRAW -> "Ink draw"
                            },
                            highlightTrailing = false,
                            onClick = onOpenPauseScreenSettings,
                        )
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        SettingsActionRow(
                            label = "Permissions",
                            trailingLabel = if (permissionStatus.allCorePermissionsGranted) {
                                "Active"
                            } else {
                                "Setup needed"
                            },
                            highlightTrailing = !permissionStatus.allCorePermissionsGranted,
                            onClick = onOpenPermissions,
                        )
                        if (hasAnalyticsHistory) {
                            OneSecHairline(
                                modifier = Modifier.padding(horizontal = spacing.cardPadding),
                            )
                            SettingsActionRow(
                                label = if (confirmClear) "Tap again to clear history" else "Clear analytics history",
                                trailingLabel = null,
                                highlightTrailing = false,
                                isDestructive = confirmClear,
                                onClick = {
                                    if (confirmClear) {
                                        onClearAnalytics()
                                        confirmClear = false
                                    } else {
                                        confirmClear = true
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // 6. Help & support
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "HELP & SUPPORT",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            label = "Guided tour",
                            trailingLabel = "Walkthrough",
                            highlightTrailing = false,
                            onClick = onOpenGuidedTour,
                        )
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        SettingsActionRow(
                            label = "Report an issue",
                            trailingLabel = "GitHub",
                            highlightTrailing = false,
                            onClick = onReportIssue,
                        )
                    }
                }
            }

            if (appVersionLabel.isNotBlank()) {
                OneSecText(
                    text = "onesec · v$appVersionLabel",
                    style = typography.caption,
                    color = colors.inkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(spacing.xs))
        }
    }
}

@Composable
private fun SettingsActionRow(
    label: String,
    trailingLabel: String?,
    highlightTrailing: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = spacing.cardPadding, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OneSecText(
            text = label,
            style = typography.bodyMedium,
            color = if (isDestructive) colors.destructive else colors.inkPrimary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (trailingLabel != null) {
                OneSecText(
                    text = trailingLabel,
                    style = typography.caption,
                    color = if (highlightTrailing) colors.accent else colors.inkSecondary,
                )
            }
            OneSecIcon(
                type = OneSecIconType.ChevronRight,
                color = colors.inkTertiary,
                size = 16.dp,
            )
        }
    }
}

@Composable
private fun CooldownChipsRow(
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
                label = "settings_cooldown_bg",
            )
            val border by animateColorAsState(
                targetValue = if (selected) colors.accent else colors.hairline,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "settings_cooldown_border",
            )
            val labelColor by animateColorAsState(
                targetValue = if (selected) colors.accent else colors.inkSecondary,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "settings_cooldown_text",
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
                    text = "${minutes}m",
                    style = OneSecTheme.typography.caption,
                    color = labelColor,
                )
            }
        }
    }
}

@Composable
private fun ReopenGraceSelector(
    seconds: Int,
    onSecondsChange: (Int) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val clamped = PauseConfigResolver.clampReopenGraceSeconds(seconds)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        OneSecText(
            text = if (clamped == 0) {
                "Always pause again whenever you leave and reopen a guarded app."
            } else {
                "Skip the pause if you return to a guarded app within ${PauseConfigResolver.formatReopenGraceVerbose(clamped)}."
            },
            style = typography.caption,
            color = colors.inkSecondary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            PauseSettings.ReopenGracePresetsSeconds.forEach { preset ->
                val selected = clamped == preset
                val shape = RoundedCornerShape(spacing.radiusSm)
                val background by animateColorAsState(
                    targetValue = if (selected) colors.accentSubtle else colors.canvas,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "settings_reopen_grace_bg",
                )
                val border by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.hairline,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "settings_reopen_grace_border",
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.inkSecondary,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "settings_reopen_grace_text",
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
                            onClick = { onSecondsChange(preset) },
                        )
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    OneSecText(
                        text = PauseConfigResolver.formatReopenGraceChip(preset),
                        style = typography.caption,
                        color = labelColor,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GraceStepperButton(
                symbol = "− 5s",
                enabled = clamped > PauseSettings.MIN_REOPEN_GRACE_SECONDS,
                onClick = {
                    onSecondsChange(
                        PauseConfigResolver.stepReopenGraceSeconds(
                            clamped,
                            -PauseSettings.REOPEN_GRACE_STEP_SECONDS,
                        ),
                    )
                },
            )
            OneSecText(
                text = PauseConfigResolver.formatReopenGraceVerbose(clamped),
                style = typography.bodyMedium,
                color = colors.inkPrimary,
            )
            GraceStepperButton(
                symbol = "+ 5s",
                enabled = clamped < PauseSettings.MAX_REOPEN_GRACE_SECONDS,
                onClick = {
                    onSecondsChange(
                        PauseConfigResolver.stepReopenGraceSeconds(
                            clamped,
                            PauseSettings.REOPEN_GRACE_STEP_SECONDS,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun GraceStepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusSm)

    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(colors.surfaceElevated, shape)
            .border(OneSecTheme.spacing.borderWidth, colors.hairline, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = symbol,
            style = OneSecTheme.typography.caption,
            color = colors.inkPrimary,
        )
    }
}
