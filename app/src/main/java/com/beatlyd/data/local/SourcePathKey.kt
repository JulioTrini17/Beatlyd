package com.beatlyd.data.local

import java.util.Locale

object SourcePathKey {
    fun fromMediaStore(volume: String, relativePath: String?, displayName: String): String {
        val normalizedVolume = when (volume.lowercase(Locale.ROOT)) {
            "external_primary", "external" -> "primary"
            else -> volume
        }
        return normalize("$normalizedVolume/${relativePath.orEmpty()}/$displayName")
    }

    fun fromDocumentId(documentId: String): String = normalize(documentId.replace(':', '/'))

    private fun normalize(value: String): String = value
        .replace('\\', '/')
        .split('/')
        .filter(String::isNotBlank)
        .joinToString("/")
        .lowercase(Locale.ROOT)
}
