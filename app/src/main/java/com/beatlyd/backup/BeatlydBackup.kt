package com.beatlyd.backup

import android.content.Context
import androidx.room.withTransaction
import com.beatlyd.data.local.BeatlydDatabase
import com.beatlyd.data.local.entity.PlaylistEntity
import com.beatlyd.data.local.entity.PlaylistSongCrossRef
import com.beatlyd.data.local.entity.ListeningSessionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

object BeatlydBackup {
    private val stores = listOf("beatlyd_home", "beatlyd_library", "beatlyd_navigation", "beatlyd_player_style", "beatlyd_sort", "beatlyd_theme", "beatlyd_user", "beatlyd_layout", "player_settings", "artist_detail_sort", "beatlyd_images")
    private fun key(uri: String, path: String?) = path?.takeIf { it.isNotBlank() } ?: uri

    suspend fun write(context: Context, output: OutputStream) {
        val db = BeatlydDatabase.create(context)
        val root = db.withTransaction {
            val songs = db.songDao().allSongsRaw().associateBy { it.id }
            val playlists = JSONArray()
            for (p in db.playlistDao().allPlaylists()) {
                val tracks = JSONArray()
                for (s in db.playlistDao().listSongsInOrder(p.id)) tracks.put(key(s.contentUri, s.sourcePathKey))
                playlists.put(JSONObject().put("name", p.name).put("created", p.createdAtEpochMs).put("tracks", tracks))
            }
            val history = JSONArray()
            for (session in db.listeningSessionDao().allSessions()) {
                val song = songs[session.songId] ?: continue
                history.put(JSONObject().put("song", key(song.contentUri, song.sourcePathKey))
                    .put("started", session.startedAtEpochMs).put("millis", session.listenedMillis))
            }
            JSONObject().put("format", "Beatlyd").put("version", 1).put("playlists", playlists).put("history", history)
        }
        val settings = JSONObject()
        for (store in stores) {
            val obj = JSONObject()
            for ((name, value) in context.getSharedPreferences(store, Context.MODE_PRIVATE).all) {
                if (listOf("token", "apikey", "api_key", "password", "secret", "credential", "cookie", "sp_dc", "vault", "youtube_key").any { name.contains(it, true) }) continue
                val type = when (value) {
                    is Boolean -> "boolean"
                    is Int -> "int"
                    is Long -> "long"
                    is Float -> "float"
                    is String -> "string"
                    is Set<*> -> "set"
                    else -> continue
                }
                val data = if (value is Set<*>) JSONArray(value.filterIsInstance<String>()) else value
                obj.put(name, JSONObject().put("type", type).put("value", data))
            }
            settings.put(store, obj)
        }
        root.put("settings", settings)
        output.write(root.toString().toByteArray(Charsets.UTF_8))
    }

    data class Result(val playlists: Int, val sessions: Int, val missing: Int)
    fun read(input: InputStream): JSONObject {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= 32 * 1024 * 1024) { "La copia supera el tamaño admitido" }
            output.write(buffer, 0, count)
        }
        val bytes = output.toByteArray()
        return JSONObject(bytes.toString(Charsets.UTF_8)).also {
            require(it.optString("format") == "Beatlyd" && it.optInt("version") == 1) { "Formato de copia no compatible" }
        }
    }

    suspend fun restore(context: Context, root: JSONObject): Result {
        require(root.optString("format") == "Beatlyd" && root.optInt("version") == 1)
        val db = BeatlydDatabase.create(context)
        var lists = 0
        var sessions = 0
        var missing = 0
        db.withTransaction {
            val songs = db.songDao().allSongsRaw().associateBy { key(it.contentUri, it.sourcePathKey) }
            val existing = db.playlistDao().allPlaylists().map { it.name }.toMutableSet()
            val playlists = root.optJSONArray("playlists") ?: JSONArray()
            for (i in 0 until playlists.length()) {
                val p = playlists.getJSONObject(i)
                val name = p.getString("name")
                var uniqueName = name
                var suffix = 1
                while (!existing.add(uniqueName)) { uniqueName = "$name (copia $suffix)"; suffix++ }
                val now = System.currentTimeMillis()
                val id = db.playlistDao().insert(PlaylistEntity(name = uniqueName, createdAtEpochMs = p.optLong("created", now), updatedAtEpochMs = now))
                val tracks = p.optJSONArray("tracks") ?: JSONArray()
                val refs = mutableListOf<PlaylistSongCrossRef>()
                for (j in 0 until tracks.length()) {
                    val song = songs[tracks.getString(j)]
                    if (song == null) missing++ else refs.add(PlaylistSongCrossRef(id, song.id, refs.size, now))
                }
                db.playlistDao().addSongs(refs)
                lists++
            }
            val existingSessions = db.listeningSessionDao().allSessions().map { it.songId to it.startedAtEpochMs }.toMutableSet()
            val history = root.optJSONArray("history") ?: JSONArray()
            val restoredSongs = mutableSetOf<Long>()
            for (i in 0 until history.length()) {
                val h = history.getJSONObject(i)
                val song = songs[h.getString("song")]
                if (song == null) { missing++; continue }
                val started = h.getLong("started")
                if (existingSessions.add(song.id to started)) {
                    db.listeningSessionDao().insert(ListeningSessionEntity(songId = song.id, startedAtEpochMs = started, listenedMillis = h.optLong("millis").coerceAtLeast(0)))
                    sessions++
                    restoredSongs.add(song.id)
                }
            }
            restoredSongs.forEach { db.songDao().reconcileListeningHistory(it) }
        }
        val settings = root.optJSONObject("settings")
        if (settings != null) for (store in stores) {
            val obj = settings.optJSONObject(store) ?: continue
            val editor = context.getSharedPreferences(store, Context.MODE_PRIVATE).edit()
            for (name in obj.keys()) {
                if (listOf("token", "apikey", "api_key", "password", "secret", "credential", "cookie", "sp_dc", "vault", "youtube_key").any { name.contains(it, true) }) continue
                val item = obj.optJSONObject(name) ?: continue
                when (item.optString("type")) {
                    "boolean" -> editor.putBoolean(name, item.optBoolean("value"))
                    "int" -> editor.putInt(name, item.optInt("value"))
                    "long" -> editor.putLong(name, item.optLong("value"))
                    "float" -> editor.putFloat(name, item.optDouble("value").toFloat())
                    "string" -> editor.putString(name, item.optString("value"))
                    "set" -> item.optJSONArray("value")?.let { a -> editor.putStringSet(name, (0 until a.length()).map { a.getString(it) }.toSet()) }
                }
            }
            editor.commit()
        }
        return Result(lists, sessions, missing)
    }
}
