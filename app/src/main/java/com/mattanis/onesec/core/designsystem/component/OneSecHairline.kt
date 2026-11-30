package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecHairline(
    modifier: Modifier = Modifier,
    color: Color = OneSecTheme.colors.hairline,
    thickness: Dp = OneSecTheme.spacing.borderWidth,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color),
    )
}

@Composable
fun OneSecVerticalHairline(
    modifier: Modifier = Modifier,
    color: Color = OneSecTheme.colors.hairline,
    thickness: Dp = OneSecTheme.spacing.borderWidth,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(thickness)
            .background(color),
    )
}
