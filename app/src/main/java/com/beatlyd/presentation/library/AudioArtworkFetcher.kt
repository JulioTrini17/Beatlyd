package com.beatlyd.presentation.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse

/**
 * Custom Coil [Fetcher] for audio content URIs and MediaStore album art URIs.
 *
 * Ensures crisp decoding at the target container pixel size (using [BitmapFactory.Options.inSampleSize]
 * on embedded ID3/FLAC artwork and Android Q+ [ContentResolver.loadThumbnail]) instead of
 * upscaling tiny cached MediaStore thumbnails or failing on SAF document audio URIs.
 */
class AudioArtworkFetcher(
    private val uri: Uri,
    private val options: Options,
    private val appContext: Context,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val targetW = options.size.width.pxOrElse { 512 }.coerceIn(64, 1024)
        val targetH = options.size.height.pxOrElse { 512 }.coerceIn(64, 1024)

        val bitmap: Bitmap? = if (isAlbumArtUri(uri)) {
            decodeAlbumArtUri(targetW, targetH)
        } else {
            decodeEmbeddedAudioArtwork(targetW, targetH)
        }

        return bitmap?.let { bmp ->
            DrawableResult(
                drawable = BitmapDrawable(appContext.resources, bmp),
                isSampled = true,
                dataSource = DataSource.DISK,
            )
        }
    }

    private fun decodeAlbumArtUri(targetW: Int, targetH: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                appContext.contentResolver.loadThumbnail(uri, android.util.Size(targetW, targetH), null)
            }.getOrNull()?.let { return it }
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetW, targetH)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun decodeEmbeddedAudioArtwork(targetW: Int, targetH: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        val bytes = try {
            retriever.setDataSource(appContext, uri)
            retriever.embeddedPicture
        } catch (_: RuntimeException) {
            null
        } finally {
            runCatching { retriever.release() }
        } ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetW, targetH)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    class Factory(context: Context) : Fetcher.Factory<Uri> {
        private val appContext = context.applicationContext

        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (data.scheme != "content") return null
            if (isAlbumArtUri(data)) return AudioArtworkFetcher(data, options, appContext)
            if (isAudioContentUri(data, appContext)) return AudioArtworkFetcher(data, options, appContext)
            return null
        }

        private fun isAudioContentUri(uri: Uri, context: Context): Boolean {
            val path = uri.path.orEmpty()
            if (uri.authority == "media" && path.contains("/audio/media/")) return true
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            return mime?.startsWith("audio/", ignoreCase = true) == true
        }
    }

    private companion object {
        fun isAlbumArtUri(uri: Uri): Boolean =
            uri.authority == "media" && uri.path.orEmpty().contains("/audio/albumart/")
    }
}
