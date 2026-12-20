package com.beatlyd.presentation.library

import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Displays album artwork or artist photos with Coil.
 *
 * Automatically adapts the requested pixel target to the real layout bounds (using [LocalDensity])
 * so grid cards and full-screen artwork never upscale tiny thumbnails, and isolates memory-cache
 * keys between crisp foreground images, blurred backgrounds ([blurredBackground]), and palette
 * extraction bitmaps using [Precision.EXACT].
 */
@Composable
fun SongArtwork(
    audioUri: String?,
    albumArtworkUri: String?,
    modifier: Modifier = Modifier,
    onPalette: ((Color) -> Unit)? = null,
    thumbnailPx: Int = 512,
    blurredBackground: Boolean = false,
    placeholderIcon: ImageVector = Icons.Outlined.MusicNote,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val artworkCacheRevision = context.getSharedPreferences("beatlyd_images", android.content.Context.MODE_PRIVATE).getLong("artwork_revision", 0L)
    var albumSourceFailed by remember(albumArtworkUri, audioUri) { mutableStateOf(false) }
    val imageUri: Any? = when {
        !albumArtworkUri.isNullOrBlank() && !albumSourceFailed -> Uri.parse(albumArtworkUri)
        !audioUri.isNullOrBlank() -> Uri.parse(audioUri)
        else -> null
    }

    BoxWithConstraints(modifier = modifier) {
        val measuredMaxPx = with(density) {
            val w = if (constraints.hasBoundedWidth) maxWidth.roundToPx() else 0
            val h = if (constraints.hasBoundedHeight) maxHeight.roundToPx() else 0
            maxOf(w, h)
        }
        val effectivePx = if (blurredBackground) {
            256
        } else {
            maxOf(thumbnailPx, measuredMaxPx).coerceIn(192, 1024)
        }
        val cachePrefix = if (blurredBackground) "blur" else "crisp"
        val cacheKey = imageUri?.let { "$cachePrefix:$it:$effectivePx:$artworkCacheRevision" }

        if (imageUri != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUri)
                    .diskCachePolicy(if (context.getSharedPreferences("beatlyd_images", android.content.Context.MODE_PRIVATE).getBoolean("cache", true)) coil.request.CachePolicy.ENABLED else coil.request.CachePolicy.DISABLED)
                    .size(Size(effectivePx, effectivePx))
                    .precision(Precision.EXACT)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .apply { if (blurredBackground) transformations(ArtworkBackgroundBlur) }
                    .crossfade(if (context.getSharedPreferences("player_settings", android.content.Context.MODE_PRIVATE).getBoolean("performance_mode", false)) 0 else 220)
                    .allowHardware(onPalette == null)
                    .build(),
                contentDescription = "Carátula del álbum",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { if (!albumArtworkUri.isNullOrBlank() && !audioUri.isNullOrBlank() && !albumSourceFailed) albumSourceFailed = true },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = placeholderIcon,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.42f),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }

    if (onPalette != null && imageUri != null) {
        LaunchedEffect(imageUri) {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(imageUri)
                        .size(Size(128, 128))
                        .precision(Precision.EXACT)
                        .memoryCacheKey("palette:$imageUri")
                        .allowHardware(false)
                        .build()
                    (context.imageLoader.execute(req) as? SuccessResult)?.drawable?.let { d -> (d as? BitmapDrawable)?.bitmap }
                }.getOrNull()
            }
            if (bitmap != null) {
                val palette = withContext(Dispatchers.Default) { runCatching { Palette.from(bitmap).generate() }.getOrNull() }
                val rgb = palette?.vibrantSwatch?.rgb ?: palette?.mutedSwatch?.rgb ?: palette?.dominantSwatch?.rgb
                if (rgb != null) onPalette(Color(rgb))
            }
        }
    }
}
