package com.mattanis.onesec.feature.interception

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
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

private data class OrderedContour(
    val path: Path,
    val length: Float,
    val leftX: Float,
)

private class CachedGlyphContours {
    var widthPx: Float = -1f
    var heightPx: Float = -1f
    var fullPath: Path = Path()
    var bounds: RectF = RectF()
    var contours: List<OrderedContour> = emptyList()
    var totalLength: Float = 0f
}

@Composable
fun DrawnOnesecWordmark(
    drawProgress: Float,
    modifier: Modifier = Modifier,
    word: String = "onesec",
) {
    val context = LocalContext.current
    val colors = OneSecTheme.colors

    val serifItalicTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.instrument_serif_italic)
            ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }

    val measurePaint = remember(serifItalicTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifItalicTypeface
        }
    }
    val ghostPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color(0xFF191816).toArgb()
        }
    }
    val inkStrokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val nibGlowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val nibCorePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }

    val cache = remember(word) { CachedGlyphContours() }
    val segmentPath = remember { Path() }
    val tipPos = remember { FloatArray(2) }

    val inkStart = colors.accent.toArgb()
    val inkEnd = colors.inkPrimary.toArgb()

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        if (cache.widthPx != size.width || cache.heightPx != size.height) {
            cache.widthPx = size.width
            cache.heightPx = size.height

            val referenceSize = 100f
            measurePaint.textSize = referenceSize
            val refWidth = measurePaint.measureText(word).coerceAtLeast(1f)
            val fittedSize = ((size.width * 0.84f) / refWidth * referenceSize)
                .coerceAtMost(size.height * 0.82f)
            measurePaint.textSize = fittedSize

            val full = Path()
            measurePaint.getTextPath(word, 0, word.length, 0f, 0f, full)
            val bounds = RectF()
            full.computeBounds(bounds, true)

            val offsetX = (size.width - bounds.width()) / 2f - bounds.left
            val offsetY = (size.height - bounds.height()) / 2f - bounds.top
            full.offset(offsetX, offsetY)
            full.computeBounds(bounds, true)

            // Extract every contour from the kerned path and sort left-to-right (o -> n -> e -> s -> e -> c)
            val pm = PathMeasure(full, false)
            val extracted = mutableListOf<OrderedContour>()
            val cBounds = RectF()
            do {
                val len = pm.length
                if (len > 0f) {
                    val cPath = Path()
                    pm.getSegment(0f, len, cPath, true)
                    cPath.computeBounds(cBounds, true)
                    extracted.add(OrderedContour(path = cPath, length = len, leftX = cBounds.left))
                }
            } while (pm.nextContour())

            val sorted = extracted.sortedBy { it.leftX }
            cache.fullPath = full
            cache.bounds = bounds
            cache.contours = sorted
            cache.totalLength = sorted.sumOf { it.length.toDouble() }.toFloat().coerceAtLeast(1f)
        }

        val clamped = drawProgress.coerceIn(0f, 1f)
        val targetLength = cache.totalLength * clamped

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            // Whisper-faint ghost presence so the screen stays grounded while empty
            native.drawPath(cache.fullPath, ghostPaint)

            if (targetLength <= 0.01f) return@drawIntoCanvas

            inkStrokePaint.strokeWidth = 1.65.dp.toPx()
            inkStrokePaint.shader = LinearGradient(
                cache.bounds.left,
                0f,
                cache.bounds.right,
                0f,
                inkStart,
                inkEnd,
                Shader.TileMode.CLAMP,
            )

            var remaining = targetLength
            var hasActiveTip = false

            for (contour in cache.contours) {
                if (remaining <= 0f) break
                if (remaining >= contour.length) {
                    native.drawPath(contour.path, inkStrokePaint)
                    remaining -= contour.length
                } else {
                    segmentPath.reset()
                    val pm = PathMeasure(contour.path, false)
                    pm.getSegment(0f, remaining, segmentPath, true)
                    native.drawPath(segmentPath, inkStrokePaint)
                    if (pm.getPosTan(remaining, tipPos, null)) {
                        hasActiveTip = true
                    }
                    remaining = 0f
                }
            }

            // Delicate warm ink nib highlight while tracing
            if (hasActiveTip && clamped < 0.999f) {
                nibGlowPaint.color = colors.accent.copy(alpha = 0.28f).toArgb()
                nibCorePaint.color = colors.inkPrimary.toArgb()
                native.drawCircle(tipPos[0], tipPos[1], 6.dp.toPx(), nibGlowPaint)
                native.drawCircle(tipPos[0], tipPos[1], 2.dp.toPx(), nibCorePaint)
            }
        }
    }
}
