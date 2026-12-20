package com.beatlyd.data.local

import java.text.Normalizer
import java.util.Locale

/** Parses common tag conventions while preserving names such as "Earth, Wind & Fire". */
object ArtistCreditParser {
    private val explicitSeparators = Regex(
        "\\s*(?:;|/|\\u0000|\\s*&\\s*|\\s+-\\s+|\\s+feat(?:uring)?\\.?\\s+|\\s+ft\\.?\\s+|\\s+with\\s+|\\s+w/\\s*|\\s+con\\s+|\\s+and\\s+|\\s+y\\s+|\\s+e\\s+|\\s+vs\\.?\\s+|\\s+x\\s+|\\s*\\+\\s*)\\s*",
        RegexOption.IGNORE_CASE,
    )
    @Volatile private var multipleArtistsEnabled = true
    @Volatile private var customSeparatorPattern: Regex? = null
    private val commaNameExceptions = setOf(
        "earth, wind & fire", "crosby, stills & nash", "crosby, stills, nash & young",
        "emerson, lake & palmer", "peter, paul & mary", "tyler, the creator",
        "of monsters and men",
    )

    fun parse(credit: String?): List<String> {
        if (credit.isNullOrBlank()) return emptyList()
        val cleaned = Normalizer.normalize(MetadataTextNormalizer.clean(credit) ?: credit.trim(), Normalizer.Form.NFC)
        if (!multipleArtistsEnabled) return listOf(cleaned)
        if (cleaned.lowercase(Locale.ROOT) in commaNameExceptions) return listOf(cleaned)

        // Protect known comma-containing artist names inside compound credits (e.g. "Tyler, The Creator feat. Pharrell").
        var protectedCredit = cleaned
        val placeholders = LinkedHashMap<String, String>()
        commaNameExceptions.forEachIndexed { idx, exception ->
            val regex = Regex(Regex.escape(exception), RegexOption.IGNORE_CASE)
            val match = regex.find(protectedCredit)
            if (match != null) {
                val token = "__ARTIST_EXC_${idx}__"
                placeholders[token] = match.value
                protectedCredit = protectedCredit.replaceRange(match.range, token)
            }
        }

        val chunks = customSeparatorPattern?.split(protectedCredit) ?: listOf(protectedCredit)
        return chunks.flatMap(explicitSeparators::split)
            .flatMap { chunk -> splitCommaCredit(chunk) }
            .map { part ->
                var restored = part.trim()
                placeholders.forEach { (token, original) ->
                    restored = restored.replace(token, original)
                }
                restored.trim()
            }
            .filter(String::isNotEmpty)
            .distinctBy { normalize(it) }
    }

    fun configure(enabled: Boolean, separators: Set<String>) {
        multipleArtistsEnabled = enabled
        customSeparatorPattern = separators.asSequence().map(String::trim).filter(String::isNotEmpty)
            .sortedByDescending(String::length).map { token ->
                if (token.any(Char::isLetter)) "\\s+${Regex.escape(token).replace("\\ ", "\\s+")}\\s+" else Regex.escape(token)
            }.take(20).toList()
            .takeIf { it.isNotEmpty() }?.joinToString("|")?.let { Regex(it, RegexOption.IGNORE_CASE) }
    }

    private fun splitCommaCredit(chunk: String): List<String> {
        if (!chunk.contains(',')) return listOf(chunk)
        return chunk.split(',').map(String::trim).filter(String::isNotEmpty)
    }

    fun normalize(name: String): String = MetadataTextNormalizer.searchKey(name).ifBlank {
        name.trim().lowercase(Locale.ROOT).takeIf(String::isNotEmpty)?.let { "~$it" }.orEmpty()
    }
}
