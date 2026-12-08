package com.prism.music.util

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import com.prism.music.ui.theme.appleAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.luminance

/**
 * Extracts an accent color from album artwork with Palette, adjusting it for
 * comfortable contrast in the current theme. Results are cached per artwork.
 */
object Accent {

    private val cache = mutableMapOf<String, Color>()

    suspend fun of(context: Context, artUri: String?, isDark: Boolean): Color {
        if (artUri == null) return appleAccent(isDark)
        val key = "$artUri#$isDark"
        cache[key]?.let { return it }

        val color = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(artUri)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable
                val bitmap = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    ?: return@runCatching appleAccent(isDark)
                val palette = Palette.from(bitmap).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.darkVibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch
                    ?: return@runCatching appleAccent(isDark)
                adjustForContrast(Color(swatch.rgb), isDark)
            }.getOrDefault(appleAccent(isDark))
        }
        cache[key] = color
        return color
    }

    /** Keeps the accent readable against both light and dark backgrounds. */
    fun adjustForContrast(color: Color, isDark: Boolean): Color {
        val luminance = color.luminance()
        return when {
            isDark && luminance < 0.45f -> lerp(color, Color.White, 0.35f)
            !isDark && luminance > 0.55f -> lerp(color, Color.Black, 0.30f)
            else -> color
        }
    }
}
