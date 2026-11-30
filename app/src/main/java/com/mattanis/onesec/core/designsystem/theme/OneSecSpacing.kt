package com.mattanis.onesec.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class OneSecSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val screenHorizontal: Dp = 24.dp,
    val cardPadding: Dp = 18.dp,
    val borderWidth: Dp = 1.dp,
    val radiusSm: Dp = 4.dp,
    val radiusMd: Dp = 6.dp,
)

object OneSecMotion {
    const val DurationShortMs: Int = 220
    const val DurationMeasuredMs: Int = 460
    const val DurationRitualMs: Int = 780

    val EasingMeasured: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

val DefaultOneSecSpacing = OneSecSpacing()

val LocalOneSecSpacing = staticCompositionLocalOf { DefaultOneSecSpacing }
