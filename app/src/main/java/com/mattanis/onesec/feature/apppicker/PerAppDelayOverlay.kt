package com.mattanis.onesec.feature.apppicker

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.CooldownCountdown
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecCooldownOverlay
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

private sealed interface PendingGuardChange {
    data object Remove : PendingGuardChange
    data class ShortenDelay(val nextCustomDelaySeconds: Int?) : PendingGuardChange
}

@Composable
fun PerAppDelayOverlay(
    appLabel: String,
    packageName: String,
    currentCustomDelaySeconds: Int?,
    globalDelaySeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var useCustom by remember(packageName) { mutableStateOf(currentCustomDelaySeconds != null) }
    var customDelay by remember(packageName) {
        mutableIntStateOf(currentCustomDelaySeconds ?: globalDelaySeconds)
    }
    var pendingChange by remember(packageName) { mutableStateOf<PendingGuardChange?>(null) }

    when (val pending = pendingChange) {
        PendingGuardChange.Remove -> {
            OneSecCooldownOverlay(
                eyebrow = "REMOVE FROM GUARD",
                title = "Remove $appLabel?",
                description = "$appLabel will open immediately without a pause screen.",
                confirmLabel = "Remove",
                confirmStyle = OneSecButtonStyle.Destructive,
                countdownKey = "remove_$packageName",
                onDismiss = { pendingChange = null },
                onConfirm = {
                    pendingChange = null
                    onRemove?.invoke()
                },
            )
            return
        }

        is PendingGuardChange.ShortenDelay -> {
            val nextEffective = DurationFormatting.clamp(pending.nextCustomDelaySeconds ?: globalDelaySeconds)
            OneSecCooldownOverlay(
                eyebrow = "SHORTEN PAUSE",
                title = "Lower pause for $appLabel?",
                description = "The pause before opening $appLabel will drop to ${DurationFormatting.formatVerbose(nextEffective)}.",
                confirmLabel = "Apply change",
                confirmStyle = OneSecButtonStyle.Primary,
                countdownKey = "shorten_${packageName}_$nextEffective",
                onDismiss = { pendingChange = null },
                onConfirm = {
                    pendingChange = null
                    onSave(pending.nextCustomDelaySeconds)
                },
            )
            return
        }

        null -> Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0A0A0A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        OneSecSurface(
            elevated = true,
            borderColor = colors.hairlineStrong,
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentPadding = PaddingValues(spacing.lg),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Column {
                    OneSecText(
                        text = "APP PAUSE",
                        style = typography.label,
                        color = colors.accent,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OneSecText(
                        text = appLabel,
                        style = typography.sectionTitle,
                        color = colors.inkPrimary,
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
                            text = "Custom duration",
                            style = typography.bodyMedium,
                            color = colors.inkPrimary,
                        )
                        OneSecText(
                            text = "Override default (${DurationFormatting.formatCompact(globalDelaySeconds)})",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.sm))
                    OneSecToggle(
                        checked = useCustom,
                        onCheckedChange = { useCustom = it },
                    )
                }

                if (useCustom) {
                    OneSecDurationSelector(
                        seconds = customDelay,
                        onSecondsChange = { customDelay = it },
                    )
                }

                Spacer(modifier = Modifier.height(spacing.xxs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    OneSecButton(
                        label = "Cancel",
                        onClick = onDismiss,
                        style = OneSecButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    OneSecButton(
                        label = "Save",
                        onClick = {
                            val nextCustom = if (useCustom) customDelay else null
                            if (
                                CooldownCountdown.isWeakeningGuardDelay(
                                    currentCustomDelaySeconds = currentCustomDelaySeconds,
                                    globalDelaySeconds = globalDelaySeconds,
                                    nextCustomDelaySeconds = nextCustom,
                                )
                            ) {
                                pendingChange = PendingGuardChange.ShortenDelay(nextCustom)
                            } else {
                                onSave(nextCustom)
                            }
                        },
                        style = OneSecButtonStyle.Primary,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (onRemove != null) {
                    OneSecHairline()
                    OneSecButton(
                        label = "Remove $appLabel from guard",
                        onClick = { pendingChange = PendingGuardChange.Remove },
                        style = OneSecButtonStyle.Destructive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
