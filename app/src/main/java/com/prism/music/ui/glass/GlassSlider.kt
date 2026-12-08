package com.prism.music.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.fillMaxWidth

/**
 * Apple-Music-style slider: hairline rounded track, accent fill, and a knob
 * that appears only while the user is scrubbing. Pure pointer-input
 * implementation for full styling control.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    trackHeight: Dp = 5.dp,
    showKnob: Boolean = true,
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val knobScale by animateFloatAsState(
        targetValue = if (dragging && showKnob) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "knobScale",
    )
    val clamped = value.coerceIn(0f, 1f)

    fun fraction(x: Float): Float =
        if (widthPx > 0f) (x / widthPx).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDragStart()
                        onValueChange(fraction(offset.x))
                        onDragEnd()
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDragStart()
                        onValueChange(fraction(offset.x))
                    },
                    onDragEnd = {
                        dragging = false
                        onDragEnd()
                    },
                    onDragCancel = {
                        dragging = false
                        onDragEnd()
                    },
                ) { change, _ ->
                    change.consume()
                    onValueChange(fraction(change.position.x))
                }
            }
            .semantics { contentDescription = "Slider" },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .height(trackHeight)
                .fillMaxWidth(clamped.coerceAtLeast(0.001f))
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(accent),
        )
        if (showKnob) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        translationX = widthPx * clamped - 7.dp.toPx()
                    }
                    .scale(knobScale)
                    .shadow(elevation = 3.dp, shape = CircleShape, ambientColor = Color.Black.copy(alpha = 0.4f))
                    .background(Color.White, CircleShape),
            )
        }
    }
}
