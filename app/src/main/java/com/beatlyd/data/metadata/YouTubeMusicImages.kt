package com.beatlyd.data.metadata

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** Lazy, anonymous public searches. Python is never started during app launch. */
internal object YouTubeMusicImages {
    private val lock = Any()
    private val cache = LinkedHashMap<String, List<ArtistPhotoOption>>()

    suspend fun search(context: Context, query: String, kind: String): List<ArtistPhotoOption> =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val key = kind + ":" + query.trim().lowercase()
                cache[key]?.let { return@synchronized it }
                val result = runCatching {
                    if (!Python.isStarted()) Python.start(AndroidPlatform(context.applicationContext))
                    val raw = Python.getInstance().getModule("beatlyd_music")
                        .callAttr("search_images", query, kind).toString()
                    val rows = JSONArray(raw)
                    (0 until rows.length()).mapNotNull { index ->
                        val row = rows.optJSONObject(index) ?: return@mapNotNull null
                        val url = row.optString("url").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                        ArtistPhotoOption(row.optString("name"), url, "YouTube Music")
                    }
                }.getOrDefault(emptyList())
                if (result.isNotEmpty()) {
                    if (cache.size >= 64) cache.remove(cache.keys.first())
                    cache[key] = result
                }
                result
            }
        }
}
