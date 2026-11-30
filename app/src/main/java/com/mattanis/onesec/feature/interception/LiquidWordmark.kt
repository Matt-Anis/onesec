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
    BubbleSeed(0.06f, 2.2f, 0.25f, 0.08f, 2.4f, 0.85f),
    BubbleSeed(0.13f, 3.0f, 0.19f, 0.52f, 3.2f, 0.78f),
    BubbleSeed(0.20f, 1.8f, 0.32f, 0.29f, 2.0f, 0.90f),
    BubbleSeed(0.27f, 3.3f, 0.17f, 0.74f, 3.0f, 0.75f),
    BubbleSeed(0.35f, 2.1f, 0.27f, 0.14f, 2.3f, 0.88f),
    BubbleSeed(0.42f, 2.8f, 0.21f, 0.61f, 2.8f, 0.82f),
    BubbleSeed(0.49f, 1.7f, 0.34f, 0.38f, 1.8f, 0.90f),
    BubbleSeed(0.56f, 3.2f, 0.18f, 0.85f, 3.1f, 0.78f),
    BubbleSeed(0.63f, 2.0f, 0.28f, 0.04f, 2.2f, 0.86f),
    BubbleSeed(0.70f, 2.9f, 0.22f, 0.47f, 2.9f, 0.80f),
    BubbleSeed(0.77f, 1.9f, 0.30f, 0.69f, 2.1f, 0.88f),
    BubbleSeed(0.84f, 2.6f, 0.20f, 0.23f, 2.6f, 0.82f),
    BubbleSeed(0.91f, 2.1f, 0.26f, 0.91f, 2.0f, 0.85f),
    BubbleSeed(0.96f, 1.6f, 0.31f, 0.43f, 1.7f, 0.86f),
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

    val textMeasurePaint = remember(serifItalicTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifItalicTypeface
        }
    }
    val ghostFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color(0xFF201F1C).toArgb()
        }
    }
    val backWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val frontWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val bubbleCorePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val bubbleRimPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }
    val bubbleGlintPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }

    val glyphPath = remember { Path() }
    val wavePathFront = remember { Path() }
    val wavePathBack = remember { Path() }
    val glyphBounds = remember { RectF() }

    val liquidDeep = Color(0xFF8C7D63).toArgb()
    val liquidMid = colors.accent.toArgb()
    val liquidHighlight = colors.inkPrimary.toArgb()
    val backWaveArgb = colors.accent.copy(alpha = 0.36f).toArgb()

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        // Fit "onesec" gracefully to ~84% of canvas width, capped so height always fits
        val referenceSize = 100f
        textMeasurePaint.textSize = referenceSize
        val refWidth = textMeasurePaint.measureText(word).coerceAtLeast(1f)
        val fittedSize = ((size.width * 0.84f) / refWidth * referenceSize)
            .coerceAtMost(size.height * 0.82f)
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
        val glyphBottom = glyphBounds.bottom
        val glyphHeight = glyphBounds.height().coerceAtLeast(1f)
        val glyphWidth = glyphBounds.width().coerceAtLeast(1f)

        val liquidSurfaceY = glyphBottom - (glyphHeight + 8.dp.toPx()) * clampedFill + 3.dp.toPx() * (1f - clampedFill)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            // 1. Barely visible matte charcoal silhouette of "onesec" (zero harsh outline)
            native.drawPath(glyphPath, ghostFillPaint)

            // 2. Clip liquid wave & crisp small bubbles strictly inside the letterforms
            if (clampedFill > 0.001f) {
                val saveCount = native.save()
                native.clipPath(glyphPath)

                val leftX = glyphBounds.left - 8.dp.toPx()
                val rightX = glyphBounds.right + 8.dp.toPx()
                val spanW = (rightX - leftX).coerceAtLeast(1f)
                val stepPx = 5.dp.toPx()

                // Secondary subtle back-wave for liquid depth
                if (envelope > 0.01f) {
                    wavePathBack.reset()
                    wavePathBack.moveTo(leftX, glyphBottom + 12.dp.toPx())
                    var x = leftX
                    while (x <= rightX + stepPx) {
                        val normX = (x - leftX) / spanW
                        val y = liquidSurfaceY - 2.dp.toPx() * envelope +
                            sin(normX * 2.0 * PI * 1.45 - timeSeconds * 1.35 + 1.4).toFloat() * (waveAmp * 0.75f)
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
                    val primaryWave = sin(normX * 2.0 * PI * 1.6 + timeSeconds * 1.8).toFloat() * waveAmp
                    val secondaryRipple = sin(normX * 2.0 * PI * 3.1 - timeSeconds * 2.4).toFloat() * (waveAmp * 0.24f)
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
                    floatArrayOf(0f, 0.22f, 1f),
                    Shader.TileMode.CLAMP,
                )
                native.drawPath(wavePathFront, frontWavePaint)

                // Crisp small rising bubbles inside the liquid volume
                val liquidDepth = (glyphBottom - liquidSurfaceY).coerceAtLeast(0f)
                if (liquidDepth > 6.dp.toPx() && clampedFill < 0.995f) {
                    val bubbleClip = native.save()
                    native.clipPath(wavePathFront)
                    bubbleRimPaint.strokeWidth = 1.0.dp.toPx()

                    for (seed in LiquidBubbles) {
                        val travelProgress = ((timeSeconds * seed.speedCyclesPerSec + seed.phaseOffset) % 1f)
                        val bubbleY = glyphBottom - travelProgress * (liquidDepth + 4.dp.toPx())
                        if (bubbleY < liquidSurfaceY - 2.dp.toPx() || bubbleY > glyphBottom) continue

                        val sway = sin(travelProgress * 2.0 * PI * 1.5 + seed.phaseOffset * 6.0).toFloat() *
                            seed.driftDp.dp.toPx()
                        val bubbleX = glyphBounds.left + seed.xFraction * glyphWidth + sway
                        val radiusPx = seed.radiusDp.dp.toPx()

                        val fadeIn = (travelProgress / 0.14f).coerceIn(0f, 1f)
                        val fadeOut = ((1f - travelProgress) / 0.16f).coerceIn(0f, 1f)
                        val effectiveAlpha = seed.alpha * minOf(fadeIn, fadeOut)

                        // Dark obsidian core + bright alabaster rim + tiny specular highlight
                        bubbleCorePaint.color = colors.canvas.copy(alpha = effectiveAlpha * 0.55f).toArgb()
                        bubbleRimPaint.color = Color(0xFFF6F3EC).copy(alpha = effectiveAlpha * 0.85f).toArgb()
                        bubbleGlintPaint.color = Color(0xFFFFFFFF).copy(alpha = effectiveAlpha * 0.75f).toArgb()

                        native.drawCircle(bubbleX, bubbleY, radiusPx, bubbleCorePaint)
                        native.drawCircle(bubbleX, bubbleY, radiusPx, bubbleRimPaint)
                        native.drawCircle(
                            bubbleX - radiusPx * 0.32f,
                            bubbleY - radiusPx * 0.32f,
                            (radiusPx * 0.26f).coerceAtLeast(0.7.dp.toPx()),
                            bubbleGlintPaint,
                        )
                    }
                    native.restoreToCount(bubbleClip)
                }

                // Subtle effervescent micro-bubbles lifting briefly off the surface inside the letters
                if (envelope > 0.05f && liquidDepth > 8.dp.toPx()) {
                    for (i in 0 until 6) {
                        val seed = LiquidBubbles[i * 2]
                        val popProgress = ((timeSeconds * 0.42f + seed.phaseOffset) % 1f)
                        val liftY = liquidSurfaceY - popProgress * 18.dp.toPx()
                        val bubbleX = glyphBounds.left + seed.xFraction * glyphWidth +
                            sin(popProgress * 4.0 + seed.phaseOffset * 8.0).toFloat() * 2.dp.toPx()
                        val r = (1.3.dp.toPx() + (i % 2) * 0.6.dp.toPx()) * (1f - popProgress * 0.45f)
                        val a = (1f - popProgress) * envelope * 0.55f
                        bubbleRimPaint.strokeWidth = 0.85.dp.toPx()
                        bubbleRimPaint.color = colors.accent.copy(alpha = a).toArgb()
                        native.drawCircle(bubbleX, liftY, r, bubbleRimPaint)
                    }
                }

                native.restoreToCount(saveCount)
            }
        }
    }
}
