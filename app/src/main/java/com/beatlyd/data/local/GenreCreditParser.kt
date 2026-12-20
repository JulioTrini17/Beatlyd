package com.beatlyd.data.local

import java.text.Normalizer
import java.util.Locale

/** Splits multi-genre tags into searchable, consistently stored labels. */
object GenreCreditParser {
    @Volatile private var multipleGenresEnabled = true
    @Volatile private var customSeparators: Regex? = null

    fun configure(enabled: Boolean, separators: Set<String>) {
        multipleGenresEnabled = enabled
        val patterns = separators.asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .sortedByDescending(String::length)
            .take(20)
            .map { token -> if (token.any(Char::isLetter)) "\\s+${Regex.escape(token).replace("\\ ", "\\s+")}\\s+" else Regex.escape(token) }
            .toList()
        customSeparators = patterns.takeIf { it.isNotEmpty() }?.joinToString("|")?.let(::Regex)
    }

    fun parse(value: String?): List<String> {
        val cleaned = Normalizer.normalize(MetadataTextNormalizer.clean(value).orEmpty(), Normalizer.Form.NFC)
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        if (!multipleGenresEnabled) return listOf(cleaned)
        val chunks = customSeparators?.split(cleaned) ?: listOf(cleaned)
        return chunks.flatMap { DEFAULT_SEPARATORS.split(it) }
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinctBy(MetadataTextNormalizer::searchKey)
    }

    /** Stored value stays byte-for-byte readable (after Unicode NFC); parsing is only for views. */
    fun normalize(value: String?): String = MetadataTextNormalizer.clean(value) ?: "Sin género"

    fun contains(value: String?, genre: String): Boolean = parse(value).any { MetadataTextNormalizer.searchKey(it) == MetadataTextNormalizer.searchKey(genre) }

    private val DEFAULT_SEPARATORS = Regex("\\s*(?:;|/|\\||,)\\s*")
}
