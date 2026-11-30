package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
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
fun OneSecToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OneSecTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accentSubtle else colors.canvas,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationMeasuredMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_toggle_track",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.hairlineStrong,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationMeasuredMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_toggle_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.inkTertiary,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationMeasuredMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_toggle_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationMeasuredMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_toggle_offset",
    )

    val trackShape = RoundedCornerShape(4.dp)
    val thumbShape = RoundedCornerShape(2.dp)

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.42f)
            .size(width = 44.dp, height = 24.dp)
            .clip(trackShape)
            .background(trackColor, trackShape)
            .border(OneSecTheme.spacing.borderWidth, borderColor, trackShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(14.dp)
                .background(thumbColor, thumbShape),
        )
    }
}
