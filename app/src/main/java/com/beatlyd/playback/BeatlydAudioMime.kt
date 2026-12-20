package com.beatlyd.playback

import android.net.Uri
import java.util.Locale

/** Resolve container MIME types even for providers whose content URI has no filename. */
internal fun beatlydAudioMime(declared: String?, source: String?): String? {
    val extension = source?.let { Uri.parse(it).lastPathSegment }
        ?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
    val byExtension = when (extension) {
        "flac" -> "audio/flac"
        "m4a", "m4b", "mp4", "alac" -> "audio/mp4"
        "aac", "adts" -> "audio/aac"
        "mp3", "mp2", "mpeg" -> "audio/mpeg"
        "ogg", "oga" -> "audio/ogg"
        "opus" -> "audio/opus"
        "wav", "wave" -> "audio/wav"
        "aif", "aiff", "aifc" -> "audio/aiff"
        "wma", "asf" -> "audio/x-ms-wma"
        "ape" -> "audio/x-ape"
        "mka", "mkv" -> "audio/x-matroska"
        "ac3" -> "audio/ac3"
        "eac3", "ec3" -> "audio/eac3"
        "ac4", "eac4" -> "audio/ac4"
        "raw", "pcm" -> RAW_PCM_MIME
        "amr" -> "audio/amr"
        "dsf", "dff" -> "audio/dsd"
        else -> null
    }
    val type = declared?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
    return when (type) {
        null, "", "application/octet-stream", "audio/*", "audio/x-unknown" -> byExtension
        RAW_PCM_MIME, "audio/raw", "audio/pcm", "audio/x-raw" -> RAW_PCM_MIME
        "audio/x-eac3", "audio/ec3" -> "audio/eac3"
        "audio/x-ac4" -> "audio/ac4"
        "audio/x-flac" -> "audio/flac"
        "audio/x-m4a", "audio/m4a", "audio/alac" -> "audio/mp4"
        "audio/x-wav", "audio/wave", "audio/vnd.wave" -> "audio/wav"
        "audio/x-aiff" -> "audio/aiff"
        else -> if (type.startsWith("audio/") || type == "video/mp4") byExtension ?: type else byExtension
    }
}

/** RAW has no standard header. Recognize framed audio before treating it as PCM. */
internal fun detectAudioMime(
    resolver: android.content.ContentResolver, uri: Uri, name: String, declared: String?,
): String? {
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (extension !in setOf("raw", "pcm", "eac4", "ac4")) return beatlydAudioMime(declared, name)
    val prefix = runCatching {
        resolver.openInputStream(uri)?.use { input ->
            val bytes = ByteArray(12)
            val count = input.read(bytes)
            if (count > 0) bytes.copyOf(count) else ByteArray(0)
        }
    }.getOrNull() ?: ByteArray(0)
    fun starts(value: String) = prefix.size >= value.length &&
        value.indices.all { prefix[it].toInt() and 255 == value[it].code }
    val first = prefix.getOrNull(0)?.toInt()?.and(255)
    val second = prefix.getOrNull(1)?.toInt()?.and(255)
    return when {
        starts("RIFF") && prefix.size >= 12 -> "audio/wav"
        starts("fLaC") -> "audio/flac"
        starts("ID3") -> "audio/mpeg"
        first == 0x0b && second == 0x77 -> "audio/eac3"
        first == 0xac && (second == 0x40 || second == 0x41) -> "audio/ac4"
        first == 0xff && second != null && (second and 0xf6) == 0xf0 -> "audio/aac"
        extension == "ac4" || extension == "eac4" -> "audio/ac4"
        else -> RAW_PCM_MIME
    }
}
