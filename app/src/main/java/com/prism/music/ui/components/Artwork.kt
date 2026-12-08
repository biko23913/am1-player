package com.prism.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * Artwork tile. Renders the MediaStore album art when available, otherwise a
 * soft gradient placeholder with a music note.
 */
@Composable
fun Artwork(
    artUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val base = if (size != Dp.Unspecified) {
        Modifier.size(size)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    }
    if (artUri != null) {
        Box(modifier = modifier.then(base).clip(shape)) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Hairline definition so covers read crisply on dark glass.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        shape = shape,
                    ),
            )
        }
    } else {
        Box(
            modifier = modifier
                .then(base)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceVariant,
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(if (size != Dp.Unspecified) size / 3 else 64.dp),
            )
        }
    }
}

/** Large placeholder gradient used for playlists and detail headers. */
@Composable
fun gradientPlaceholder(accent: Color): Brush =
    Brush.linearGradient(
        listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.45f))
    )
