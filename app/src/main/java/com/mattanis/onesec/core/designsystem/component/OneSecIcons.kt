package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class OneSecIconType {
    Guard,
    Limits,
    Insights,
    Settings,
    Back,
    ChevronLeft,
    ChevronRight,
    Plus,
}

@Composable
fun OneSecIcon(
    type: OneSecIconType,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 1.6.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokePx = strokeWidth.toPx()
        val stroke = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (type) {
            OneSecIconType.Guard -> {
                // Minimalist architectural shield with subtle pause bars inside
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.23f)
                    lineTo(w * 0.84f, h * 0.52f)
                    cubicTo(w * 0.84f, h * 0.74f, w * 0.68f, h * 0.86f, w * 0.5f, h * 0.92f)
                    cubicTo(w * 0.32f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.52f)
                    lineTo(w * 0.16f, h * 0.23f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
                // Inner pause bars
                drawLine(
                    color = color,
                    start = Offset(w * 0.42f, h * 0.39f),
                    end = Offset(w * 0.42f, h * 0.61f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.58f, h * 0.39f),
                    end = Offset(w * 0.58f, h * 0.61f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            OneSecIconType.Limits -> {
                // Minimalist architectural hourglass
                drawLine(color, Offset(w * 0.24f, h * 0.14f), Offset(w * 0.76f, h * 0.14f), strokePx, StrokeCap.Round)
                drawLine(color, Offset(w * 0.24f, h * 0.86f), Offset(w * 0.76f, h * 0.86f), strokePx, StrokeCap.Round)
                val glass = Path().apply {
                    moveTo(w * 0.30f, h * 0.14f)
                    lineTo(w * 0.30f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.50f)
                    lineTo(w * 0.30f, h * 0.68f)
                    lineTo(w * 0.30f, h * 0.86f)
                    moveTo(w * 0.70f, h * 0.14f)
                    lineTo(w * 0.70f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.50f)
                    lineTo(w * 0.70f, h * 0.68f)
                    lineTo(w * 0.70f, h * 0.86f)
                }
                drawPath(path = glass, color = color, style = stroke)
            }

            OneSecIconType.Insights -> {
                // Minimalist 3-bar analytics chart with crisp baseline
                drawLine(
                    color = color,
                    start = Offset(w * 0.12f, h * 0.86f),
                    end = Offset(w * 0.88f, h * 0.86f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                val barW = w * 0.15f
                val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.19f, h * 0.52f),
                    size = Size(barW, h * 0.34f),
                    cornerRadius = corner,
                    style = stroke,
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.425f, h * 0.22f),
                    size = Size(barW, h * 0.64f),
                    cornerRadius = corner,
                    style = stroke,
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.66f, h * 0.38f),
                    size = Size(barW, h * 0.48f),
                    cornerRadius = corner,
                    style = stroke,
                )
            }

            OneSecIconType.Settings -> {
                // Architectural dual sliders
                val y1 = h * 0.32f
                val y2 = h * 0.68f
                val r = w * 0.10f
                val k1 = w * 0.36f
                val k2 = w * 0.66f

                drawLine(color, Offset(w * 0.12f, y1), Offset(k1 - r, y1), strokePx, StrokeCap.Round)
                drawLine(color, Offset(k1 + r, y1), Offset(w * 0.88f, y1), strokePx, StrokeCap.Round)
                drawCircle(color, radius = r, center = Offset(k1, y1), style = stroke)

                drawLine(color, Offset(w * 0.12f, y2), Offset(k2 - r, y2), strokePx, StrokeCap.Round)
                drawLine(color, Offset(k2 + r, y2), Offset(w * 0.88f, y2), strokePx, StrokeCap.Round)
                drawCircle(color, radius = r, center = Offset(k2, y2), style = stroke)
            }

            OneSecIconType.Back -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.78f, h * 0.5f),
                    end = Offset(w * 0.22f, h * 0.5f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                val head = Path().apply {
                    moveTo(w * 0.46f, h * 0.26f)
                    lineTo(w * 0.22f, h * 0.5f)
                    lineTo(w * 0.46f, h * 0.74f)
                }
                drawPath(head, color = color, style = stroke)
            }

            OneSecIconType.ChevronLeft -> {
                val chevron = Path().apply {
                    moveTo(w * 0.62f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.5f)
                    lineTo(w * 0.62f, h * 0.76f)
                }
                drawPath(chevron, color = color, style = stroke)
            }

            OneSecIconType.ChevronRight -> {
                val chevron = Path().apply {
                    moveTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.5f)
                    lineTo(w * 0.38f, h * 0.76f)
                }
                drawPath(chevron, color = color, style = stroke)
            }

            OneSecIconType.Plus -> {
                drawLine(color, Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.8f), strokePx, StrokeCap.Round)
                drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), strokePx, StrokeCap.Round)
            }
        }
    }
}
