package com.beatlyd.data.metadata

import android.content.Context
import android.net.Uri
import android.text.Html
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class ArtistMetadata(
    val biography: String,
    val sourceUrl: String?,
    val imageFileUri: String?,
    val tags: List<String> = emptyList(),
    val similarArtists: List<String> = emptyList(),
    val origin: String? = null,
    val genre: String? = null,
    val activeYears: String? = null,
)
data class ArtistPhotoOption(val artistName: String, val imageUrl: String, val source: String = "Deezer")
data class SongMetadataSuggestion(
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val year: Int?,
    val releaseId: String?,
    val coverUrl: String? = null,
    val source: String = "MusicBrainz",
    val genre: String? = null,
)
private data class LastFmArtistData(val biography: String, val url: String?, val tags: List<String>, val similarArtists: List<String>)

/** Network access is opt-in and on demand; MusicBrainz requests are serialized to one per second. */
class OnlineMetadataClient(private val context: Context) {
    /** Only accepts an exact recording, artist and album match before filling file tags. */
    suspend fun verifiedExtendedTags(song: com.beatlyd.domain.model.Song): ExtendedTags? = withContext(Dispatchers.IO) {
        val album = song.albumTitle?.takeIf(String::isNotBlank) ?: return@withContext null
        val query = "track:" + '"' + song.title.replace("\"", "") + '"' + " artist:" + '"' + song.artistDisplay.replace("\"", "") + '"'
        val results = requestJson("https://api.deezer.com/search?q=" + Uri.encode(query) + "&limit=15", DEEZER_AGENT)?.optJSONArray("data")
        val match = (0 until (results?.length() ?: 0)).mapNotNull { results?.optJSONObject(it) }.firstOrNull {
            normalizeForMatching(it.optString("title")) == normalizeForMatching(song.title) &&
                normalizeForMatching(it.optJSONObject("artist")?.optString("name").orEmpty()) == normalizeForMatching(song.artistDisplay) &&
                normalizeForMatching(it.optJSONObject("album")?.optString("title").orEmpty()) == normalizeForMatching(album) &&
                (song.durationMs <= 0 || it.optLong("duration") <= 0 || kotlin.math.abs(it.optLong("duration") * 1000 - song.durationMs) <= 5000)
        }
        val trackId = match?.optLong("id")?.takeIf { it > 0 }
        val albumId = match?.optJSONObject("album")?.optLong("id")?.takeIf { it > 0 }
        val track = trackId?.let { requestJson("https://api.deezer.com/track/" + it, DEEZER_AGENT) }
        val release = albumId?.let { requestJson("https://api.deezer.com/album/" + it, DEEZER_AGENT) }
        fun clean(value: String?) = value?.takeIf { it.isNotBlank() && it != "null" }
        val mb = musicBrainzExtendedTags(song)
        val result = ExtendedTags(
            copyright = clean(track?.optString("copyright")),
            isrc = clean(track?.optString("isrc")) ?: mb?.isrc,
            label = clean(release?.optString("label")) ?: mb?.label,
            upc = clean(release?.optString("upc")) ?: mb?.upc,
            year = release?.optString("release_date")?.take(4)?.toIntOrNull() ?: mb?.year,
        )
        result.takeIf { it != ExtendedTags() }
    }

    private suspend fun musicBrainzExtendedTags(song: com.beatlyd.domain.model.Song): ExtendedTags? = withContext(Dispatchers.IO) {
        val album = song.albumTitle?.takeIf(String::isNotBlank) ?: return@withContext null
        val title = song.title
        val artist = song.artistDisplay
        if (artist.isBlank() || artist == "Artista desconocido") return@withContext null
        val query = "recording:" + '"' + title.replace("\"", "") + '"' + " AND artist:" + '"' + artist.replace("\"", "") + '"'
        waitForMusicBrainzSlot()
        val response = requestJson("https://musicbrainz.org/ws/2/recording/?query=${Uri.encode(query)}&fmt=json&limit=15", MUSICBRAINZ_AGENT)
            ?: return@withContext null
        val rows = response.optJSONArray("recordings") ?: return@withContext null
        val match = (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }.firstNotNullOfOrNull { row ->
            val credits = row.optJSONArray("artist-credit")
            val names = (0 until (credits?.length() ?: 0)).mapNotNull { credits?.optJSONObject(it)?.optString("name") }.joinToString(" ")
            val length = row.optLong("length", 0)
            if (normalizeForMatching(row.optString("title")) != normalizeForMatching(title) ||
                normalizeForMatching(names) != normalizeForMatching(artist) ||
                (length > 0 && song.durationMs > 0 && kotlin.math.abs(length - song.durationMs) > 5000)) return@firstNotNullOfOrNull null
            val releases = row.optJSONArray("releases")
            val release = (0 until (releases?.length() ?: 0)).mapNotNull { releases?.optJSONObject(it) }
                .firstOrNull { normalizeForMatching(it.optString("title")) == normalizeForMatching(album) }
            if (release == null) null else row.optString("id") to release.optString("id")
        } ?: return@withContext null
        if (match.first.isBlank() || match.second.isBlank()) return@withContext null
        waitForMusicBrainzSlot()
        val release = requestJson("https://musicbrainz.org/ws/2/release/${match.second}?inc=labels&fmt=json", MUSICBRAINZ_AGENT)
        waitForMusicBrainzSlot()
        val recording = requestJson("https://musicbrainz.org/ws/2/recording/${match.first}?inc=isrcs&fmt=json", MUSICBRAINZ_AGENT)
        val labels = release?.optJSONArray("label-info")
        val label = (0 until (labels?.length() ?: 0)).firstNotNullOfOrNull {
            labels?.optJSONObject(it)?.optJSONObject("label")?.optString("name")?.takeIf(String::isNotBlank)
        }
        ExtendedTags(isrc = recording?.optJSONArray("isrcs")?.optString(0)?.takeIf(String::isNotBlank),
            label = label, upc = release?.optString("barcode")?.takeIf { it.isNotBlank() && it != "null" },
            year = release?.optString("date")?.take(4)?.toIntOrNull())
    }

    suspend fun findSongMetadataOptions(title: String, artist: String, durationMs: Long): List<SongMetadataSuggestion> = withContext(Dispatchers.IO) {
        val deezer = requestJson("https://api.deezer.com/search?q=${Uri.encode("$title $artist")}&limit=15", DEEZER_AGENT)?.optJSONArray("data")
        val primary = (0 until (deezer?.length() ?: 0)).mapNotNull { i ->
            val row = deezer?.optJSONObject(i) ?: return@mapNotNull null
            val name = row.optString("title")
            val performer = row.optJSONObject("artist")?.optString("name").orEmpty()
            val album = row.optJSONObject("album")?.optString("title").orEmpty()
            if (name.isBlank() || performer.isBlank()) return@mapNotNull null
            SongMetadataSuggestion(name, performer, album, performer, null, null,
                row.optJSONObject("album")?.optString("cover_big")?.takeIf(String::isNotBlank), "Deezer")
        }.sortedByDescending { (if (normalizeForMatching(it.title) == normalizeForMatching(title)) 2 else 0) +
            (if (normalizeForMatching(it.artist) == normalizeForMatching(artist)) 1 else 0) }
        val audioRows = requestJson("https://www.theaudiodb.com/api/v1/json/123/searchtrack.php?s=${Uri.encode(artist)}&t=${Uri.encode(title)}", AUDIO_AGENT)?.optJSONArray("track")
        val audio = (0 until (audioRows?.length() ?: 0)).mapNotNull { i ->
            val row = audioRows?.optJSONObject(i) ?: return@mapNotNull null
            val name = row.optString("strTrack").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val performer = row.optString("strArtist").takeIf(String::isNotBlank) ?: return@mapNotNull null
            SongMetadataSuggestion(name, performer, row.optString("strAlbum"), performer,
                row.optString("intYearReleased").toIntOrNull(), null, row.optString("strTrackThumb").takeIf { it.startsWith("https://") },
                "TheAudioDB", row.optString("strGenre").takeIf(String::isNotBlank))
        }
        val mb = findMusicBrainzOptions(title, artist, durationMs)
        (primary + audio + mb).distinctBy { listOf(it.title, it.artist, it.album).joinToString("|") { value -> normalizeForMatching(value) } }
    }

    suspend fun findAlbumMetadataOptions(album: String, artist: String): List<SongMetadataSuggestion> = withContext(Dispatchers.IO) {
        val rows = requestJson("https://api.deezer.com/search/album?q=${Uri.encode("$album $artist")}&limit=15", DEEZER_AGENT)?.optJSONArray("data")
        val deezer = (0 until (rows?.length() ?: 0)).mapNotNull { i ->
            val row = rows?.optJSONObject(i) ?: return@mapNotNull null
            val title = row.optString("title").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val name = row.optJSONObject("artist")?.optString("name").orEmpty()
            SongMetadataSuggestion(title, name, title, name, null, null,
                row.optString("cover_big").takeIf { it.startsWith("https://") }, "Deezer")
        }
        waitForMusicBrainzSlot()
        val query = Uri.encode("releasegroup:$album AND artist:$artist")
        val groups = requestJson("https://musicbrainz.org/ws/2/release-group/?query=$query&fmt=json&limit=12", MUSICBRAINZ_AGENT)?.optJSONArray("release-groups")
        val mb = (0 until (groups?.length() ?: 0)).mapNotNull { i ->
            val row = groups?.optJSONObject(i) ?: return@mapNotNull null
            val title = row.optString("title").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val credit = row.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name")?.takeIf(String::isNotBlank) ?: artist
            val id = row.optString("id").takeIf(String::isNotBlank)
            SongMetadataSuggestion(title, credit, title, credit, row.optString("first-release-date").take(4).toIntOrNull(),
                null, id?.let { "https://coverartarchive.org/release-group/$it/front-500" }, "MusicBrainz")
        }
        (deezer + mb).distinctBy { normalizeForMatching(it.album) + "|" + normalizeForMatching(it.albumArtist) }
    }

    private suspend fun findMusicBrainzOptions(title: String, artist: String, durationMs: Long): List<SongMetadataSuggestion> = withContext(Dispatchers.IO) {
        val query = "recording:\"${title.replace("\"", "") }\" AND artist:\"${artist.replace("\"", "") }\""
        waitForMusicBrainzSlot()
        val json = requestJson("https://musicbrainz.org/ws/2/recording/?query=${Uri.encode(query)}&fmt=json&limit=20", MUSICBRAINZ_AGENT) ?: return@withContext emptyList()
        val rows = json.optJSONArray("recordings") ?: return@withContext emptyList()
        val normalizedTitle = normalizeForMatching(title)
        val normalizedArtist = normalizeForMatching(artist)
        val candidates = (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }
        val ranked = candidates.sortedByDescending { row ->
            val rowTitle = normalizeForMatching(row.optString("title"))
            val artistCredits = row.optJSONArray("artist-credit")
            val rowArtist = (0 until (artistCredits?.length() ?: 0)).mapNotNull { idx ->
                artistCredits?.optJSONObject(idx)?.optString("name")?.takeIf(String::isNotBlank)
                    ?: artistCredits?.optJSONObject(idx)?.optJSONObject("artist")?.optString("name")?.takeIf(String::isNotBlank)
            }.joinToString(" ")
            val length = row.optLong("length", 0L)
            (if (rowTitle == normalizedTitle) 8 else if (rowTitle.contains(normalizedTitle)) 4 else 0) +
                (if (normalizeForMatching(rowArtist).contains(normalizedArtist)) 5 else 0) +
                (if (durationMs > 0L && length > 0L && kotlin.math.abs(length - durationMs) < 8_000L) 2 else 0)
        }
        ranked.map { best ->
        val artistCredits = best.optJSONArray("artist-credit")
        val artistNames = (0 until (artistCredits?.length() ?: 0)).mapNotNull { idx ->
            artistCredits?.optJSONObject(idx)?.optString("name")?.takeIf(String::isNotBlank)
                ?: artistCredits?.optJSONObject(idx)?.optJSONObject("artist")?.optString("name")?.takeIf(String::isNotBlank)
        }
        val release = best.optJSONArray("releases")?.optJSONObject(0)
        val releaseCredits = release?.optJSONArray("artist-credit")
        val releaseArtist = (0 until (releaseCredits?.length() ?: 0)).mapNotNull { idx ->
            releaseCredits?.optJSONObject(idx)?.optString("name")?.takeIf(String::isNotBlank)
                ?: releaseCredits?.optJSONObject(idx)?.optJSONObject("artist")?.optString("name")?.takeIf(String::isNotBlank)
        }.joinToString("; ").ifBlank { artistNames.joinToString("; ") }
        SongMetadataSuggestion(
            title = best.optString("title", title),
            artist = artistNames.joinToString("; ").ifBlank { artist },
            album = release?.optString("title")?.takeIf(String::isNotBlank).orEmpty(),
            albumArtist = releaseArtist,
            year = release?.optString("date")?.takeIf(String::isNotBlank)?.take(4)?.toIntOrNull(),
            releaseId = release?.optString("id")?.takeIf(String::isNotBlank),
        )
        }
    }

    suspend fun findLyrics(title: String, artist: String, album: String, durationMs: Long): String? = withContext(Dispatchers.IO) {
        val primaryArtist = com.beatlyd.data.local.ArtistCreditParser.parse(artist).firstOrNull() ?: artist
        val agent = "Beatlyd/1.0 (https://github.com/Juliotrini17/Beatlyd)"

        // 1. Prioritize true word/syllable-synced lyrics (LyricsPlus / Apple/Spotify/Musixmatch)
        findWordSyncedLyricsPlus(title, primaryArtist, album, durationMs, agent)?.let { return@withContext it }

        // 2. Fallback to NetEase YRC word-by-word lyrics (parsed natively by accompanist-lyrics-core NeteaseYrcParser)
        findNeteaseWordSyncedLyrics(title, primaryArtist, durationMs)?.let { return@withContext it }

        // 3. Standard line-synced / plain fallback via LRCLIB
        fun query(includeDuration: Boolean): String = Uri.Builder()
            .appendQueryParameter("track_name", title.trim())
            .appendQueryParameter("artist_name", primaryArtist.trim())
            .apply { if (album.isNotBlank()) appendQueryParameter("album_name", album.trim()) }
            .apply { if (includeDuration && durationMs > 0L) appendQueryParameter("duration", ((durationMs + 500L) / 1_000L).toString()) }
            .build().encodedQuery.orEmpty()
        fun lyrics(record: JSONObject?): String? = record?.optString("syncedLyrics")?.takeIf(String::isNotBlank)
            ?: record?.optString("plainLyrics")?.takeIf(String::isNotBlank)
        val direct = requestJson("https://lrclib.net/api/get?${query(true)}", agent)
        direct?.optString("syncedLyrics")?.takeIf(String::isNotBlank)?.let { return@withContext it }
        val plainFallback = lyrics(direct)
        val search = requestJsonArray("https://lrclib.net/api/search?${query(false)}", agent)
            ?: requestJsonArray("https://lrclib.net/api/search?${Uri.Builder().appendQueryParameter("q", "$title $primaryArtist").build().encodedQuery}", agent)
            ?: return@withContext plainFallback
        val normalizedTitle = normalizeForMatching(title)
        val normalizedArtist = normalizeForMatching(primaryArtist)
        (0 until search.length()).mapNotNull { search.optJSONObject(it) }
            .filter { row ->
                val candidateTitle = normalizeForMatching(row.optString("trackName"))
                candidateTitle.isNotBlank() && (candidateTitle == normalizedTitle || candidateTitle.contains(normalizedTitle) || normalizedTitle.contains(candidateTitle))
            }
            .filter { row ->
                val seconds = row.optDouble("duration", 0.0)
                durationMs <= 0L || seconds <= 0.0 || kotlin.math.abs(seconds * 1_000.0 - durationMs) <= 12_000.0
            }
            .maxByOrNull { row ->
                val exactTitle = normalizeForMatching(row.optString("trackName")) == normalizedTitle
                val artistMatch = normalizeForMatching(row.optString("artistName")).contains(normalizedArtist)
                (if (exactTitle) 8 else 0) + (if (artistMatch) 5 else 0) + (if (row.optString("syncedLyrics").isNotBlank()) 3 else 0)
            }?.let(::lyrics) ?: plainFallback
    }

    private suspend fun findWordSyncedLyricsPlus(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        agent: String,
    ): String? {
        val durationSec = ((durationMs + 500L) / 1_000L).takeIf { it > 0L }
        val query = Uri.Builder()
            .appendQueryParameter("title", title.trim())
            .appendQueryParameter("artist", artist.trim())
            .apply { if (album.isNotBlank()) appendQueryParameter("album", album.trim()) }
            .apply { if (durationSec != null) appendQueryParameter("duration", durationSec.toString()) }
            .appendQueryParameter("source", "apple,spotify,musixmatch,qq")
            .build().encodedQuery.orEmpty()
        val mirrors = listOf(
            "https://lyricsplus.binimum.org/v2/lyrics/get?$query",
            "https://lyricsplus.prjktla.workers.dev/v2/lyrics/get?$query",
        )
        var enhancedFallback: String? = null
        for (url in mirrors) {
            val root = requestJson(url, agent) ?: continue
            val ttml = root.optString("ttml").takeIf { it.contains("<tt", ignoreCase = true) || it.contains("<span", ignoreCase = true) }
            if (ttml != null) return ttml
            val elrc = convertLyricsPlusJsonToEnhancedLrc(root)
            if (!elrc.isNullOrBlank() && enhancedFallback == null) enhancedFallback = elrc
        }
        return enhancedFallback
    }

    private fun convertLyricsPlusJsonToEnhancedLrc(root: JSONObject): String? {
        val type = root.optString("type")
        val lines = root.optJSONArray("lyrics") ?: return null
        if (lines.length() == 0) return null
        val hasWordData = type.equals("Word", ignoreCase = true) ||
            (0 until lines.length()).any { (lines.optJSONObject(it)?.optJSONArray("syllabus")?.length() ?: 0) > 0 }
        if (!hasWordData) return null

        val sb = StringBuilder()
        for (i in 0 until lines.length()) {
            val row = lines.optJSONObject(i) ?: continue
            val lineStartMs = row.optLong("time", -1L).takeIf { it >= 0L } ?: continue
            val lineDurMs = row.optLong("duration", 0L).coerceAtLeast(0L)
            val syllables = row.optJSONArray("syllabus")
            sb.append('[').append(formatEnhancedLrcTime(lineStartMs)).append(']')
            if (syllables != null && syllables.length() > 0) {
                var lastEndMs = lineStartMs + lineDurMs
                for (j in 0 until syllables.length()) {
                    val syl = syllables.optJSONObject(j) ?: continue
                    val sylText = syl.optString("text")
                    if (sylText.isEmpty()) continue
                    val sTime = syl.optLong("time", lineStartMs).coerceAtLeast(0L)
                    val sDur = syl.optLong("duration", 0L).coerceAtLeast(0L)
                    sb.append('<').append(formatEnhancedLrcTime(sTime)).append('>').append(sylText)
                    lastEndMs = maxOf(lastEndMs, sTime + sDur)
                }
                if (lastEndMs > lineStartMs) {
                    sb.append('<').append(formatEnhancedLrcTime(lastEndMs)).append('>')
                }
            } else {
                val text = row.optString("text").trim()
                if (text.isBlank()) continue
                sb.append(text)
            }
            sb.append('\n')
        }
        return sb.toString().trim().takeIf(String::isNotBlank)
    }

    private suspend fun findNeteaseWordSyncedLyrics(
        title: String,
        artist: String,
        durationMs: Long,
    ): String? {
        val term = Uri.encode("${title.trim()} ${artist.trim()}".trim())
        if (term.isBlank()) return null
        val searchJson = requestJson(
            "https://music.163.com/api/search/get/web?s=$term&type=1&offset=0&limit=6",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        ) ?: return null
        val songs = searchJson.optJSONObject("result")?.optJSONArray("songs") ?: return null
        val normTitle = normalizeForMatching(title)
        val normArtist = normalizeForMatching(artist)
        var bestId: Long? = null
        var bestScore = -1
        for (i in 0 until songs.length()) {
            val row = songs.optJSONObject(i) ?: continue
            val candTitle = normalizeForMatching(row.optString("name"))
            val artistsArr = row.optJSONArray("artists")
            val candArtist = (0 until (artistsArr?.length() ?: 0)).joinToString(" ") { idx ->
                normalizeForMatching(artistsArr?.optJSONObject(idx)?.optString("name").orEmpty())
            }
            val candDur = row.optLong("duration", 0L)
            if (durationMs > 0L && candDur > 0L && kotlin.math.abs(candDur - durationMs) > 12_000L) continue
            val score = (if (candTitle == normTitle) 8 else if (candTitle.contains(normTitle)) 4 else 0) +
                (if (normArtist.isNotBlank() && candArtist.contains(normArtist)) 5 else 0)
            if (score > bestScore && score >= 10) {
                bestScore = score
                bestId = row.optLong("id").takeIf { it > 0L }
            }
        }
        val songId = bestId ?: return null
        val lyricJson = requestJson(
            "https://music.163.com/api/song/lyric?id=$songId&lv=1&kv=1&tv=-1&yv=1",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        ) ?: return null
        val yrc = lyricJson.optJSONObject("yrc")?.optString("lyric")?.takeIf {
            it.isNotBlank() && Regex("""(?m)^\[\d{1,12},\d{1,12}]""").containsMatchIn(it)
        }
        return yrc
    }

    private fun formatEnhancedLrcTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return "%02d:%02d.%03d".format(Locale.ROOT, minutes, seconds, millis)
    }

    suspend fun findArtist(name: String, artistId: Long, onPartial: suspend (ArtistMetadata) -> Unit = {}): ArtistMetadata? = withContext(Dispatchers.IO) {
        val language = context.getSharedPreferences("beatlyd_user", Context.MODE_PRIVATE).getString("language", "es") ?: "es"
        val key = context.getSharedPreferences("beatlyd_metadata", Context.MODE_PRIVATE).getString("lastfm_key", "").orEmpty().trim()
        val deezerPhoto = findDeezerArtistPhoto(name)?.let { downloadArtistImage(it, artistId) }
        if (deezerPhoto != null) onPartial(ArtistMetadata("", null, deezerPhoto))
        val audio = findAudioDbArtist(name)
        val photo = deezerPhoto ?: audio?.optString("strArtistThumb")?.takeIf { it.startsWith("https://") }?.let { downloadArtistImage(it, artistId) }
        val lastFm = if (key.isNotEmpty()) findLastFmArtist(name, key) else null
        val localizedBio = audio?.optString("strBiography${language.uppercase(Locale.ROOT)}")?.takeIf(String::isNotBlank)
            ?: lastFm?.biography?.takeIf(String::isNotBlank)
            ?: audio?.optString("strBiographyEN")?.takeIf(String::isNotBlank)
        val tags = (lastFm?.tags.orEmpty() + listOfNotNull(audio?.optString("strGenre")?.takeIf(String::isNotBlank))).distinct()
        if (photo == null && localizedBio == null && tags.isEmpty()) return@withContext null
        ArtistMetadata(localizedBio.orEmpty(), lastFm?.url, photo, tags, lastFm?.similarArtists.orEmpty(),
            origin = audio?.optString("strCountry").upToNonBlank(),
            genre = tags.firstOrNull(),
            activeYears = audio?.optString("intFormedYear").upToNonBlank())
    }

    private fun String?.upToNonBlank(): String? = this?.takeIf { it.isNotBlank() && it != "null" }

    private suspend fun findAudioDbArtist(name: String): JSONObject? {
        val rows = requestJson("https://www.theaudiodb.com/api/v1/json/123/search.php?s=${Uri.encode(name)}", AUDIO_AGENT)
            ?.optJSONArray("artists") ?: return null
        return (0 until rows.length()).mapNotNull(rows::optJSONObject)
            .firstOrNull { normalizeForMatching(it.optString("strArtist")) == normalizeForMatching(name) }
    }

    suspend fun searchArtistPhotos(name: String): List<ArtistPhotoOption> = withContext(Dispatchers.IO) {
        val rows = requestJson("https://api.deezer.com/search/artist?q=${Uri.encode(name)}&limit=10", DEEZER_AGENT)?.optJSONArray("data")
        val deezer = (0 until (rows?.length() ?: 0)).mapNotNull { index ->
            val row = rows?.optJSONObject(index) ?: return@mapNotNull null
            val image = row.optString("picture_xl").takeIf { it.startsWith("https://") }
                ?: row.optString("picture_big").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            ArtistPhotoOption(row.optString("name"), image)
        }.sortedBy { if (normalizeForMatching(it.artistName) == normalizeForMatching(name)) 0 else 1 }
        val audio = findAudioDbArtist(name)?.optString("strArtistThumb")?.takeIf { it.startsWith("https://") }
            ?.let { ArtistPhotoOption(name, it, "TheAudioDB") }
        val youtube = YouTubeMusicImages.search(context, name, "artist")
        (deezer + listOfNotNull(audio) + youtube).distinctBy(ArtistPhotoOption::imageUrl)
    }

    suspend fun downloadPrimaryArtistPhoto(name: String, artistId: Long): String? =
        findDeezerArtistPhoto(name)?.let { downloadArtistImage(it, artistId) }

    suspend fun downloadArtistPhoto(url: String, artistId: Long): String? = downloadArtistImage(url, artistId)

    private suspend fun findLastFmArtist(name: String, apiKey: String): LastFmArtistData? = withContext(Dispatchers.IO) {
        val query = Uri.Builder()
            .appendQueryParameter("method", "artist.getinfo")
            .appendQueryParameter("artist", name)
            .appendQueryParameter("api_key", apiKey)
            .appendQueryParameter("format", "json")
            .build().encodedQuery.orEmpty()
        val json = requestJson("https://ws.audioscrobbler.com/2.0/?$query", LAST_FM_AGENT) ?: return@withContext null
        if (json.has("error")) return@withContext null
        val artist = json.optJSONObject("artist") ?: return@withContext null
        val bio = artist.optJSONObject("bio")
        val biography = bio?.optString("content")?.takeIf(String::isNotBlank)
            ?: bio?.optString("summary")?.takeIf(String::isNotBlank)
        if (biography.isNullOrBlank()) return@withContext null
        val tags = artist.optJSONObject("tags")?.optJSONArray("tag")?.let { rows -> (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.optString("name")?.takeIf(String::isNotBlank) } }.orEmpty()
        val similar = artist.optJSONObject("similar")?.optJSONArray("artist")?.let { rows -> (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.optString("name")?.takeIf(String::isNotBlank) } }.orEmpty()
        LastFmArtistData(Html.fromHtml(biography, Html.FROM_HTML_MODE_COMPACT).toString().trim(), artist.optString("url").takeIf(String::isNotBlank), tags, similar)
    }

    private suspend fun findDeezerArtistPhoto(name: String): String? = withContext(Dispatchers.IO) {
        val url = "https://api.deezer.com/search/artist?q=${Uri.encode(name)}&limit=5"
        val json = requestJson(url, DEEZER_AGENT) ?: return@withContext null
        val rows = json.optJSONArray("data") ?: return@withContext null
        val normalizedName = name.trim().lowercase()
        val artist = (0 until rows.length()).mapNotNull(rows::optJSONObject)
            .minByOrNull { row -> if (row.optString("name").trim().lowercase() == normalizedName) 0 else 1 }
            ?: return@withContext null
        artist.optString("picture_xl").takeIf { it.startsWith("https://") }
            ?: artist.optString("picture_big").takeIf { it.startsWith("https://") }
    }

    suspend fun findAlbumDescription(album: String, artist: String): String? = withContext(Dispatchers.IO) {
        val key = context.getSharedPreferences("beatlyd_metadata", Context.MODE_PRIVATE).getString("lastfm_key", "").orEmpty().trim()
        if (key.isEmpty()) return@withContext null
        val query = Uri.Builder()
            .appendQueryParameter("method", "album.getinfo")
            .appendQueryParameter("album", album)
            .appendQueryParameter("artist", artist)
            .appendQueryParameter("api_key", key)
            .appendQueryParameter("format", "json")
            .build().encodedQuery.orEmpty()
        val json = requestJson("https://ws.audioscrobbler.com/2.0/?$query", LAST_FM_AGENT) ?: return@withContext null
        if (json.has("error")) return@withContext null
        val wiki = json.optJSONObject("album")?.optJSONObject("wiki") ?: return@withContext null
        val content = wiki.optString("content").takeIf(String::isNotBlank)
            ?: wiki.optString("summary").takeIf(String::isNotBlank)
            ?: return@withContext null
        Html.fromHtml(content, Html.FROM_HTML_MODE_COMPACT).toString().trim().takeIf(String::isNotBlank)
    }

    suspend fun searchAlbumCovers(album: String, artist: String): List<ArtistPhotoOption> = withContext(Dispatchers.IO) {
        val json = requestJson("https://api.deezer.com/search/album?q=${Uri.encode("$artist $album")}&limit=12", DEEZER_AGENT)
        val rows = json?.optJSONArray("data")
        val deezer = (0 until (rows?.length() ?: 0)).mapNotNull { i ->
            val row = rows?.optJSONObject(i) ?: return@mapNotNull null
            val image = row.optString("cover_xl").takeIf { it.startsWith("https://") }
                ?: row.optString("cover_big").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            ArtistPhotoOption(row.optString("title"), image, "Deezer")
        }
        val audioRows = requestJson("https://www.theaudiodb.com/api/v1/json/123/searchalbum.php?s=${Uri.encode(artist)}&a=${Uri.encode(album)}", AUDIO_AGENT)?.optJSONArray("album")
        val audio = (0 until (audioRows?.length() ?: 0)).mapNotNull { i ->
            val row = audioRows?.optJSONObject(i) ?: return@mapNotNull null
            row.optString("strAlbumThumb").takeIf { it.startsWith("https://") }
                ?.let { ArtistPhotoOption(row.optString("strAlbum"), it, "TheAudioDB") }
        }
        val query = Uri.encode("releasegroup:$album AND artist:$artist")
        waitForMusicBrainzSlot()
        val groups = requestJson("https://musicbrainz.org/ws/2/release-group/?query=$query&fmt=json&limit=5", MUSICBRAINZ_AGENT)?.optJSONArray("release-groups")
        val mb = (0 until (groups?.length() ?: 0)).mapNotNull { i ->
            val row = groups?.optJSONObject(i) ?: return@mapNotNull null
            val id = row.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            ArtistPhotoOption(row.optString("title"), "https://coverartarchive.org/release-group/$id/front-500", "Cover Art Archive")
        }
        val youtube = YouTubeMusicImages.search(context, artist + " " + album, "album")
        (deezer + audio + mb + youtube).distinctBy { it.imageUrl }
    }

    suspend fun downloadAlbumPhoto(url: String, songId: Long): String? = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) return@withContext null
        val bytes = requestBytes(url, DEEZER_AGENT) ?: return@withContext null
        if (bytes.size !in 1..MAX_RESPONSE_BYTES) return@withContext null
        val directory = File(context.filesDir, "album-artwork").apply { mkdirs() }
        val output = File(directory, "draft-${songId}-${System.currentTimeMillis()}.jpg")
        output.writeBytes(bytes)
        Uri.fromFile(output).toString()
    }

    suspend fun findAlbumArtwork(album: String, artist: String, albumId: Long): String? = withContext(Dispatchers.IO) {
        waitForMusicBrainzSlot()
        val query = Uri.encode("releasegroup:\"$album\" AND artist:\"$artist\"")
        val search = requestJson("https://musicbrainz.org/ws/2/release-group/?query=$query&fmt=json&limit=1", MUSICBRAINZ_AGENT)
            ?: return@withContext null
        val mbid = search.optJSONArray("release-groups")?.optJSONObject(0)?.optString("id")?.takeIf(String::isNotBlank)
            ?: return@withContext null
        val directory = File(context.filesDir, "album-artwork").apply { mkdirs() }
        val output = File(directory, "$albumId.jpg")
        if (!output.exists() || output.length() == 0L) {
            val bytes = requestBytes("https://coverartarchive.org/release-group/$mbid/front-500", MUSICBRAINZ_AGENT)
                ?: return@withContext null
            if (bytes.size !in 1..MAX_RESPONSE_BYTES) return@withContext null
            output.writeBytes(bytes)
        }
        Uri.fromFile(output).toString()
    }

    private suspend fun downloadArtistImage(imageUrl: String, artistId: Long): String? = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "artist-artwork").apply { mkdirs() }
        val key = java.security.MessageDigest.getInstance("SHA-256").digest(imageUrl.toByteArray()).take(6).joinToString("") { "%02x".format(it) }
        val output = File(directory, "$artistId-$key.jpg")
        if (output.exists() && output.length() > 0L) return@withContext Uri.fromFile(output).toString()
        val bytes = requestBytes(imageUrl, AUDIO_AGENT) ?: return@withContext null
        if (bytes.size !in 1..(8 * 1024 * 1024)) return@withContext null
        runCatching { output.writeBytes(bytes); Uri.fromFile(output).toString() }.getOrNull()
    }

    private suspend fun requestJson(url: String, agent: String): JSONObject? =
        requestBytes(url, agent)?.let { bytes -> runCatching { JSONObject(bytes.toString(Charsets.UTF_8)) }.getOrNull() }

    private suspend fun requestJsonArray(url: String, agent: String): org.json.JSONArray? =
        requestBytes(url, agent)?.let { bytes -> runCatching { org.json.JSONArray(bytes.toString(Charsets.UTF_8)) }.getOrNull() }

    private fun normalizeForMatching(value: String): String = com.beatlyd.data.local.MetadataTextNormalizer
        .removeDiacriticsPreservingEnye(value).lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private suspend fun requestBytes(url: String, agent: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_500
                readTimeout = 7_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", agent)
                setRequestProperty("Accept", "application/json, image/*")
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode !in 200..299) return@withContext null
                connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_RESPONSE_BYTES) return@withContext null
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private suspend fun waitForMusicBrainzSlot() {
        while (true) {
            val now = System.currentTimeMillis()
            val previous = lastMusicBrainzRequest.get()
            val wait = MUSICBRAINZ_INTERVAL_MS - (now - previous)
            if (wait > 0L) delay(wait)
            val attemptTime = System.currentTimeMillis()
            if (lastMusicBrainzRequest.compareAndSet(previous, attemptTime)) return
        }
    }


    private companion object {
        const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
        const val MUSICBRAINZ_INTERVAL_MS = 1_100L
        const val MUSICBRAINZ_AGENT = "Beatlyd/0.1.0 (https://github.com/beatlyd/beatlyd)"
        const val AUDIO_AGENT = "Beatlyd/0.1.0 (https://github.com/beatlyd/beatlyd)"
        const val LAST_FM_AGENT = "Beatlyd/0.1.0 (https://github.com/beatlyd/beatlyd)"
        const val DEEZER_AGENT = "Beatlyd/0.1.0 (https://github.com/beatlyd/beatlyd)"
        val lastMusicBrainzRequest = AtomicLong(0L)
    }
}
