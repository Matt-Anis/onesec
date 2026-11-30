package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale
import kotlin.math.abs

@Composable
fun OneSecWheelDurationPicker(
    totalMinutes: Int,
    allowHours: Boolean,
    onTotalMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxHours: Int = 12,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val clampedTotal = if (allowHours) {
        totalMinutes.coerceIn(1, maxHours * 60)
    } else {
        totalMinutes.coerceIn(1, 59)
    }

    val currentHours = if (allowHours) clampedTotal / 60 else 0
    val currentMinutes = if (allowHours) clampedTotal % 60 else clampedTotal

    val itemHeight = 46.dp
    val wheelHeight = itemHeight * 3
    val shape = RoundedCornerShape(spacing.radiusMd)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(wheelHeight)
            .clip(shape)
            .background(colors.surface, shape)
            .border(spacing.borderWidth, colors.hairline, shape),
    ) {
        // Centered active band with champagne hairlines
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .background(colors.accentSubtle.copy(alpha = 0.65f)),
        )
        OneSecHairline(
            color = colors.accent.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = itemHeight),
        )
        OneSecHairline(
            color = colors.accent.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = itemHeight),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (allowHours) {
                WheelDrum(
                    values = (0..maxHours).toList(),
                    selectedValue = currentHours,
                    unitSuffix = "h",
                    onValueSelected = { newH ->
                        val nextTotal = (newH * 60 + currentMinutes).coerceIn(1, maxHours * 60)
                        if (nextTotal != clampedTotal) {
                            onTotalMinutesChange(nextTotal)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )

                OneSecText(
                    text = ":",
                    style = typography.metricLarge,
                    color = colors.inkTertiary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )

                val minuteValues = if (currentHours == 0) (1..59).toList() else (0..59).toList()
                val safeMinute = if (currentHours == 0) currentMinutes.coerceAtLeast(1) else currentMinutes
                WheelDrum(
                    values = minuteValues,
                    selectedValue = safeMinute,
                    unitSuffix = "m",
                    onValueSelected = { newM ->
                        val nextTotal = (currentHours * 60 + newM).coerceIn(1, maxHours * 60)
                        if (nextTotal != clampedTotal) {
                            onTotalMinutesChange(nextTotal)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                WheelDrum(
                    values = (1..59).toList(),
                    selectedValue = currentMinutes.coerceIn(1, 59),
                    unitSuffix = "min",
                    onValueSelected = { newM ->
                        val nextTotal = newM.coerceIn(1, 59)
                        if (nextTotal != clampedTotal) {
                            onTotalMinutesChange(nextTotal)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(0.65f),
                )
            }
        }

        // Top & bottom cylindrical depth fade vignettes
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(itemHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.surface,
                            colors.surface.copy(alpha = 0.65f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(itemHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.surface.copy(alpha = 0.65f),
                            colors.surface,
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun WheelDrum(
    values: List<Int>,
    selectedValue: Int,
    unitSuffix: String,
    onValueSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemHeight = 46.dp
    val itemHeightPx = with(density) { itemHeight.toPx() }

    val targetIndex = values.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = targetIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    var lastEmittedIndex by remember(values) { mutableIntStateOf(targetIndex) }

    // Keep drum aligned if caller changes allowed range externally (e.g. switching Per Day -> Per Hour)
    LaunchedEffect(values, targetIndex) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != targetIndex) {
            lastEmittedIndex = targetIndex
            listState.scrollToItem(targetIndex)
        }
    }

    val centeredIndex by remember(values) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }
                ?.index
                ?.coerceIn(0, values.lastIndex.coerceAtLeast(0))
                ?: targetIndex
        }
    }

    LaunchedEffect(values) {
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .collect { idx ->
                if (idx != lastEmittedIndex && idx in values.indices) {
                    lastEmittedIndex = idx
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueSelected(values[idx])
                }
            }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 3),
    ) {
        items(count = values.size, key = { values[it] }) { index ->
            val value = values[index]
            val isCentered = index == centeredIndex

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .graphicsLayer {
                        val layoutInfo = listState.layoutInfo
                        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                        val distance = if (itemInfo != null && itemHeightPx > 0f) {
                            ((itemInfo.offset + itemInfo.size / 2f) - viewportCenter) / itemHeightPx
                        } else {
                            (index - centeredIndex).toFloat()
                        }
                        val clampedDist = distance.coerceIn(-1.5f, 1.5f)
                        rotationX = (-clampedDist * 48f).coerceIn(-68f, 68f)
                        cameraDistance = 12f * density.density
                        scaleX = (1f - abs(clampedDist) * 0.14f).coerceIn(0.75f, 1f)
                        scaleY = (1f - abs(clampedDist) * 0.22f).coerceIn(0.65f, 1f)
                        alpha = (1f - abs(clampedDist) * 0.62f).coerceIn(0.18f, 1f)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    OneSecText(
                        text = String.format(Locale.US, "%02d", value),
                        style = typography.metricLarge,
                        color = if (isCentered) colors.inkPrimary else colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    OneSecText(
                        text = unitSuffix,
                        style = typography.caption,
                        color = if (isCentered) colors.accent else colors.inkTertiary,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
        }
    }
}
