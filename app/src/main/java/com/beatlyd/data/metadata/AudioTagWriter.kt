package com.beatlyd.data.metadata

import android.content.Context
import android.net.Uri
import com.beatlyd.domain.model.Song
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.images.StandardArtwork

data class AudioTagEdit(
    val title: String, val artist: String, val album: String, val albumArtist: String,
    val composer: String, val genre: String, val year: Int?, val track: Int?, val disc: Int?,
    val changeArtwork: Boolean = false, val artworkUri: String? = null,
    val trackTotal: Int? = null, val discTotal: Int? = null,
)

data class ExtendedTags(
    val copyright: String? = null, val isrc: String? = null, val label: String? = null,
    val upc: String? = null, val year: Int? = null,
)

class AudioTagWriter(private val context: Context) {
    suspend fun write(song: Song, edit: AudioTagEdit?, extra: ExtendedTags? = null, fillMissing: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val source = Uri.parse(song.contentUri)
            val extension = when (resolver.getType(source)?.substringBefore(';')?.lowercase()) {
                "audio/mpeg", "audio/mp3" -> "mp3"
                "audio/flac", "audio/x-flac" -> "flac"
                "audio/mp4", "audio/x-m4a", "audio/aac" -> "m4a"
                "audio/ogg", "audio/vorbis" -> "ogg"
                "audio/opus" -> "opus"
                "audio/wav", "audio/x-wav" -> "wav"
                else -> song.contentUri.substringBefore('?').substringAfterLast('.', "").lowercase()
            }
            require(extension in setOf("mp3", "flac", "m4a", "mp4", "ogg", "opus", "wav", "aiff", "aif", "wma")) {
                "Formato de etiquetas no compatible"
            }
            val dir = File(context.cacheDir, "tag-edit").apply { mkdirs() }
            val recovery = File(context.filesDir, "tag-recovery").apply { mkdirs() }
            val backup = File.createTempFile("original-", ".$extension", recovery)
            var keepBackup = false
            val staged = File.createTempFile("edited-", ".$extension", dir)
            try {
                resolver.openInputStream(source)?.use { input -> backup.outputStream().use { input.copyTo(it) } }
                    ?: error("No se pudo leer el archivo")
                require(backup.length() > 0)
                backup.copyTo(staged, overwrite = true)
                val audio = AudioFileIO.read(staged)
                val tag = audio.tag ?: audio.createDefaultTag()
                audio.tag = tag
                fun field(key: FieldKey, value: String?) {
                    // Some containers/providers do not implement every ID3/Vorbis/MP4 field.
                    // Keep writing supported fields and leave unsupported metadata in Beatlyd's
                    // library record instead of aborting the entire file update.
                    runCatching {
                        if (value.isNullOrBlank()) tag.deleteField(key) else tag.setField(key, value)
                    }
                }
                if (edit != null) {
                    field(FieldKey.TITLE, edit.title)
                    field(FieldKey.ARTIST, edit.artist)
                    field(FieldKey.ALBUM, edit.album)
                    field(FieldKey.ALBUM_ARTIST, edit.albumArtist)
                    field(FieldKey.COMPOSER, edit.composer)
                    field(FieldKey.GENRE, edit.genre)
                    field(FieldKey.YEAR, edit.year?.toString())
                    field(FieldKey.TRACK, edit.track?.toString())
                    field(FieldKey.DISC_NO, edit.disc?.toString())
                    edit.trackTotal?.takeIf { it > 0 }?.let { runCatching { tag.setField(FieldKey.TRACK_TOTAL, it.toString()) } }
                    edit.discTotal?.takeIf { it > 0 }?.let { runCatching { tag.setField(FieldKey.DISC_TOTAL, it.toString()) } }
                    if (edit.changeArtwork) {
                        runCatching {
                            tag.deleteArtworkField()
                            edit.artworkUri?.let { raw ->
                                val bytes = resolver.openInputStream(Uri.parse(raw))?.use { it.readBytes() }
                                    ?: error("No se pudo leer la portada")
                                require(bytes.size <= 8 * 1024 * 1024 && bytes.isNotEmpty())
                                val mime = if (bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) "image/png" else "image/jpeg"
                                val artwork = StandardArtwork().apply { binaryData = bytes; mimeType = mime; description = "Front cover"; pictureType = 3 }
                                tag.setField(artwork)
                            }
                        }
                    }
                }
                if (extra != null) {
                    fun fill(key: FieldKey, value: String?) {
                        if (!value.isNullOrBlank() && (!fillMissing || runCatching { tag.getFirst(key) }.getOrNull().isNullOrBlank())) {
                            runCatching { tag.setField(key, value) }
                        }
                    }
                    fill(FieldKey.YEAR, extra.year?.toString())
                    fill(FieldKey.COPYRIGHT, extra.copyright)
                    fill(FieldKey.ISRC, extra.isrc)
                    fill(FieldKey.RECORD_LABEL, extra.label)
                    fill(FieldKey.BARCODE, extra.upc)
                }
                AudioFileIO.write(audio)
                AudioFileIO.read(staged)
                try {
                    val written = resolver.openOutputStream(source, "wt")?.use { output -> staged.inputStream().use { it.copyTo(output) } }
                        ?: error("No se pudo escribir el archivo")
                    check(written == staged.length()) { "Escritura incompleta" }
                } catch (failure: Exception) {
                    val restored = runCatching {
                        val bytes = resolver.openOutputStream(source, "wt")?.use { output -> backup.inputStream().use { it.copyTo(output) } }
                        bytes == backup.length()
                    }.getOrDefault(false)
                    keepBackup = !restored
                    throw failure
                }
                if (source.authority == "media") runCatching {
                    val path = resolver.query(source, arrayOf(android.provider.MediaStore.MediaColumns.DATA), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                    if (!path.isNullOrBlank()) android.media.MediaScannerConnection.scanFile(context, arrayOf(path), null, null)
                }
                Unit
            } finally {
                staged.delete()
                if (!keepBackup) backup.delete()
            }
        }
    }
}
