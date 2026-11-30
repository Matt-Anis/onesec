package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.mattanis.onesec.core.designsystem.theme.LocalOneSecContentColor
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    bordered: Boolean = true,
    borderColor: Color = OneSecTheme.colors.hairline,
    cornerRadius: Dp = OneSecTheme.spacing.radiusMd,
    contentPadding: PaddingValues = PaddingValues(OneSecTheme.spacing.cardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = OneSecTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val baseBackground = if (elevated) colors.surfaceElevated else colors.surface
    val animatedBackground by animateColorAsState(
        targetValue = if (onClick != null && isPressed) colors.surfacePressed else baseBackground,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_surface_bg",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    val borderModifier = if (bordered) {
        Modifier.border(
            width = OneSecTheme.spacing.borderWidth,
            color = borderColor,
            shape = shape,
        )
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalOneSecContentColor provides colors.inkPrimary) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(animatedBackground, shape)
                .then(borderModifier)
                .then(interactiveModifier)
                .padding(contentPadding),
            content = content,
        )
    }
}
