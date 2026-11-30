package com.mattanis.onesec.feature.interception

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.mattanis.onesec.R
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import kotlin.math.PI
import kotlin.math.sin

private data class BubbleSeed(
    val xFraction: Float,
    val radiusDp: Float,
    val speedCyclesPerSec: Float,
    val phaseOffset: Float,
    val driftDp: Float,
    val alpha: Float,
)

private val LiquidBubbles = listOf(
    BubbleSeed(0.08f, 1.5f, 0.24f, 0.12f, 2.2f, 0.34f),
    BubbleSeed(0.16f, 2.1f, 0.19f, 0.58f, 2.8f, 0.28f),
    BubbleSeed(0.24f, 1.3f, 0.31f, 0.33f, 1.8f, 0.40f),
    BubbleSeed(0.34f, 2.4f, 0.17f, 0.77f, 3.0f, 0.26f),
    BubbleSeed(0.43f, 1.6f, 0.26f, 0.05f, 2.1f, 0.36f),
    BubbleSeed(0.52f, 1.9f, 0.22f, 0.46f, 2.5f, 0.32f),
    BubbleSeed(0.61f, 1.4f, 0.29f, 0.89f, 1.9f, 0.38f),
    BubbleSeed(0.70f, 2.3f, 0.18f, 0.21f, 2.7f, 0.27f),
    BubbleSeed(0.79f, 1.5f, 0.25f, 0.64f, 2.0f, 0.35f),
    BubbleSeed(0.88f, 2.0f, 0.20f, 0.41f, 2.4f, 0.30f),
    BubbleSeed(0.94f, 1.3f, 0.28f, 0.83f, 1.6f, 0.34f),
)

@Composable
fun LiquidOnesecWordmark(
    fillProgress: Float,
    timeSeconds: Float,
    modifier: Modifier = Modifier,
    word: String = "onesec",
) {
    val context = LocalContext.current
    val colors = OneSecTheme.colors

    val serifItalicTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.instrument_serif_italic)
            ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }

    val outlinePaint = remember(serifItalicTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val textMeasurePaint = remember(serifItalicTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifItalicTypeface
        }
    }
    val backWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val frontWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val bubbleFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val bubbleRimPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }

    val glyphPath = remember { Path() }
    val wavePathFront = remember { Path() }
    val wavePathBack = remember { Path() }
    val glyphBounds = remember { RectF() }

    val liquidDeep = Color(0xFF9F8E72).toArgb()
    val liquidMid = colors.accent.toArgb()
    val liquidHighlight = colors.inkPrimary.toArgb()
    val backWaveArgb = colors.accent.copy(alpha = 0.34f).toArgb()
    val outlineColorIdle = Color(0xFF47443D)
    val outlineColorActive = Color(0xFF7B766B)

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        // Fit "onesec" gracefully to ~82% of canvas width, capped so height always fits
        val referenceSize = 100f
        textMeasurePaint.textSize = referenceSize
        val refWidth = textMeasurePaint.measureText(word).coerceAtLeast(1f)
        val fittedSize = ((size.width * 0.82f) / refWidth * referenceSize)
            .coerceAtMost(size.height * 0.78f)
        textMeasurePaint.textSize = fittedSize

        glyphPath.reset()
        textMeasurePaint.getTextPath(word, 0, word.length, 0f, 0f, glyphPath)
        glyphPath.computeBounds(glyphBounds, true)

        val offsetX = (size.width - glyphBounds.width()) / 2f - glyphBounds.left
        val offsetY = (size.height - glyphBounds.height()) / 2f - glyphBounds.top
        glyphPath.offset(offsetX, offsetY)
        glyphPath.computeBounds(glyphBounds, true)

        val clampedFill = fillProgress.coerceIn(0f, 1f)
        val envelope = InterceptionRitual.waveEnvelope(clampedFill)
        val waveAmp = 5.5.dp.toPx() * envelope
        val glyphTop = glyphBounds.top
        val glyphBottom = glyphBounds.bottom
        val glyphHeight = glyphBounds.height().coerceAtLeast(1f)
        val glyphWidth = glyphBounds.width().coerceAtLeast(1f)

        // Slight top overshoot at 1.0f so wave clears tallest serif curves cleanly
        val liquidSurfaceY = glyphBottom - (glyphHeight + 6.dp.toPx()) * clampedFill + 3.dp.toPx() * (1f - clampedFill)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            // 1. Clip liquid & bubbles strictly inside the exact "onesec" letterforms
            if (clampedFill > 0.001f) {
                val saveCount = native.save()
                native.clipPath(glyphPath)

                val leftX = glyphBounds.left - 8.dp.toPx()
                val rightX = glyphBounds.right + 8.dp.toPx()
                val spanW = (rightX - leftX).coerceAtLeast(1f)
                val stepPx = 6.dp.toPx()

                // Secondary subtle back-wave for liquid depth
                if (envelope > 0.01f) {
                    wavePathBack.reset()
                    wavePathBack.moveTo(leftX, glyphBottom + 12.dp.toPx())
                    var x = leftX
                    while (x <= rightX + stepPx) {
                        val normX = (x - leftX) / spanW
                        val y = liquidSurfaceY - 1.5.dp.toPx() * envelope +
                            sin(normX * 2.0 * PI * 1.45 - timeSeconds * 1.35 + 1.4).toFloat() * (waveAmp * 0.72f)
                        wavePathBack.lineTo(x, y)
                        x += stepPx
                    }
                    wavePathBack.lineTo(rightX + stepPx, glyphBottom + 12.dp.toPx())
                    wavePathBack.close()
                    backWavePaint.color = backWaveArgb
                    native.drawPath(wavePathBack, backWavePaint)
                }

                // Primary liquid wave with calm vertical champagne-to-alabaster gradient
                wavePathFront.reset()
                wavePathFront.moveTo(leftX, glyphBottom + 12.dp.toPx())
                var x = leftX
                while (x <= rightX + stepPx) {
                    val normX = (x - leftX) / spanW
                    val primaryWave = sin(normX * 2.0 * PI * 1.6 + timeSeconds * 1.75).toFloat() * waveAmp
                    val secondaryRipple = sin(normX * 2.0 * PI * 3.1 - timeSeconds * 2.3).toFloat() * (waveAmp * 0.22f)
                    wavePathFront.lineTo(x, liquidSurfaceY + primaryWave + secondaryRipple)
                    x += stepPx
                }
                wavePathFront.lineTo(rightX + stepPx, glyphBottom + 12.dp.toPx())
                wavePathFront.close()

                frontWavePaint.shader = LinearGradient(
                    0f,
                    liquidSurfaceY - waveAmp,
                    0f,
                    glyphBottom,
                    intArrayOf(liquidHighlight, liquidMid, liquidDeep),
                    floatArrayOf(0f, 0.24f, 1f),
                    Shader.TileMode.CLAMP,
                )
                native.drawPath(wavePathFront, frontWavePaint)

                // Delicate rising bubbles clipped inside the liquid volume
                val liquidDepth = (glyphBottom - liquidSurfaceY).coerceAtLeast(0f)
                if (liquidDepth > 10.dp.toPx() && clampedFill < 0.995f) {
                    val bubbleClip = native.save()
                    native.clipPath(wavePathFront)
                    bubbleRimPaint.strokeWidth = 0.8.dp.toPx()

                    for (seed in LiquidBubbles) {
                        val travelProgress = ((timeSeconds * seed.speedCyclesPerSec + seed.phaseOffset) % 1f)
                        val bubbleY = glyphBottom - travelProgress * (liquidDepth + 6.dp.toPx())
                        if (bubbleY < liquidSurfaceY - 2.dp.toPx() || bubbleY > glyphBottom) continue

                        val sway = sin(travelProgress * 2.0 * PI * 1.5 + seed.phaseOffset * 6.0).toFloat() *
                            seed.driftDp.dp.toPx()
                        val bubbleX = glyphBounds.left + seed.xFraction * glyphWidth + sway
                        val radiusPx = seed.radiusDp.dp.toPx()

                        // Fade bubbles softly as they appear near bottom and pop near surface
                        val fadeIn = (travelProgress / 0.15f).coerceIn(0f, 1f)
                        val fadeOut = ((1f - travelProgress) / 0.18f).coerceIn(0f, 1f)
                        val effectiveAlpha = seed.alpha * minOf(fadeIn, fadeOut)

                        bubbleFillPaint.color = colors.canvas.copy(alpha = effectiveAlpha * 0.35f).toArgb()
                        bubbleRimPaint.color = colors.inkPrimary.copy(alpha = effectiveAlpha).toArgb()

                        native.drawCircle(bubbleX, bubbleY, radiusPx, bubbleFillPaint)
                        native.drawCircle(bubbleX, bubbleY, radiusPx, bubbleRimPaint)
                    }
                    native.restoreToCount(bubbleClip)
                }

                native.restoreToCount(saveCount)
            }

            // 2. Subtle crisp outline drawn on top so the serif letterforms stay razor-sharp
            val outlineR = outlineColorIdle.red + (outlineColorActive.red - outlineColorIdle.red) * clampedFill
            val outlineG = outlineColorIdle.green + (outlineColorActive.green - outlineColorIdle.green) * clampedFill
            val outlineB = outlineColorIdle.blue + (outlineColorActive.blue - outlineColorIdle.blue) * clampedFill
            outlinePaint.color = Color(outlineR, outlineG, outlineB, 1f).toArgb()
            outlinePaint.strokeWidth = 1.25.dp.toPx()
            native.drawPath(glyphPath, outlinePaint)
        }
    }
}
