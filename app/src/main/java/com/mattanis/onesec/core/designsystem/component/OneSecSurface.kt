package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneSecSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    bordered: Boolean = true,
    borderColor: Color = OneSecTheme.colors.hairline,
    cornerRadius: Dp = OneSecTheme.spacing.radiusMd,
    contentPadding: PaddingValues = PaddingValues(OneSecTheme.spacing.cardPadding),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = OneSecTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isInteractive = onClick != null || onLongClick != null
    val baseBackground = if (elevated) colors.surfaceElevated else colors.surface
    val animatedBackground by animateColorAsState(
        targetValue = if (isInteractive && isPressed) colors.surfacePressed else baseBackground,
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationShortMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_surface_bg",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val interactiveModifier = when {
        onLongClick != null -> Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
        onClick != null -> Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
        else -> Modifier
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
