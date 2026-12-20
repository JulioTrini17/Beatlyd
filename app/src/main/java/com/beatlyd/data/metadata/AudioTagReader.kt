package com.beatlyd.data.metadata

import android.content.Context
import android.net.Uri
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArtworkDetails(val width: Int, val height: Int, val mime: String, val bytes: Int)
data class LocalTagDetails(val tags: ExtendedTags = ExtendedTags(), val artwork: ArtworkDetails? = null, val advisory: String? = null)

object AudioTagReader {
    suspend fun read(context: Context, rawUri: String, fileName: String, includeArtwork: Boolean = true): LocalTagDetails = withContext(Dispatchers.IO) {
        val uri = Uri.parse(rawUri)
        val ext = fileName.substringAfterLast('.', "").lowercase().takeIf { it in setOf("mp3","flac","m4a","mp4","ogg","opus","wav","aiff","aif","wma") }
            ?: return@withContext LocalTagDetails()
        val direct = runCatching {
            val path = if (uri.scheme == "file") uri.path else context.contentResolver.query(
                uri, arrayOf(android.provider.MediaStore.MediaColumns.DATA), null, null, null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
            path?.let(::File)?.takeIf { it.isFile && it.canRead() && it.extension.equals(ext, true) }
        }.getOrNull()
        val temp = if (direct == null) File.createTempFile("read-tags-", ".$ext", context.cacheDir) else null
        try {
            if (temp != null) {
                context.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                    ?: return@withContext LocalTagDetails()
            }
            val tag = AudioFileIO.read(direct ?: requireNotNull(temp)).tag ?: return@withContext LocalTagDetails()
            fun value(key: FieldKey) = runCatching { tag.getFirst(key).takeIf(String::isNotBlank) }.getOrNull()
            val art = if (!includeArtwork) null else runCatching {
                val image = tag.firstArtwork ?: return@runCatching null
                val bytes = image.binaryData ?: return@runCatching null
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                ArtworkDetails(bounds.outWidth, bounds.outHeight, bounds.outMimeType ?: image.mimeType.orEmpty(), bytes.size)
            }.getOrNull()
            LocalTagDetails(ExtendedTags(value(FieldKey.COPYRIGHT), value(FieldKey.ISRC), value(FieldKey.RECORD_LABEL),
                value(FieldKey.BARCODE), value(FieldKey.YEAR)?.take(4)?.toIntOrNull()), art)
        } catch (_: Exception) { LocalTagDetails() } finally { temp?.delete() }
    }
}
