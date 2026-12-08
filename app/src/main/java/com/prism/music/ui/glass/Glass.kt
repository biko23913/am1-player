package com.prism.music.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

/** Translucent overlay tint stacked on top of the blurred backdrop. */
fun glassTint(isDark: Boolean, alpha: Float = 0.55f): Color =
    (if (isDark) Color(0xFF141416) else Color(0xFFFFFFFF)).copy(alpha = alpha)

/**
 * Liquid-glass surface: hardware backdrop blur (via Haze) with a translucent
 * tint on top. Below Android 12 Haze automatically falls back to a scrim.
 */
fun Modifier.glassSurface(
    state: HazeState,
    shape: Shape,
    tint: Color,
    blurRadius: Dp = 28.dp,
): Modifier = clip(shape)
    .hazeBlur(
        input = HazeInput.Sources(state),
        style = HazeBlurStyle.then {
            blurRadius(blurRadius)
        },
    )
    .background(tint, shape)

/** Full-bleed blurred backdrop, e.g. the Now Playing background artwork. */
fun Modifier.glassBackdrop(
    state: HazeState,
    blurRadius: Dp = 72.dp,
    tint: Color = Color.Transparent,
): Modifier = hazeBlur(
    input = HazeInput.Sources(state),
    style = HazeBlurStyle.then {
        blurRadius(blurRadius)
    },
).background(tint)

/**
 * Translucent panel with a hairline edge — used for settings cards, chips
 * and inline bars where a full backdrop blur would be too heavy.
 */
fun Modifier.glassPanel(
    shape: Shape,
    tint: Color,
    borderColor: Color = Color.White.copy(alpha = 0.10f),
): Modifier = clip(shape)
    .background(tint, shape)
    .border(1.dp, borderColor, shape)

/** Springy press-in scale, used on rows, cards and pills. */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    amount: Float = 0.97f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) amount else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
