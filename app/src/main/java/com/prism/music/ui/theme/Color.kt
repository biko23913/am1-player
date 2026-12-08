package com.prism.music.ui.theme

import androidx.compose.ui.graphics.Color

// Apple Music signature pink-red
val ApplePinkLight = Color(0xFFFA233B)
val ApplePinkDark = Color(0xFFFC3C44)

// Light scheme (iOS system colors)
val LightBackground = Color(0xFFFFFFFF)
val LightGroupedBackground = Color(0xFFF2F2F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF2F2F7)
val LightOutline = Color(0xFFE5E5EA)
val LightSecondaryText = Color(0xFF8E8E93)

// Dark scheme
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF1C1C1E)
val DarkSurfaceVariant = Color(0xFF2C2C2E)
val DarkOutline = Color(0xFF38383A)
val DarkSecondaryText = Color(0xFF98989F)

// Dark-glass surface ladder: layered charcoal for depth on a pure-black canvas.
val GlassSurfaceLow = Color(0xFF121215)
val GlassSurfaceMid = Color(0xFF191920)
val GlassSurfaceHigh = Color(0xFF232330)
val GlassOutlineSoft = Color(0xFF2A2A31)
val GlassOutlineFaint = Color.White.copy(alpha = 0.08f)

fun appleAccent(isDark: Boolean): Color = if (isDark) ApplePinkDark else ApplePinkLight
