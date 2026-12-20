package com.beatlyd.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

/** Optional AAC copies for receivers that cannot decode the original audio format. */
@androidx.media3.common.util.UnstableApi
internal object CastAudioPreparation {
    private val locks = java.util.concurrent.ConcurrentHashMap<String, Mutex>()

    private fun destination(context: Context, source: Uri): File {
        val dir = File(context.cacheDir, "cast-audio").apply { mkdirs() }
        val key = UUID.nameUUIDFromBytes(source.toString().toByteArray()).toString()
        return File(dir, "$key.m4a")
    }

    private fun rawDestination(context: Context, source: Uri): File {
        val format = RawPcmFormat.read(context)
        val base = destination(context, source)
        return File(base.parentFile, "${base.nameWithoutExtension}-${format.rate}-${format.channels}-${format.bits}.wav")
    }

    private fun decodedDestination(context: Context, source: Uri): File {
        val base = destination(context, source)
        return File(base.parentFile, "${base.nameWithoutExtension}-decoded.wav")
    }

    fun cached(context: Context, source: Uri): Uri? {
        if (source.scheme != "content" && source.scheme != "file") return null
        return listOf(rawDestination(context, source), destination(context, source), decodedDestination(context, source))
            .firstOrNull { it.isFile && it.length() > 44L }?.let(Uri::fromFile)
    }

    private fun prepareRaw(context: Context, source: Uri): Boolean {
        val output = rawDestination(context, source)
        val temporary = File(output.parentFile, output.name + ".partial")
        return try {
            val format = RawPcmFormat.read(context)
            val input = context.contentResolver.openInputStream(source) ?: return false
            input.use { stream ->
                temporary.outputStream().buffered().use { out ->
                    out.write(format.wavHeader(0))
                    stream.copyTo(out)
                }
            }
            val size = temporary.length() - 44L
            if (size < 0 || size > 0xffff_ffdbL) { temporary.delete(); return false }
            java.io.RandomAccessFile(temporary, "rw").use { it.write(format.wavHeader(size)) }
            if (output.exists()) output.delete()
            temporary.renameTo(output)
        } catch (_: Exception) {
            temporary.delete()
            false
        }
    }

    fun needsConversion(item: MediaItem): Boolean {
        val source = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri ?: return false
        if (source.scheme != "content" && source.scheme != "file") return false
        val mime = beatlydAudioMime(item.localConfiguration?.mimeType, source.toString())
        // MP4 can contain ALAC as well as AAC. Export it to an AAC copy too.
        return mime != "audio/mpeg" && mime != "audio/aac"
    }

    @Volatile var currentItem: MediaItem? = null

    suspend fun prepareCurrent(context: Context): Boolean {
        val item = currentItem ?: return true
        return withContext(Dispatchers.IO) { prepare(context, item) }
    }

    suspend fun prepare(context: Context, item: MediaItem): Boolean {
        val key = (item.localConfiguration?.uri ?: item.requestMetadata.mediaUri)?.toString() ?: return false
        return locks.getOrPut(key) { Mutex() }.withLock {
        if (!needsConversion(item)) return@withLock true
        val source = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri ?: return@withLock false
        if (cached(context, source) != null) return@withLock true
        if (item.localConfiguration?.mimeType == RAW_PCM_MIME) {
            return@withLock withContext(Dispatchers.IO) { prepareRaw(context, source) }
        }
        // MP4 is a container. Keep AAC tracks as-is and convert ALAC tracks.
        val isAac = runCatching {
            val extractor = android.media.MediaExtractor()
            try {
                extractor.setDataSource(context, source, null)
                (0 until extractor.trackCount).any { index ->
                    extractor.getTrackFormat(index).getString(android.media.MediaFormat.KEY_MIME)
                        ?.equals("audio/mp4a-latm", ignoreCase = true) == true
                }
            } finally { extractor.release() }
        }.getOrDefault(false)
        if (isAac) return@withLock true
        // Elementary AC4/EAC3 files may not be recognized by MediaExtractor.
        val prefix = withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(source)?.use { it.read() to it.read() } }.getOrNull()
        }
        if (prefix == (0xac to 0x40) || prefix == (0xac to 0x41) || prefix == (0x0b to 0x77)) {
            val pcm = decodedDestination(context, source)
            val partial = File(pcm.parentFile, pcm.nameWithoutExtension + ".partial.wav")
            val decoded = withContext(Dispatchers.IO) { decodeRawDolby(context, source, partial) }
            if (decoded && partial.renameTo(pcm)) return@withLock true
            partial.delete()
        }
        val output = destination(context, source)
        val temporary = File(output.parentFile, output.nameWithoutExtension + ".partial.m4a")
        temporary.delete()
        if (exportAac(context, source, temporary) && temporary.length() > 0 && temporary.renameTo(output)) return@withLock true
        temporary.delete()
        val pcm = decodedDestination(context, source)
        val partial = File(pcm.parentFile, pcm.nameWithoutExtension + ".partial.wav")
        val decoded = withContext(Dispatchers.IO) { decodeCastPcm(context, source, partial) }
        if (!decoded || !partial.renameTo(pcm)) { partial.delete(); return@withLock false }
        // AAC is preferred by Cast receivers. WAV remains available if AAC export fails.
        if (exportAac(context, Uri.fromFile(pcm), temporary) && temporary.length() > 0) temporary.renameTo(output)
        temporary.delete()
        true
        }
    }

    private suspend fun exportAac(context: Context, source: Uri, temporary: File): Boolean {
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Boolean> { continuation ->
                val transformer = Transformer.Builder(context.applicationContext)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (continuation.isActive) continuation.resume(true)
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            if (continuation.isActive) continuation.resume(false)
                        }
                    }).build()
                continuation.invokeOnCancellation {
                    android.os.Handler(android.os.Looper.getMainLooper()).post { transformer.cancel() }
                }
                val input = EditedMediaItem.Builder(MediaItem.fromUri(source)).setRemoveVideo(true).build()
                runCatching { transformer.start(input, temporary.absolutePath) }.onFailure {
                    if (continuation.isActive) continuation.resume(false)
                }
            }
        }

    }
}
