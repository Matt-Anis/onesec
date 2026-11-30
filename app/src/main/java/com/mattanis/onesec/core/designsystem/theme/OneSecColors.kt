package com.mattanis.onesec.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OneSecColors(
    val canvas: Color = Color(0xFF101010),
    val surface: Color = Color(0xFF171717),
    val surfaceElevated: Color = Color(0xFF1F1F1E),
    val surfacePressed: Color = Color(0xFF262624),
    val hairline: Color = Color(0xFF2B2B28),
    val hairlineStrong: Color = Color(0xFF42403A),
    val inkPrimary: Color = Color(0xFFEDEAE4),
    val inkSecondary: Color = Color(0xFF8F8B83),
    val inkTertiary: Color = Color(0xFF5C5953),
    val inkOnPrimary: Color = Color(0xFF101010),
    val accent: Color = Color(0xFFC8B898),
    val accentSubtle: Color = Color(0xFF221F1A),
    val destructive: Color = Color(0xFFB86B5E),
)

val CharcoalOneSecColors = OneSecColors()

val LocalOneSecColors = staticCompositionLocalOf { CharcoalOneSecColors }
val LocalOneSecContentColor = staticCompositionLocalOf { CharcoalOneSecColors.inkPrimary }
