package com.mattanis.onesec.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object OneSecTheme {
    val colors: OneSecColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOneSecColors.current

    val typography: OneSecTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalOneSecTypography.current

    val spacing: OneSecSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalOneSecSpacing.current
}

@Composable
fun OneSecTheme(
    colors: OneSecColors = CharcoalOneSecColors,
    typography: OneSecTypography = DefaultOneSecTypography,
    spacing: OneSecSpacing = DefaultOneSecSpacing,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalOneSecColors provides colors,
        LocalOneSecTypography provides typography,
        LocalOneSecSpacing provides spacing,
        LocalOneSecContentColor provides colors.inkPrimary,
        content = content,
    )
}
