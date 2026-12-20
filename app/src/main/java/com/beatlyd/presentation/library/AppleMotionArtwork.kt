package com.beatlyd.presentation.library

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/** Small optional adapter for the Apple animated artwork community API; local art remains the fallback. */
internal object AppleMotionArtworkClient {
    private const val ENDPOINT = "https://artwork.m8tec.top/api/v1/artwork/search"
    private const val PREFS = "apple_motion_artwork_cache_v2"

    fun findCached(context: Context, artist: String, album: String, preferTall: Boolean = false): String? {
        val key = key(artist, album)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val until = prefs.getLong("$key.expiry", 0L)
        if (until < System.currentTimeMillis()) return null
        val tall = if (preferTall) prefs.getString("$key.url_tall", null)?.takeIf(String::isNotBlank) else null
        return tall ?: prefs.getString("$key.url", null)?.takeIf(String::isNotBlank)
    }

    suspend fun lookup(context: Context, artist: String, album: String): String? =
        lookupUrl(context, artist, album, preferTall = false)

    suspend fun lookupUrl(
        context: Context,
        artist: String,
        album: String,
        preferTall: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        if (artist.isBlank() || album.isBlank()) return@withContext null
        val safeContext = context.applicationContext
        val prefs = safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cacheKey = key(artist, album)
        val expiry = prefs.getLong("$cacheKey.expiry", 0L)
        if (expiry > System.currentTimeMillis()) {
            val cachedTall = if (preferTall) prefs.getString("$cacheKey.url_tall", null)?.takeIf(String::isNotBlank) else null
            return@withContext cachedTall ?: prefs.getString("$cacheKey.url", null)?.takeIf(String::isNotBlank)
        }
        val query = "artist=${encode(artist)}&album=${encode(album)}"
        val connection = (URL("$ENDPOINT?$query").openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_000
            readTimeout = 4_500
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Beatlyd/0.2 (Android local music player)")
        }
        val result: Pair<String?, String?> = try {
            connection.connect()
            if (connection.responseCode !in 200..299) null to null
            else connection.inputStream.use { stream ->
                val body = stream.bufferedReader().use { it.readText().take(1_500_000) }
                extractVideoUrls(JSONObject(body))
            }
        } catch (_: Exception) {
            null to null
        } finally {
            connection.disconnect()
        }
        val (squareUrl, tallUrl) = result
        val hasAny = !squareUrl.isNullOrBlank() || !tallUrl.isNullOrBlank()
        // Retry misses after 5 minutes; successful artwork is cached for a week.
        val cacheDuration = if (!hasAny) 5 * 60 * 1000L else 7 * 24 * 60 * 60 * 1000L
        prefs.edit()
            .putString("$cacheKey.url", squareUrl)
            .putString("$cacheKey.url_tall", tallUrl)
            .putLong("$cacheKey.expiry", System.currentTimeMillis() + cacheDuration)
            .apply()
        if (preferTall) (tallUrl ?: squareUrl) else (squareUrl ?: tallUrl)
    }

    private fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
    private fun key(artist: String, album: String): String = MessageDigest.getInstance("SHA-256")
        .digest("${artist.trim().lowercase()}|${album.trim().lowercase()}".toByteArray())
        .take(16).joinToString("") { "%02x".format(it) }

    private fun extractVideoUrls(root: JSONObject): Pair<String?, String?> {
        val explicitUrl = root.optString("url").takeIf { it.startsWith("https://") }
        val explicitTall = root.optString("url_tall").takeIf { it.startsWith("https://") }
        if (explicitUrl != null || explicitTall != null) {
            return (explicitUrl ?: explicitTall) to (explicitTall ?: explicitUrl)
        }
        val candidates = ArrayList<String>()
        fun visit(value: Any?) {
            when (value) {
                is JSONObject -> {
                    val iterator = value.keys()
                    while (iterator.hasNext()) {
                        val key = iterator.next()
                        val child = value.opt(key)
                        if (child is String && key.contains(Regex("video|motion|stream|hls|m3u8|mp4", RegexOption.IGNORE_CASE))) candidates += child
                        visit(child)
                    }
                }
                is JSONArray -> for (index in 0 until value.length()) visit(value.opt(index))
                is String -> if (value.startsWith("http", true) && value.contains(Regex("\\.(m3u8|mp4|webm)(?:[?#]|$)", RegexOption.IGNORE_CASE))) candidates += value
            }
        }
        visit(root)
        val first = candidates.firstOrNull { it.startsWith("https://") && it.contains(Regex("\\.(m3u8|mp4|webm)(?:[?#]|$)", RegexOption.IGNORE_CASE)) }
        return first to first
    }
}

@Composable
internal fun AppleMotionArtwork(
    artist: String,
    album: String,
    fallbackSourceUri: String?,
    fallbackArtworkUri: String?,
    modifier: Modifier = Modifier,
    showStaticCoverWhenUnavailable: Boolean = false,
    onMotionAvailability: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var motionUrl by remember(artist, album) { mutableStateOf(AppleMotionArtworkClient.findCached(context, artist, album)) }
    SideEffect { onMotionAvailability(!motionUrl.isNullOrBlank()) }
    LaunchedEffect(artist, album) {
        motionUrl = AppleMotionArtworkClient.lookup(context, artist, album)
        onMotionAvailability(!motionUrl.isNullOrBlank())
    }
    Box(modifier.background(Color(0xFF101116))) {
        val url = motionUrl
        if (url.isNullOrBlank()) {
            if (showStaticCoverWhenUnavailable) {
                SongArtwork(fallbackSourceUri, fallbackArtworkUri, Modifier.fillMaxSize(), thumbnailPx = 768)
            } else {
                SongArtwork(fallbackSourceUri, fallbackArtworkUri, Modifier.fillMaxSize().blur(30.dp))
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xC90A0B0F)))))
            }
        } else {
            CanvasLoopVideoSurface(
                url = url,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
