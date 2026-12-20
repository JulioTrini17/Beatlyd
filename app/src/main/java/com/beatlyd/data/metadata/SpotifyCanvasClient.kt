package com.beatlyd.data.metadata

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Configuration mirroring `Wolframe-spotify-canvas`'s `CanvasConfig`.
 * Allows overriding the Pathfinder endpoint, operation name, or persisted query hash.
 */
data class SpotifyCanvasConfig(
    val pathfinderUrl: String = DEFAULT_PATHFINDER_URL,
    val clientTokenUrl: String = DEFAULT_CLIENT_TOKEN_URL,
    val operationName: String = DEFAULT_OPERATION_NAME,
    val queryHash: String = DEFAULT_CANVAS_HASH,
    val searchOperationName: String = DEFAULT_SEARCH_OPERATION_NAME,
    val searchQueryHash: String = DEFAULT_SEARCH_HASH,
    val webPlayerClientId: String = WEB_PLAYER_CLIENT_ID,
) {
    companion object {
        const val DEFAULT_PATHFINDER_URL = "https://api-partner.spotify.com/pathfinder/v2/query"
        const val DEFAULT_CLIENT_TOKEN_URL = "https://clienttoken.spotify.com/v1/clienttoken"
        const val DEFAULT_OPERATION_NAME = "canvas"
        const val DEFAULT_CANVAS_HASH = "575138ab27cd5c1b3e54da54d0a7cc8d85485402de26340c2145f0f6bb5e7a9f"
        const val DEFAULT_SEARCH_OPERATION_NAME = "searchDesktop"
        const val DEFAULT_SEARCH_HASH = "75bbf6bfcfdf85b8fc828417bfad92b7cd66bf7f556d85670f4da8292373ebec"
        const val WEB_PLAYER_CLIENT_ID = "d8a5ed958d274c2e8ee717e6a4b0971d"
    }
}

data class SpotifyCanvasResult(
    val mp4Url: String,
    val uri: String?,
    val trackUri: String,
)

sealed class SpotifyCanvasException(message: String) : Exception(message) {
    class MissingAccessToken : SpotifyCanvasException("Missing Spotify access token")
    class TokenExpired : SpotifyCanvasException("Spotify access token expired")
    class NotFound(val trackUri: String) : SpotifyCanvasException("Canvas not found for $trackUri")
    class RateLimited(val retryAfterMs: Long?) : SpotifyCanvasException("Rate limited by Spotify API")
    class TokenFetchFailed(reason: String) : SpotifyCanvasException("Client token fetch failed: $reason")
    class SpotifyApi(val status: Int, body: String) : SpotifyCanvasException("Spotify API error $status: $body")
}

/**
 * Manages Spotify Web Player `client-token` lifecycle via `clienttoken.spotify.com/v1/clienttoken`,
 * following `Wolframe-spotify-canvas`'s `TokenManager`.
 */
internal class SpotifyClientTokenManager(
    private val config: SpotifyCanvasConfig = SpotifyCanvasConfig(),
) {
    private val mutex = Mutex()
    private val random = SecureRandom()
    private var cachedToken: String? = null
    private var expiresAtMs: Long = 0L

    suspend fun getToken(): String = mutex.withLock {
        val now = System.currentTimeMillis()
        val existing = cachedToken
        if (!existing.isNullOrBlank() && now < expiresAtMs) {
            return@withLock existing
        }
        val deviceId = generateDeviceId()
        val requestJson = JSONObject().apply {
            put(
                "client_data",
                JSONObject().apply {
                    put("client_version", "1.2.42.432.g3121")
                    put("client_id", config.webPlayerClientId)
                    put(
                        "js_sdk_data",
                        JSONObject().apply {
                            put("device_brand", "Apple")
                            put("device_model", "MacBookPro")
                            put("os", "Mac OS")
                            put("os_version", "10.15.7")
                            put("device_id", deviceId)
                            put("device_type", "computer")
                        },
                    )
                },
            )
        }

        val response = httpPostJson(
            url = config.clientTokenUrl,
            body = requestJson.toString(),
            headers = mapOf(
                "Accept" to "application/json",
                "Origin" to "https://open.spotify.com",
                "Referer" to "https://open.spotify.com/",
                "App-Platform" to "WebPlayer",
                "User-Agent" to WEB_USER_AGENT,
            ),
        ) ?: throw SpotifyCanvasException.TokenFetchFailed("Network failure")

        if (response.code !in 200..299) {
            throw SpotifyCanvasException.TokenFetchFailed("Status ${response.code}: ${response.body}")
        }

        val json = runCatching { JSONObject(response.body) }.getOrNull()
            ?: throw SpotifyCanvasException.TokenFetchFailed("Invalid JSON")
        val granted = json.optJSONObject("granted_token")
            ?: throw SpotifyCanvasException.TokenFetchFailed("Missing granted_token")
        val token = granted.optString("token").takeIf(String::isNotBlank)
            ?: throw SpotifyCanvasException.TokenFetchFailed("Empty token")
        val expiresAfterSec = granted.optLong("expires_after_seconds", 3_600L)

        cachedToken = token
        expiresAtMs = now + (expiresAfterSec - 60L).coerceAtLeast(60L) * 1_000L
        token
    }

    fun invalidate() {
        cachedToken = null
        expiresAtMs = 0L
    }

    private fun generateDeviceId(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Manages Spotify Web Player Bearer access tokens (either via user-supplied `sp_dc` cookie /
 * Bearer token or anonymous Web Player session handshake).
 */
internal class SpotifyWebAccessTokenManager {
    private val mutex = Mutex()
    private var cachedToken: String? = null
    private var cachedSourceKey: String? = null
    private var expiresAtMs: Long = 0L

    suspend fun getAccessToken(spDcOrToken: String?): String? = mutex.withLock {
        val trimmed = spDcOrToken?.trim().orEmpty()
        if (trimmed.startsWith("Bearer ", ignoreCase = true)) {
            return@withLock trimmed.removePrefix("Bearer ").removePrefix("bearer ").trim()
        }
        // Heuristic: raw JWT/OAuth token instead of sp_dc cookie
        if (trimmed.length > 40 && !trimmed.contains('=') && (trimmed.startsWith("BQ") || trimmed.count { it == '.' } >= 2)) {
            return@withLock trimmed
        }

        val sourceKey = if (trimmed.isBlank()) "anonymous" else "cookie:${trimmed.hashCode()}"
        val now = System.currentTimeMillis()
        if (!cachedToken.isNullOrBlank() && cachedSourceKey == sourceKey && now < expiresAtMs) {
            return@withLock cachedToken
        }

        val headers = buildMap {
            put("Accept", "application/json")
            put("Origin", "https://open.spotify.com")
            put("Referer", "https://open.spotify.com/")
            put("App-Platform", "WebPlayer")
            put("User-Agent", WEB_USER_AGENT)
            if (trimmed.isNotBlank()) {
                val cookieValue = if (trimmed.contains("sp_dc=")) trimmed else "sp_dc=$trimmed"
                put("Cookie", cookieValue)
            }
        }

        // 1. Authenticated Web Player token endpoints (when user provides sp_dc)
        if (trimmed.isNotBlank()) {
            val endpoints = listOf(
                "https://open.spotify.com/get_access_token?reason=transport&productType=web-player",
                "https://open.spotify.com/get_access_token?reason=init&productType=web-player",
            )
            for (endpoint in endpoints) {
                val response = httpGet(endpoint, headers) ?: continue
                if (response.code !in 200..299) continue
                val json = runCatching { JSONObject(response.body) }.getOrNull() ?: continue
                val token = json.optString("accessToken").takeIf(String::isNotBlank) ?: continue
                val expiry = json.optLong("accessTokenExpirationTimestampMs", now + 30 * 60_000L)
                cachedToken = token
                cachedSourceKey = sourceKey
                expiresAtMs = (expiry - 60_000L).coerceAtLeast(now + 60_000L)
                return@withLock token
            }
        }

        // 2. Public Spotify Embed session token (reliable for track search and public metadata)
        val embedHeaders = buildMap {
            put("Accept", "text/html,application/xhtml+xml")
            put("User-Agent", WEB_USER_AGENT)
            if (trimmed.isNotBlank()) {
                val cookieValue = if (trimmed.contains("sp_dc=")) trimmed else "sp_dc=$trimmed"
                put("Cookie", cookieValue)
            }
        }
        val embedResp = httpGet("https://open.spotify.com/embed/track/0VjIjW4GlUZAMYd2vXMi3b", embedHeaders)
        if (embedResp != null && embedResp.code in 200..299) {
            val match = EMBED_ACCESS_TOKEN_REGEX.find(embedResp.body)
            val token = match?.groupValues?.getOrNull(1)?.takeIf(String::isNotBlank)
            if (token != null) {
                cachedToken = token
                cachedSourceKey = sourceKey
                expiresAtMs = now + 20 * 60_000L
                return@withLock token
            }
        }
        null
    }

    fun invalidate() {
        cachedToken = null
        expiresAtMs = 0L
    }

    private companion object {
        val EMBED_ACCESS_TOKEN_REGEX = Regex("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
    }
}

/**
 * Fetches Spotify Canvas videos strictly from Spotify sources (never Apple Music motion covers):
 * 1. Primary: `Paxsenix0/Spotify-Canvas-API` flow (public REST Canvas API + direct `spclient`
 *    `canvaz-cache/v0/canvases` Protobuf parser).
 * 2. Fallback: `squeeeezy/Wolframe-spotify-canvas` (`TokenManager` + Pathfinder GraphQL `canvas`).
 *
 * Includes resilient Track URI lookup, network connectivity checks, and local `.mp4` disk caching
 * for stutter-free looping playback in Compose.
 */
object SpotifyCanvasClient {
    private const val PREFS = "spotify_canvas_cache_v3"
    private const val POSITIVE_TTL_MS = 7L * 24 * 60 * 60 * 1_000L
    private const val NEGATIVE_TTL_MS = 60_000L
    private const val MAX_CACHE_BYTES = 64L * 1024L * 1024L

    private val config = SpotifyCanvasConfig()
    private val clientTokenManager = SpotifyClientTokenManager(config)
    private val accessTokenManager = SpotifyWebAccessTokenManager()
    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    fun findCached(
        context: Context,
        title: String,
        artist: String,
        album: String = "",
        spDcOrToken: String? = null,
    ): String? {
        if (title.isBlank()) return null
        val safeContext = context.applicationContext
        val prefs = safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = cacheKey(title, artist, album, spDcOrToken)
        val localFile = File(File(safeContext.cacheDir, "spotify_canvas"), "$key.mp4")
        if (localFile.exists() && localFile.length() > 8_192L) {
            return Uri.fromFile(localFile).toString()
        }
        val expiry = prefs.getLong("$key.expiry", 0L)
        if (expiry < System.currentTimeMillis()) return null
        return prefs.getString("$key.url", null)?.takeIf(String::isNotBlank)
    }

    /**
     * Looks up and caches a genuine Spotify Canvas `.mp4` loop for a local track.
     * Primary: Paxsenix0/Spotify-Canvas-API. Fallback: Wolframe-spotify-canvas.
     * Never falls back to Apple Music motion artwork, and never calls the network when offline.
     */
    suspend fun lookupForTrack(
        context: Context,
        title: String,
        artist: String,
        durationMs: Long,
        spDcOrToken: String? = null,
        album: String = "",
    ): String? = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext null
        val safeContext = context.applicationContext
        val prefs = safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = cacheKey(title, artist, album, spDcOrToken)
        val now = System.currentTimeMillis()

        val cachedLocal = File(File(safeContext.cacheDir, "spotify_canvas"), "$key.mp4")
        if (cachedLocal.exists() && cachedLocal.length() > 8_192L) {
            return@withContext Uri.fromFile(cachedLocal).toString()
        }

        val cachedExpiry = prefs.getLong("$key.expiry", 0L)
        val cachedUrl = prefs.getString("$key.url", null)?.takeIf(String::isNotBlank)
        if (cachedExpiry > now && cachedUrl != null) {
            return@withContext ensureLocalVideoCache(safeContext, key, cachedUrl) ?: cachedUrl
        }
        if (cachedExpiry > now && cachedUrl == null) {
            return@withContext null
        }

        if (!isNetworkAvailable(safeContext)) {
            return@withContext null
        }

        val accessToken = accessTokenManager.getAccessToken(spDcOrToken)
        val cachedTrackUri = prefs.getString("$key.trackUri", null)?.takeIf(String::isNotBlank)
        val trackUri = cachedTrackUri ?: resolveTrackUri(title, artist, durationMs, accessToken)?.also { uri ->
            prefs.edit().putString("$key.trackUri", uri).apply()
        } ?: run {
            prefs.edit()
                .putString("$key.url", null)
                .putLong("$key.expiry", System.currentTimeMillis() + NEGATIVE_TTL_MS)
                .apply()
            return@withContext null
        }

        val trackId = trackUri.substringAfterLast(':').takeIf(String::isNotBlank)
        var remoteMp4Url: String? = null

        // 1. Primary: Paxsenix0/Spotify-Canvas-API (REST proxy + direct spclient canvaz-cache Protobuf)
        if (trackId != null) {
            remoteMp4Url = fetchFromPaxsenixRest(trackId)
        }
        if (remoteMp4Url.isNullOrBlank() && !accessToken.isNullOrBlank() && now >= rateLimitedUntilMs) {
            remoteMp4Url = getCanvasProtobuf(trackUri, accessToken)
        }

        // 2. Fallback: squeeeezy/Wolframe-spotify-canvas (Pathfinder GraphQL persisted query)
        if (remoteMp4Url.isNullOrBlank() && !accessToken.isNullOrBlank() && now >= rateLimitedUntilMs) {
            remoteMp4Url = runCatching {
                try {
                    getCanvas(trackUri, accessToken).mp4Url
                } catch (_: SpotifyCanvasException.TokenExpired) {
                    accessTokenManager.invalidate()
                    clientTokenManager.invalidate()
                    val freshAccess = accessTokenManager.getAccessToken(spDcOrToken) ?: return@runCatching null
                    getCanvasProtobuf(trackUri, freshAccess)
                        ?: getCanvas(trackUri, freshAccess).mp4Url
                }
            }.onFailure { err ->
                if (err is SpotifyCanvasException.RateLimited) {
                    val backoff = (err.retryAfterMs ?: 60_000L).coerceIn(5_000L, 15 * 60_000L)
                    rateLimitedUntilMs = System.currentTimeMillis() + backoff
                }
            }.getOrNull()
        }

        val playUri = if (!remoteMp4Url.isNullOrBlank()) {
            ensureLocalVideoCache(safeContext, key, remoteMp4Url) ?: remoteMp4Url
        } else {
            null
        }

        val ttl = if (remoteMp4Url != null) POSITIVE_TTL_MS else NEGATIVE_TTL_MS
        prefs.edit()
            .putString("$key.url", remoteMp4Url)
            .putLong("$key.expiry", System.currentTimeMillis() + ttl)
            .apply()
        playUri
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun fetchFromPaxsenixRest(trackId: String): String? = withContext(Dispatchers.IO) {
        val endpoints = listOf(
            "https://api.paxsenix.biz.id/api/canvas?trackId=${Uri.encode(trackId)}",
            "https://api.paxsenix.org/api/canvas?trackId=${Uri.encode(trackId)}",
            "https://api.paxsenix.biz.id/spotify/canvas?url=${Uri.encode("https://open.spotify.com/track/$trackId")}",
        )
        for (endpoint in endpoints) {
            val resp = httpGet(
                url = endpoint,
                headers = mapOf(
                    "Accept" to "application/json",
                    "User-Agent" to WEB_USER_AGENT,
                ),
            ) ?: continue
            if (resp.code !in 200..299 || resp.body.isBlank()) continue
            val root = runCatching { JSONObject(resp.body) }.getOrNull() ?: continue
            val url = extractCanvasUrlFromJson(root)
            if (!url.isNullOrBlank()) return@withContext url
        }
        null
    }

    private fun extractCanvasUrlFromJson(root: JSONObject): String? {
        val dataObj = root.optJSONObject("data")
        val list = dataObj?.optJSONArray("canvasesList")
            ?: dataObj?.optJSONArray("canvases")
            ?: root.optJSONArray("canvasesList")
        if (list != null) {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val url = listOf("canvasUrl", "canvas_url", "url")
                    .firstNotNullOfOrNull { item.optString(it).takeIf { u -> u.startsWith("https://") } }
                if (url != null) return url
            }
        }
        return listOf("canvasUrl", "canvas_url", "url")
            .firstNotNullOfOrNull { key ->
                dataObj?.optString(key)?.takeIf { it.startsWith("https://") }
                    ?: root.optString(key).takeIf { it.startsWith("https://") }
            }
    }

    private fun ensureLocalVideoCache(context: Context, key: String, url: String): String? {
        if (!url.startsWith("https://")) return null
        val dir = File(context.cacheDir, "spotify_canvas").apply { mkdirs() }
        val target = File(dir, "$key.mp4")
        if (target.exists() && target.length() > 8_192L) {
            target.setLastModified(System.currentTimeMillis())
            return Uri.fromFile(target).toString()
        }
        val tmp = File(dir, "$key.tmp")
        val ok = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 10_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", WEB_USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching false
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(16_384)
                        var total = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > 20L * 1024L * 1024L) return@runCatching false
                            out.write(buf, 0, n)
                        }
                    }
                }
                tmp.length() > 8_192L
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)

        if (!ok) {
            tmp.delete()
            return null
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.delete()
            return null
        }
        pruneDiskCache(dir)
        return Uri.fromFile(target).toString()
    }

    private fun pruneDiskCache(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= MAX_CACHE_BYTES * 3 / 4) break
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    /**
     * Direct equivalent of `Wolframe-spotify-canvas`'s `CanvasClient::get_canvas(track_uri, access_token)`.
     */
    suspend fun getCanvas(trackUri: String, accessToken: String): SpotifyCanvasResult = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) throw SpotifyCanvasException.MissingAccessToken()
        val clientToken = clientTokenManager.getToken()
        val payload = JSONObject().apply {
            put("operationName", config.operationName)
            put("variables", JSONObject().apply { put("trackUri", trackUri) })
            put(
                "extensions",
                JSONObject().apply {
                    put(
                        "persistedQuery",
                        JSONObject().apply {
                            put("version", 1)
                            put("sha256Hash", config.queryHash)
                        },
                    )
                },
            )
        }

        val response = httpPostJson(
            url = config.pathfinderUrl,
            body = payload.toString(),
            headers = mapOf(
                "Authorization" to "Bearer $accessToken",
                "client-token" to clientToken,
                "Accept" to "application/json",
                "Origin" to "https://open.spotify.com",
                "Referer" to "https://open.spotify.com/",
                "App-Platform" to "WebPlayer",
                "User-Agent" to WEB_USER_AGENT,
            ),
        ) ?: throw SpotifyCanvasException.SpotifyApi(0, "Network error")

        if (response.code == 429) {
            val retrySec = response.headers["retry-after"]?.toLongOrNull()
            throw SpotifyCanvasException.RateLimited(retrySec?.times(1_000L))
        }
        if (response.code == 401) {
            throw SpotifyCanvasException.TokenExpired()
        }
        if (response.code !in 200..299) {
            throw SpotifyCanvasException.SpotifyApi(response.code, response.body)
        }

        val json = runCatching { JSONObject(response.body) }.getOrNull()
            ?: throw SpotifyCanvasException.SpotifyApi(response.code, "Malformed JSON")
        val canvas = json.optJSONObject("data")
            ?.optJSONObject("trackUnion")
            ?.optJSONObject("canvas")
            ?: throw SpotifyCanvasException.NotFound(trackUri)
        val mp4Url = canvas.optString("url").takeIf { it.startsWith("https://") }
            ?: throw SpotifyCanvasException.NotFound(trackUri)
        val canvasUri = canvas.optString("uri").takeIf(String::isNotBlank)
            ?: canvas.optString("canvasUri").takeIf(String::isNotBlank)

        SpotifyCanvasResult(
            mp4Url = mp4Url,
            uri = canvasUri,
            trackUri = trackUri,
        )
    }

    private suspend fun resolveTrackUri(
        title: String,
        artist: String,
        durationMs: Long,
        accessToken: String?,
    ): String? {
        val primaryArtist = cleanArtistForQuery(artist)
        val searchTerm = "${title.trim()} ${primaryArtist.trim()}".trim()
        if (searchTerm.isBlank()) return null

        if (!accessToken.isNullOrBlank()) {
            // 1. Pathfinder searchDesktop
            val pathfinderUri = runCatching {
                val clientToken = clientTokenManager.getToken()
                val payload = JSONObject().apply {
                    put("operationName", config.searchOperationName)
                    put(
                        "variables",
                        JSONObject().apply {
                            put("searchTerm", searchTerm)
                            put("offset", 0)
                            put("limit", 6)
                            put("numberOfTopResults", 4)
                            put("includeAudiobooks", false)
                            put("includeArtistHasConcertsField", false)
                            put("includePreReleases", false)
                            put("includeLocalConcertsField", false)
                        },
                    )
                    put(
                        "extensions",
                        JSONObject().apply {
                            put(
                                "persistedQuery",
                                JSONObject().apply {
                                    put("version", 1)
                                    put("sha256Hash", config.searchQueryHash)
                                },
                            )
                        },
                    )
                }
                val resp = httpPostJson(
                    url = config.pathfinderUrl,
                    body = payload.toString(),
                    headers = mapOf(
                        "Authorization" to "Bearer $accessToken",
                        "client-token" to clientToken,
                        "Accept" to "application/json",
                        "Origin" to "https://open.spotify.com",
                        "Referer" to "https://open.spotify.com/",
                        "App-Platform" to "WebPlayer",
                        "User-Agent" to WEB_USER_AGENT,
                    ),
                )
                if (resp != null && resp.code in 200..299) {
                    parseBestPathfinderTrackUri(JSONObject(resp.body), title, primaryArtist, durationMs)
                } else {
                    null
                }
            }.getOrNull()
            if (!pathfinderUri.isNullOrBlank()) return pathfinderUri

            // 2. Web API fallback (/v1/search)
            val encoded = Uri.encode("$title ${primaryArtist}".trim())
            val webResp = httpGet(
                url = "https://api.spotify.com/v1/search?q=$encoded&type=track&limit=6",
                headers = mapOf(
                    "Authorization" to "Bearer $accessToken",
                    "Accept" to "application/json",
                    "User-Agent" to WEB_USER_AGENT,
                ),
            )
            if (webResp != null && webResp.code in 200..299) {
                val items = runCatching {
                    JSONObject(webResp.body).optJSONObject("tracks")?.optJSONArray("items")
                }.getOrNull()
                if (items != null) {
                    val webUri = parseBestWebApiTrackUri(items, title, primaryArtist, durationMs)
                    if (!webUri.isNullOrBlank()) return webUri
                }
            }
        }

        // 3. Unauthenticated public track resolution via iTunes Search + Odesli (Songlink)
        return resolveTrackUriViaOdesli(title, primaryArtist, durationMs)
    }

    private fun resolveTrackUriViaOdesli(
        title: String,
        primaryArtist: String,
        durationMs: Long,
    ): String? = runCatching {
        val query = Uri.encode("${title.trim()} ${primaryArtist.trim()}".trim())
        val itunesResp = httpGet(
            url = "https://itunes.apple.com/search?term=$query&media=music&entity=song&limit=5",
            headers = mapOf("Accept" to "application/json", "User-Agent" to WEB_USER_AGENT),
        ) ?: return@runCatching null
        if (itunesResp.code !in 200..299) return@runCatching null
        val results = JSONObject(itunesResp.body).optJSONArray("results") ?: return@runCatching null
        val normTitle = normalize(title)
        val normArtist = normalize(primaryArtist)
        var bestItunesUrl: String? = null
        var bestScore = -1
        for (i in 0 until results.length()) {
            val row = results.optJSONObject(i) ?: continue
            val viewUrl = row.optString("trackViewUrl").takeIf { it.startsWith("https://") } ?: continue
            val score = scoreMatch(
                normTitle = normTitle,
                normArtist = normArtist,
                targetDurMs = durationMs,
                candTitle = normalize(row.optString("trackName")),
                candArtist = normalize(row.optString("artistName")),
                candDurMs = row.optLong("trackTimeMillis", 0L),
            )
            if (score > bestScore) {
                bestScore = score
                bestItunesUrl = viewUrl
            }
        }
        if (bestScore < 6 || bestItunesUrl == null) return@runCatching null

        val songlinkResp = httpGet(
            url = "https://api.song.link/v1-alpha.1/links?url=${Uri.encode(bestItunesUrl)}",
            headers = mapOf("Accept" to "application/json", "User-Agent" to WEB_USER_AGENT),
        ) ?: return@runCatching null
        if (songlinkResp.code !in 200..299) return@runCatching null
        val root = JSONObject(songlinkResp.body)
        val links = root.optJSONObject("linksByPlatform")?.optJSONObject("spotify") ?: return@runCatching null
        val entityUniqueId = links.optString("entityUniqueId")
        val trackIdFromEntity = entityUniqueId.substringAfter("SPOTIFY_SONG::", "").takeIf(String::isNotBlank)
        val trackIdFromUrl = links.optString("url")
            .substringAfter("/track/", "")
            .substringBefore('?')
            .takeIf(String::isNotBlank)
        val trackId = trackIdFromEntity ?: trackIdFromUrl ?: return@runCatching null
        "spotify:track:$trackId"
    }.getOrNull()

    private fun parseBestPathfinderTrackUri(
        root: JSONObject,
        targetTitle: String,
        targetArtist: String,
        durationMs: Long,
    ): String? {
        val searchObj = root.optJSONObject("data")?.optJSONObject("search")
        val legacySearchObj = root.optJSONObject("data")?.optJSONObject("searchV2")
        val items = searchObj?.optJSONObject("tracks")?.optJSONArray("items")
            ?: legacySearchObj?.optJSONObject("tracksV2")?.optJSONArray("items")
            ?: return null
        val normTitle = normalize(targetTitle)
        val normArtist = normalize(targetArtist)
        var bestUri: String? = null
        var bestScore = -1
        for (i in 0 until items.length()) {
            val entry = items.optJSONObject(i) ?: continue
            val data = entry.optJSONObject("track")
                ?: entry.optJSONObject("item")?.optJSONObject("data")
                ?: entry
            val uri = data.optString("uri").takeIf { it.startsWith("spotify:track:") } ?: continue
            val name = normalize(data.optString("name"))
            val artistsArr = data.optJSONObject("artists")?.optJSONArray("items")
            val artistNames = (0 until (artistsArr?.length() ?: 0)).joinToString(" ") { idx ->
                val aObj = artistsArr?.optJSONObject(idx)
                normalize(
                    aObj?.optJSONObject("profile")?.optString("name")
                        ?.takeIf(String::isNotBlank)
                        ?: aObj?.optString("name").orEmpty(),
                )
            }
            val trackDur = data.optJSONObject("duration")?.optLong("totalMilliseconds", 0L) ?: 0L
            val score = scoreMatch(normTitle, normArtist, durationMs, name, artistNames, trackDur)
            if (score > bestScore) {
                bestScore = score
                bestUri = uri
            }
        }
        return if (bestScore >= 6) bestUri else null
    }

    private fun cleanArtistForQuery(artist: String): String {
        val rawArtist = com.beatlyd.data.local.ArtistCreditParser.parse(artist).firstOrNull().orEmpty().ifBlank { artist }
        return if (
            rawArtist.equals("Artista desconocido", ignoreCase = true) ||
            rawArtist.equals("Unknown artist", ignoreCase = true) ||
            rawArtist.equals("<unknown>", ignoreCase = true)
        ) "" else rawArtist.trim()
    }

    private suspend fun getCanvasProtobuf(trackUri: String, accessToken: String): String? = withContext(Dispatchers.IO) {
        val trackBytes = trackUri.toByteArray(Charsets.UTF_8)
        val entity = encodeProtobufStringField(1, trackBytes)
        val requestBytes = ByteArrayOutputStream().apply {
            write((1 shl 3) or 2)
            writeVarint(this, entity.size)
            write(entity)
        }.toByteArray()

        val resp = executeHttpBinary(
            url = "https://spclient.wg.spotify.com/canvaz-cache/v0/canvases",
            body = requestBytes,
            headers = buildMap {
                put("Authorization", "Bearer $accessToken")
                put("Accept", "application/x-protobuf")
                put("User-Agent", "Spotify/8.9.0 Android/33 (Pixel 7)")
                runCatching { clientTokenManager.getToken() }.getOrNull()?.let { put("client-token", it) }
            },
        ) ?: return@withContext null
        extractCanvasUrlFromProtobuf(resp)
    }

    private fun encodeProtobufStringField(field: Int, value: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        write((field shl 3) or 2)
        writeVarint(this, value.size)
        write(value)
    }.toByteArray()

    private fun writeVarint(out: ByteArrayOutputStream, value: Int) {
        var v = value
        while ((v and 0x7F.inv()) != 0) {
            out.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        out.write(v and 0x7F)
    }

    /**
     * Walks Protobuf length-delimited fields recursively so URL strings are extracted with their
     * exact byte length instead of regexes that bleed into adjacent protobuf tags.
     */
    private fun extractCanvasUrlFromProtobuf(bytes: ByteArray): String? {
        val foundUrls = ArrayList<String>()
        fun walk(buf: ByteArray, start: Int, end: Int, depth: Int) {
            if (depth > 6) return
            var pos = start
            while (pos < end) {
                val (tag, nextPos) = readVarint(buf, pos, end) ?: return
                pos = nextPos
                val wireType = tag and 0x07
                when (wireType) {
                    0 -> {
                        val (_, after) = readVarint(buf, pos, end) ?: return
                        pos = after
                    }
                    1 -> pos += 8
                    2 -> {
                        val (len, contentStart) = readVarint(buf, pos, end) ?: return
                        if (len < 0 || contentStart + len > end) return
                        if (len > 12) {
                            val asText = runCatching { String(buf, contentStart, len, Charsets.UTF_8) }.getOrNull()
                            if (asText != null && asText.startsWith("https://") &&
                                (asText.contains("canvaz.scdn.co") || asText.contains(".mp4", ignoreCase = true) || asText.contains(".webm", ignoreCase = true))
                            ) {
                                foundUrls += asText
                            } else {
                                walk(buf, contentStart, contentStart + len, depth + 1)
                            }
                        } else {
                            walk(buf, contentStart, contentStart + len, depth + 1)
                        }
                        pos = contentStart + len
                    }
                    5 -> pos += 4
                    else -> return
                }
            }
        }
        walk(bytes, 0, bytes.size, 0)
        return foundUrls.firstOrNull { it.contains(".mp4", ignoreCase = true) } ?: foundUrls.firstOrNull()
    }

    private fun readVarint(buf: ByteArray, start: Int, end: Int): Pair<Int, Int>? {
        var result = 0
        var shift = 0
        var pos = start
        while (pos < end && shift <= 28) {
            val b = buf[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return null
    }

    private fun parseBestWebApiTrackUri(
        items: JSONArray,
        targetTitle: String,
        targetArtist: String,
        durationMs: Long,
    ): String? {
        val normTitle = normalize(targetTitle)
        val normArtist = normalize(targetArtist)
        var bestUri: String? = null
        var bestScore = -1
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val uri = item.optString("uri").takeIf { it.startsWith("spotify:track:") } ?: continue
            val name = normalize(item.optString("name"))
            val artistsArr = item.optJSONArray("artists")
            val artistNames = (0 until (artistsArr?.length() ?: 0)).joinToString(" ") { idx ->
                normalize(artistsArr?.optJSONObject(idx)?.optString("name").orEmpty())
            }
            val trackDur = item.optLong("duration_ms", 0L)
            val score = scoreMatch(normTitle, normArtist, durationMs, name, artistNames, trackDur)
            if (score > bestScore) {
                bestScore = score
                bestUri = uri
            }
        }
        return if (bestScore >= 6) bestUri else null
    }

    private fun scoreMatch(
        normTitle: String,
        normArtist: String,
        targetDurMs: Long,
        candTitle: String,
        candArtist: String,
        candDurMs: Long,
    ): Int {
        var score = 0
        if (candTitle == normTitle) score += 8
        else if (candTitle.contains(normTitle) || normTitle.contains(candTitle)) score += 4
        if (normArtist.isNotBlank() && candArtist.contains(normArtist)) score += 5
        if (targetDurMs > 0L && candDurMs > 0L && abs(candDurMs - targetDurMs) <= 10_000L) score += 2
        return score
    }

    private fun normalize(value: String): String = com.beatlyd.data.local.MetadataTextNormalizer
        .removeDiacriticsPreservingEnye(value).lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    private fun cacheKey(
        title: String,
        artist: String,
        album: String = "",
        spDcOrToken: String? = null,
    ): String {
        val authTag = if (spDcOrToken.isNullOrBlank()) "anon" else "auth:${spDcOrToken.trim().hashCode()}"
        return MessageDigest.getInstance("SHA-256")
            .digest("${title.trim().lowercase(Locale.ROOT)}|${artist.trim().lowercase(Locale.ROOT)}|${album.trim().lowercase(Locale.ROOT)}|$authTag".toByteArray())
            .take(16)
            .joinToString("") { "%02x".format(it) }
    }
}

private const val WEB_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

private data class HttpResponseData(
    val code: Int,
    val body: String,
    val headers: Map<String, String>,
)

private fun httpGet(url: String, headers: Map<String, String>): HttpResponseData? =
    executeHttp("GET", url, null, headers)

private fun httpPostJson(url: String, body: String, headers: Map<String, String>): HttpResponseData? =
    executeHttp("POST", url, body, headers)

private fun executeHttpBinary(
    url: String,
    body: ByteArray,
    headers: Map<String, String>,
): ByteArray? = runCatching {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 7_000
        requestMethod = "POST"
        instanceFollowRedirects = true
        headers.forEach { (k, v) -> setRequestProperty(k, v) }
        doOutput = true
        setRequestProperty("Content-Type", "application/x-protobuf")
        outputStream.use { it.write(body) }
    }
    try {
        if (connection.responseCode !in 200..299) return@runCatching null
        connection.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buf)
                if (count < 0) break
                out.write(buf, 0, count)
            }
            out.toByteArray()
        }
    } finally {
        connection.disconnect()
    }
}.getOrNull()

private fun executeHttp(
    method: String,
    url: String,
    body: String?,
    headers: Map<String, String>,
): HttpResponseData? = runCatching {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 7_000
        requestMethod = method
        instanceFollowRedirects = true
        headers.forEach { (k, v) -> setRequestProperty(k, v) }
        if (body != null) {
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
    }
    try {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = input.read(buf)
                if (count < 0) break
                total += count
                if (total > 2_000_000) break
                out.write(buf, 0, count)
            }
            out.toString(Charsets.UTF_8.name())
        }.orEmpty()
        val respHeaders = connection.headerFields
            .filterKeys { it != null }
            .mapKeys { it.key.lowercase(Locale.ROOT) }
            .mapValues { it.value.firstOrNull().orEmpty() }
        HttpResponseData(code, text, respHeaders)
    } finally {
        connection.disconnect()
    }
}.getOrNull()
