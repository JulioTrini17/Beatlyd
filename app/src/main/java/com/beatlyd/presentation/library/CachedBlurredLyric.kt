package com.beatlyd.presentation.library

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Blur inactive glyphs once on a software canvas and reuse them while scrolling. */
private object LyricBitmapCache {
    val images = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
}

private fun renderBlurredLyric(
    text: String, width: Int, paddingX: Int, paddingY: Int, fontPx: Float,
    lineHeightPx: Float, radius: Float, align: TextAlign, family: FontFamily?, weight: Int,
): Bitmap {
    val base = when (family) {
        FontFamily.Serif -> Typeface.SERIF
        FontFamily.Monospace -> Typeface.MONOSPACE
        else -> Typeface.DEFAULT
    }
    val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = fontPx
        color = Color.WHITE
        typeface = if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(base, weight, false)
            else Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
        maskFilter = BlurMaskFilter(radius.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val alignment = when (align) {
        TextAlign.Center -> Layout.Alignment.ALIGN_CENTER
        TextAlign.End, TextAlign.Right -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }
    val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, (width - 2 * paddingX).coerceAtLeast(1))
        .setAlignment(alignment).setIncludePad(false)
        .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE)
    if (lineHeightPx > 0f) {
        val metrics = paint.fontMetricsInt
        builder.setLineSpacing((lineHeightPx - (metrics.descent - metrics.ascent)).coerceAtLeast(0f), 1f)
    }
    val layout = builder.build()
    return Bitmap.createBitmap(width.coerceAtLeast(1), (layout.height + 2 * paddingY).coerceAtLeast(1), Bitmap.Config.ARGB_8888).also {
        val canvas = Canvas(it)
        canvas.translate(paddingX.toFloat(), paddingY.toFloat())
        layout.draw(canvas)
    }
}

@Composable
internal fun CachedBlurredLyric(
    text: String, style: TextStyle, color: androidx.compose.ui.graphics.Color,
    align: TextAlign, radiusDp: Float, alpha: Float, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val px = if (style.fontSize.isSpecified) with(density) { style.fontSize.toPx() } else with(density) { 26.dp.toPx() }
        val linePx = if (style.lineHeight.isSpecified) with(density) { style.lineHeight.toPx() } else 0f
        val padX = with(density) { 16.dp.roundToPx() }
        val padY = with(density) { 12.dp.roundToPx() }
        val radius = with(density) { radiusDp.dp.toPx() }.coerceAtMost(padY * .7f)
        val key = listOf(text, width, padX, padY, px, linePx, radius, align, style.fontFamily, style.fontWeight).joinToString("|")
        val bitmap by produceState<Bitmap?>(null, key) {
            value = synchronized(LyricBitmapCache.images) { LyricBitmapCache.images.get(key) }
            if (value == null) {
                value = withContext(Dispatchers.Default) {
                    runCatching {
                        renderBlurredLyric(text, width, padX, padY, px, linePx, radius, align,
                            style.fontFamily, style.fontWeight?.weight ?: 400).also {
                            synchronized(LyricBitmapCache.images) { LyricBitmapCache.images.put(key, it) }
                        }
                    }.getOrNull()
                }
            }
        }
        val image = bitmap
        if (image != null) {
            Image(image.asImageBitmap(), contentDescription = text,
                modifier = Modifier.fillMaxWidth().height(with(density) { image.height.toDp() }),
                contentScale = ContentScale.FillBounds, colorFilter = ColorFilter.tint(color), alpha = alpha)
        } else {
            Text(text, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                style = style, color = color.copy(alpha = alpha), textAlign = align)
        }
    }
}
