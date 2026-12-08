package com.prism.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Prism theme. Follows the system light/dark setting; [accent] is the
 * artwork-adaptive primary color (falls back to the Apple Music pink).
 */
@Composable
fun PrismTheme(
    accent: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = ApplePinkDark,
            background = DarkBackground,
            onBackground = Color.White,
            surface = DarkBackground,
            onSurface = Color.White,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkSecondaryText,
            surfaceContainerLowest = Color(0xFF0A0A0C),
            surfaceContainerLow = GlassSurfaceLow,
            surfaceContainer = GlassSurfaceMid,
            surfaceContainerHigh = GlassSurfaceHigh,
            surfaceContainerHighest = Color(0xFF2C2C36),
            outline = DarkOutline,
            outlineVariant = GlassOutlineSoft,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = ApplePinkLight,
            background = LightBackground,
            onBackground = Color(0xFF1C1C1E),
            surface = LightSurface,
            onSurface = Color(0xFF1C1C1E),
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightSecondaryText,
            surfaceContainer = LightGroupedBackground,
            surfaceContainerHigh = LightGroupedBackground,
            outline = LightOutline,
            outlineVariant = LightOutline,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = PrismTypography,
        shapes = PrismShapes,
        content = content,
    )
}

/** Softly rounded component shape system: cards, sheets and dialogs. */
private val PrismShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
