package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

enum class OneSecButtonStyle {
    Primary,
    Secondary,
    Ghost,
    Destructive,
}

@Composable
fun OneSecButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: OneSecButtonStyle = OneSecButtonStyle.Primary,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
) {
    val colors = OneSecTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetBackground = when (style) {
        OneSecButtonStyle.Primary -> if (isPressed) Color(0xFFD6D1C8) else colors.inkPrimary
        OneSecButtonStyle.Secondary -> if (isPressed) colors.surfacePressed else colors.surface
        OneSecButtonStyle.Ghost -> if (isPressed) colors.surface else Color.Transparent
        OneSecButtonStyle.Destructive -> if (isPressed) Color(0xFF311B18) else Color(0xFF221412)
    }
    val targetBorder = when (style) {
        OneSecButtonStyle.Primary -> Color.Transparent
        OneSecButtonStyle.Secondary -> if (isPressed) colors.hairlineStrong else colors.hairline
        OneSecButtonStyle.Ghost -> Color.Transparent
        OneSecButtonStyle.Destructive -> if (isPressed) colors.destructive else colors.destructive.copy(alpha = 0.65f)
    }
    val textColor = when (style) {
        OneSecButtonStyle.Primary -> colors.inkOnPrimary
        OneSecButtonStyle.Secondary -> colors.inkPrimary
        OneSecButtonStyle.Ghost -> colors.inkSecondary
        OneSecButtonStyle.Destructive -> Color(0xFFD98476)
    }

    val background by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_btn_bg",
    )
    val border by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_btn_border",
    )

    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusMd)

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.42f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(background, shape)
            .then(
                if (style == OneSecButtonStyle.Secondary || style == OneSecButtonStyle.Destructive) {
                    Modifier.border(OneSecTheme.spacing.borderWidth, border, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = label,
            style = OneSecTheme.typography.bodyMedium,
            color = textColor,
        )
    }
}
