package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecProgressLine(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = OneSecTheme.colors.hairline,
    progressColor: Color = OneSecTheme.colors.accent,
    thickness: Dp = 2.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = OneSecMotion.DurationMeasuredMs,
            easing = OneSecMotion.EasingMeasured,
        ),
        label = "onesec_progress_line",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness),
    ) {
        val centerY = size.height / 2f
        val strokePx = thickness.toPx()

        drawLine(
            color = trackColor,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt,
        )

        if (animatedProgress > 0f) {
            drawLine(
                color = progressColor,
                start = Offset(0f, centerY),
                end = Offset(size.width * animatedProgress, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Butt,
            )
        }
    }
}
