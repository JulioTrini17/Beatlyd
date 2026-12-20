package com.beatlyd.presentation.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Extracts the dynamic album palette on Dispatchers.Default/IO, cached per song
 * so scrolling and song changes never re-decode the artwork. Content colors are
 * validated with a WCAG contrast ratio of at least 4.5:1.
 */
object DynamicAlbumColorExtractor {

    private const val MAX_CACHE = 96
    private val cache = ConcurrentHashMap<String, AlbumPalette>()

    suspend fun extract(
        context: Context,
        cacheKey: String,
        sourceUri: String?,
        artworkUri: String?,
    ): AlbumPalette {
        cache[cacheKey]?.let { return it }
        val appContext = context.applicationContext
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val loader = appContext.imageLoader
                val request = ImageRequest.Builder(appContext)
                    .data(artworkUri?.takeIf(String::isNotBlank) ?: sourceUri?.let(Uri::parse))
                    .size(Size(128, 128))
                    .precision(Precision.EXACT)
                    .memoryCacheKey("palette:$cacheKey")
                    .allowHardware(false)
                    .build()
                (loader.execute(request) as? SuccessResult)
                    ?.drawable?.let { it as? BitmapDrawable }?.bitmap
            }.getOrNull()
        }
        val palette = extractPalette(bitmap) ?: run {
            cache[cacheKey] = AlbumPalette.Fallback
            return AlbumPalette.Fallback
        }
        val swatches = palette.swatches
        val colorfulSwatches = swatches.filter { it.hsl[1] >= 0.20f && it.hsl[2] in 0.10f..0.92f }
        val rankedSwatches = (colorfulSwatches.ifEmpty { swatches }).sortedByDescending { swatch ->
            val hsl = swatch.hsl
            val vividness = hsl[1].coerceIn(0f, 1f)
            val midLightness = (1f - kotlin.math.abs(hsl[2] - 0.50f) * 1.35f).coerceIn(0f, 1f)
            val population = kotlin.math.ln1p(swatch.population.toFloat()) / 12f
            vividness * 0.52f + midLightness * 0.28f + population * 0.20f
        }
        val vibrant = rankedSwatches.firstOrNull() ?: palette.vibrantSwatch ?: palette.dominantSwatch
        val vibrantAccent = vibrant?.let { Color(it.rgb) } ?: AlbumPalette.Fallback.vibrantAccent
        val secondSwatch = rankedSwatches.firstOrNull { candidate ->
            val firstHue = vibrant?.hsl?.get(0) ?: 0f
            val hueDelta = kotlin.math.abs(candidate.hsl[0] - firstHue).let { minOf(it, 360f - it) }
            hueDelta >= 24f && candidate.rgb != vibrant?.rgb
        } ?: rankedSwatches.firstOrNull { it.rgb != vibrant?.rgb }
        val supportingAccent = secondSwatch?.let { Color(it.rgb) } ?:
            palette.lightMutedSwatch?.let { Color(it.rgb) } ?: AlbumPalette.Fallback.supportingAccent
        val dominant = (palette.dominantSwatch ?: vibrant)?.let { Color(it.rgb) }
            ?: AlbumPalette.Fallback.dominantDark
        val warmSurface = darken(supportingAccent, 0.58f)
        val dominantDark = darken(dominant, 0.42f)
        val onSurface = if (contrastRatio(dominantDark, Color.White) >= 4.5f) Color.White else Color(0xFF101014)

        val result = AlbumPalette(
            dominantDark = dominantDark,
            vibrantAccent = vibrantAccent,
            warmSurface = warmSurface,
            onSurfaceContent = onSurface,
            supportingAccent = supportingAccent,
        )
        trimCache(cacheKey, result)
        return result
    }

    private suspend fun extractPalette(bitmap: Bitmap?): Palette? {
        if (bitmap == null) return null
        return withContext(Dispatchers.Default) {
            runCatching {
                Palette.from(bitmap)
                    .maximumColorCount(64)
                    .resizeBitmapArea(48_000)
                    .clearFilters()
                    .generate()
            }.getOrNull()
        }
    }

    private fun trimCache(key: String, value: AlbumPalette) {
        if (cache.size >= MAX_CACHE) {
            cache.keys.take(MAX_CACHE / 4).forEach { cache.remove(it) }
        }
        cache[key] = value
    }

    /** WCAG 2.x relative luminance contrast ratio between two colors. */
    fun contrastRatio(a: Color, b: Color): Float {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return ((lighter + 0.05f) / (darker + 0.05f)).coerceAtLeast(0.001f)
    }

    private fun relativeLuminance(color: Color): Float {
        fun channel(v: Float): Float = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return 0.2126f * channel(color.red) + 0.7152f * channel(color.green) + 0.0722f * channel(color.blue)
    }

    fun darken(color: Color, factor: Float): Color = Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
}

/**
 * Remembers the album palette for the current song and smoothly animates every
 * color channel (tween 600ms) so song changes never flash.
 */
@Composable
fun rememberAnimatedAlbumPalette(
    sourceUri: String?,
    artworkUri: String?,
    cacheKey: String?,
): AlbumPalette {
    val context = LocalContext.current
    var target by remember { mutableStateOf(AlbumPalette.Fallback) }
    androidx.compose.runtime.LaunchedEffect(cacheKey) {
        if (cacheKey == null) {
            target = AlbumPalette.Fallback
        } else {
            target = DynamicAlbumColorExtractor.extract(context, cacheKey, sourceUri, artworkUri)
        }
    }
    val dominantDark by animateColorAsState(target.dominantDark, tween(600), label = "albumDominantDark")
    val vibrantAccent by animateColorAsState(target.vibrantAccent, tween(600), label = "albumVibrantAccent")
    val warmSurface by animateColorAsState(target.warmSurface, tween(600), label = "albumWarmSurface")
    val onSurfaceContent by animateColorAsState(target.onSurfaceContent, tween(600), label = "albumOnSurface")
    val supportingAccent by animateColorAsState(target.supportingAccent, tween(600), label = "albumSupportingAccent")
    return AlbumPalette(dominantDark, vibrantAccent, warmSurface, onSurfaceContent, supportingAccent)
}
