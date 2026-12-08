package com.prism.music.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.draw.shadow

/** Bottom navigation model for the floating glass tab bar. */
data class TabItem(val icon: ImageVector, val label: String)

val prismTabs = listOf(
    TabItem(Icons.Rounded.Home, "Home"),
    TabItem(Icons.Rounded.LibraryMusic, "Library"),
    TabItem(Icons.Rounded.Search, "Search"),
    TabItem(Icons.Rounded.Settings, "Settings"),
)

// Apple Music-inspired liquid-glass palette: pink -> magenta -> purple -> lavender.
private val TabPink = Color(0xFFFF7BB8)
private val TabMagenta = Color(0xFFE85BC4)
private val TabPurple = Color(0xFFA25AF5)
private val TabLavender = Color(0xFFC9A0FF)

private val CapsuleBrush = Brush.horizontalGradient(
    listOf(TabPink, TabMagenta, TabPurple, TabLavender),
)
private val SurfaceWashBrush = Brush.verticalGradient(
    listOf(
        TabPink.copy(alpha = 0.20f),
        TabMagenta.copy(alpha = 0.13f),
        TabPurple.copy(alpha = 0.15f),
        TabLavender.copy(alpha = 0.22f),
    ),
)
private val EdgeBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.85f),
    0.5f to Color.White.copy(alpha = 0.16f),
    1f to Color.White.copy(alpha = 0.42f),
)
private val BarGlossBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.34f),
    0.45f to Color.Transparent,
)
private val CapsuleGlossBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.48f),
    0.35f to Color.Transparent,
)
private val CapsuleEdgeBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.75f),
    1f to Color.White.copy(alpha = 0.25f),
)

/**
 * Floating Apple-Music-style "Liquid Glass" tab bar: a detached milky capsule
 * with heavy backdrop blur, specular edge highlights and a pink-purple gradient
 * capsule that springs between the tabs.
 */
@Composable
fun GlassTabBar(
    state: HazeState,
    isDark: Boolean,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(31.dp)
    val capsuleShape = RoundedCornerShape(26.dp)
    val idleColor = Color.White.copy(alpha = if (isDark) 0.62f else 0.74f)

    BoxWithConstraints(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(min = 280.dp, max = 460.dp)
            .fillMaxWidth()
            .height(62.dp)
            .shadow(
                elevation = 22.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = TabPurple.copy(alpha = 0.32f),
            )
            .glassSurface(
                state = state,
                shape = shape,
                tint = Color.White.copy(alpha = if (isDark) 0.34f else 0.62f),
                blurRadius = 42.dp,
            )
            .background(SurfaceWashBrush, shape)
            .border(1.dp, EdgeBrush, shape),
    ) {
        val slot = maxWidth / prismTabs.size
        val capsuleOffset by animateDpAsState(
            targetValue = 5.dp + slot * selected,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 460f),
            label = "capsuleSlide",
        )

        // Elongated pink-purple gradient capsule behind the active tab.
        Box(
            modifier = Modifier
                .offset(x = capsuleOffset)
                .width(slot - 10.dp)
                .fillMaxHeight()
                .padding(vertical = 5.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = capsuleShape,
                    ambientColor = TabPurple.copy(alpha = 0.30f),
                    spotColor = TabMagenta.copy(alpha = 0.45f),
                )
                .background(CapsuleBrush, capsuleShape)
                .border(1.dp, CapsuleEdgeBrush, capsuleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .align(Alignment.TopCenter)
                    .background(CapsuleGlossBrush, capsuleShape),
            )
        }

        // Unified glossy sheen across the top of the whole bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(BarGlossBrush, shape),
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            prismTabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else idleColor,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tabColor",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.14f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "tabScale",
                )
                val interaction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(interaction, amount = 0.9f)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconColor,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.3.sp,
                            ),
                            color = iconColor,
                        )
                    }
                }
            }
        }
    }
}
