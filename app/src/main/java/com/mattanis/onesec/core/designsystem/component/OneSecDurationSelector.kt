package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecDurationSelector(
    seconds: Int,
    onSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    presets: List<Int> = DurationFormatting.DefaultPresetsSeconds,
    showFineStepper: Boolean = true,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val clamped = DurationFormatting.clamp(seconds)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            presets.forEach { preset ->
                DurationChip(
                    label = DurationFormatting.formatCompact(preset),
                    selected = clamped == preset,
                    onClick = { onSecondsChange(DurationFormatting.clamp(preset)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showFineStepper) {
            Spacer(modifier = Modifier.height(spacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepperButton(
                    symbol = "− 5s",
                    enabled = clamped > DurationFormatting.MIN_PAUSE_SECONDS,
                    onClick = {
                        onSecondsChange(
                            DurationFormatting.stepBy(clamped, -DurationFormatting.STEP_SECONDS),
                        )
                    },
                )
                OneSecText(
                    text = DurationFormatting.formatVerbose(clamped),
                    style = OneSecTheme.typography.editorialQuote,
                    color = colors.inkPrimary,
                )
                StepperButton(
                    symbol = "+ 5s",
                    enabled = clamped < DurationFormatting.MAX_PAUSE_SECONDS,
                    onClick = {
                        onSecondsChange(
                            DurationFormatting.stepBy(clamped, DurationFormatting.STEP_SECONDS),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusSm)

    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSubtle else colors.canvas,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_duration_chip_bg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.hairline,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_duration_chip_border",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.inkSecondary,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_duration_chip_text",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(background, shape)
            .border(OneSecTheme.spacing.borderWidth, border, shape)
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = label,
            style = OneSecTheme.typography.caption,
            color = textColor,
        )
    }
}

@Composable
private fun StepperButton(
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
