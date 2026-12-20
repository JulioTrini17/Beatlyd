package com.beatlyd.presentation.library

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.beatlyd.domain.model.Song
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@androidx.media3.common.util.UnstableApi
object ShareCardExport {
    fun saveImage(context: Context, bitmap: Bitmap, name: String): Boolean {
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Beatlyd")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                } else {
                    val folder = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "Beatlyd").apply { mkdirs() }
                    put(MediaStore.Images.Media.DATA, File(folder, "$name.png").absolutePath)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            try {
                resolver.openOutputStream(uri)?.use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                    ?: error("No se pudo abrir la imagen")
                if (Build.VERSION.SDK_INT >= 29) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        }.getOrDefault(false)
    }

    suspend fun saveVideo(context: Context, bitmap: Bitmap, song: Song, startMs: Long, durationMs: Long, name: String): Boolean {
        val image = File.createTempFile("beatlyd-frame-", ".png", context.cacheDir)
        val video = File.createTempFile("beatlyd-video-", ".mp4", context.cacheDir)
        return try {
            withContext(Dispatchers.IO) {
                image.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                bitmap.recycle()
            }
            val exported = withContext(Dispatchers.Main) {
                suspendCancellableCoroutine<Boolean> { continuation ->
                    val picture = EditedMediaItem.Builder(MediaItem.Builder()
                        .setUri(Uri.fromFile(image)).setImageDurationMs(durationMs).build()).setFrameRate(24).build()
                    val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs)
                        .setEndPositionMs(startMs + durationMs).build()
                    val audio = EditedMediaItem.Builder(MediaItem.Builder().setUri(song.contentUri)
                        .setClippingConfiguration(clip).build()).build()
                    val composition = Composition.Builder(listOf(
                        EditedMediaItemSequence.withVideoFrom(listOf(picture)),
                        EditedMediaItemSequence.withAudioFrom(listOf(audio))
                    )).build()
                    val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (continuation.isActive) continuation.resume(true)
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            if (continuation.isActive) continuation.resume(false)
                        }
                    }).build()
                    continuation.invokeOnCancellation { transformer.cancel() }
                    video.delete()
                    runCatching { transformer.start(composition, video.absolutePath) }.onFailure {
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
            }
            if (!exported) false else withContext(Dispatchers.IO) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "$name.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= 29) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Beatlyd")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    } else {
                        val folder = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MOVIES), "Beatlyd").apply { mkdirs() }
                        put(MediaStore.Video.Media.DATA, File(folder, "$name.mp4").absolutePath)
                    }
                }
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
                try {
                    resolver.openOutputStream(uri)?.use { out -> video.inputStream().use { it.copyTo(out) } }
                        ?: error("No se pudo abrir el video")
                    if (Build.VERSION.SDK_INT >= 29) {
                        values.clear()
                        values.put(MediaStore.Video.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    }
                    true
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    false
                }
            }
        } catch (_: Exception) { false } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
            image.delete()
            video.delete()
        }
    }
}
