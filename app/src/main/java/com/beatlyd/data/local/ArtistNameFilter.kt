package com.beatlyd.data.local

/**
 * Prevents music genre tags, compilation placeholders, and empty tokens from being
 * indexed or displayed as artists in the Artists tab or search results.
 */
object ArtistNameFilter {
    private val NON_ARTIST_PLACEHOLDERS = setOf(
        "",
        "singenero",
        "unknowngenre",
        "genre",
        "genero",
        "variousartists",
        "variosartistas",
        "variosinterpretes",
        "va",
        "unknown",
        "desconocido",
        "sinartista",
        "noartist",
        "none",
        "null",
        "na",
    )

    private val PURE_GENRE_KEYS = setOf(
        "pop", "rock", "hiphop", "rap", "trap", "reggaeton", "regueton",
        "salsa", "cumbia", "bachata", "merengue", "banda", "norteno",
        "corridos", "corrido", "mariachi", "ranchera", "bolero", "balada",
        "jazz", "blues", "soul", "rb", "rnb", "funk", "disco",
        "electronic", "electronica", "edm", "house", "techno", "trance",
        "dubstep", "drumandbass", "dnb", "lofi", "ambient", "chillout",
        "synthwave", "synthpop", "newwave", "shoegaze", "emo",
        "metal", "heavymetal", "deathmetal", "blackmetal", "numetal",
        "punk", "poppunk", "grunge", "indie", "indierock", "indiepop",
        "alternative", "alternativo", "alternativerock", "hardrock", "softrock",
        "classicrock", "poprock", "latinpop", "latin", "latino", "urbano",
        "musicaurbana", "folk", "country", "reggae", "ska", "classical",
        "clasica", "musicaclasica", "instrumental", "acoustic", "acustico",
        "soundtrack", "bandasonora", "ost", "anime", "kpop", "jpop",
        "flamenco", "tango", "bossa", "bossanova", "gospel", "christian",
        "cristiana", "podcast", "audiobook", "audiolibro", "karaoke",
        "acapella", "dance", "club", "tropical", "regionalmexicano",
        "phonk", "drill", "afrobeats", "afrobeat", "dancehall", "grime",
        "swing", "opera", "newage", "vaporwave", "chill", "easy listening",
        "easylistening", "top40", "oldies", "retro", "bluesrock", "folkrock",
    )

    fun isNonArtistOrGenre(candidateName: String, songGenreDisplay: String? = null): Boolean {
        val cleaned = MetadataTextNormalizer.clean(candidateName)?.trim().orEmpty()
        if (cleaned.isEmpty()) return true
        val key = MetadataTextNormalizer.searchKey(cleaned)
        if (key in NON_ARTIST_PLACEHOLDERS) return true
        if (key in PURE_GENRE_KEYS) return true

        if (!songGenreDisplay.isNullOrBlank()) {
            val songGenres = GenreCreditParser.parse(songGenreDisplay)
                .map(MetadataTextNormalizer::searchKey)
                .filter(String::isNotBlank)
            if (key in songGenres) return true
        }
        return false
    }

    /** Used during DB cleanup when only the persisted artist name and all song genres are known. */
    fun isKnownGenreOrPlaceholder(candidateName: String): Boolean {
        val key = MetadataTextNormalizer.searchKey(candidateName)
        return key in NON_ARTIST_PLACEHOLDERS || key in PURE_GENRE_KEYS
    }
}
