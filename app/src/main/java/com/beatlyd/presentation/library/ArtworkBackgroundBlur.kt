package com.beatlyd.presentation.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import coil.size.Size
import coil.transform.Transformation

/** Small cached background bitmap, blurred once on the image loader's worker thread. */
internal object ArtworkBackgroundBlur : Transformation {
    override val cacheKey: String = "beatlyd-background-blur-v1"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val width = 96
        val height = 96
        val small = Bitmap.createScaledBitmap(input, width, height, true)
        var pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        repeat(3) {
            val horizontal = IntArray(pixels.size)
            val output = IntArray(pixels.size)
            fun pass(src: IntArray, dst: IntArray, vertical: Boolean) {
                val radius = 6
                for (y in 0 until height) for (x in 0 until width) {
                    var r = 0; var g = 0; var b = 0
                    for (d in -radius..radius) {
                        val xx = if (vertical) x else (x + d).coerceIn(0, width - 1)
                        val yy = if (vertical) (y + d).coerceIn(0, height - 1) else y
                        val c = src[yy * width + xx]
                        r += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255
                    }
                    val n = radius * 2 + 1
                    dst[y * width + x] = (255 shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
                }
            }
            pass(pixels, horizontal, false)
            pass(horizontal, output, true)
            pixels = output
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
