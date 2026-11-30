package com.mattanis.onesec.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun SettingsScreen(
    state: OneSecState,
    permissionStatus: PermissionStatus,
    onToggleGuarding: (Boolean) -> Unit,
    onGlobalDelayChange: (Int) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onResetOnScreenOffChange: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onPreviewPause: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Settings",
            leadingActionLabel = "← Back",
            onLeadingAction = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            // 1. Guarding toggle + quiet stats
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "PROTECTION",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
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

                        if (state.stats.totalInterceptions > 0) {
                            OneSecHairline()
                            OneSecText(
                                text = "${state.stats.mindfulExits} mindful exits · ${state.stats.mindfulExitRatePercent}% walked away",
                                style = typography.caption,
                                color = colors.inkSecondary,
                            )
                        }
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

            // 3. Grace window
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "GRACE WINDOW",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        OneSecText(
                            text = "Time allowed after continuing before pausing again.",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                        CooldownChipsRow(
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

            // 4. System actions
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "SYSTEM",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        SettingsActionRow(
                            label = "Preview pause screen",
                            trailingLabel = "→",
                            highlightTrailing = false,
                            onClick = onPreviewPause,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun SettingsActionRow(
    label: String,
    trailingLabel: String,
    highlightTrailing: Boolean,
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
            .padding(horizontal = spacing.cardPadding, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OneSecText(
            text = label,
            style = typography.bodyMedium,
            color = colors.inkPrimary,
        )
        OneSecText(
            text = trailingLabel,
            style = typography.caption,
            color = if (highlightTrailing) colors.accent else colors.inkSecondary,
        )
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
                    text = if (minutes == 0) "Always" else "${minutes}m",
                    style = OneSecTheme.typography.caption,
                    color = labelColor,
                )
            }
        }
    }
}
