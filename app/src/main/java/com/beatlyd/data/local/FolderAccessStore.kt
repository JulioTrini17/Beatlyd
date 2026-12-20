package com.beatlyd.data.local

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

data class MusicFolderRule(
    val uri: Uri,
    val displayPath: String,
    val pathKey: String,
    val excluded: Boolean,
)

class FolderAccessStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("beatlyd_folders", Context.MODE_PRIVATE)

    fun add(uri: Uri) {
        val folders = preferences.getStringSet(KEY_FOLDERS, emptySet()).orEmpty().toMutableSet()
        folders += uri.toString()
        preferences.edit().putStringSet(KEY_FOLDERS, folders).apply()
    }

    fun all(): List<Uri> = preferences.getStringSet(KEY_FOLDERS, emptySet()).orEmpty().map(Uri::parse)

    fun rules(): List<MusicFolderRule> = buildList {
        all().forEach { uri ->
            val path = documentPath(uri)
            add(MusicFolderRule(uri, path.second, path.first, excluded = false))
        }
        excludedUris().forEach { uri ->
            val path = documentPath(uri)
            add(MusicFolderRule(uri, path.second, path.first, excluded = true))
        }
    }.distinctBy { it.excluded to it.pathKey }

    fun addExcluded(uri: Uri) {
        val values = preferences.getStringSet(KEY_EXCLUDED, emptySet()).orEmpty().toMutableSet()
        values += uri.toString()
        preferences.edit().putStringSet(KEY_EXCLUDED, values).apply()
    }

    fun excludedUris(): List<Uri> = preferences.getStringSet(KEY_EXCLUDED, emptySet()).orEmpty().map(Uri::parse)

    fun excludedPathKeys(): List<String> = excludedUris().map { documentPath(it).first }

    fun pathKey(uri: Uri): String = documentPath(uri).first

    fun lastScannedFolderModified(uri: Uri): Long = preferences.getLong(folderModifiedKey(uri), 0L)

    fun saveFolderModified(uri: Uri, modifiedAt: Long) {
        if (modifiedAt > 0L) preferences.edit().putLong(folderModifiedKey(uri), modifiedAt).apply()
    }

    fun remove(uri: Uri, excluded: Boolean) {
        val key = if (excluded) KEY_EXCLUDED else KEY_FOLDERS
        val values = preferences.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        values.remove(uri.toString())
        preferences.edit().putStringSet(key, values).apply()
    }

    private fun documentPath(uri: Uri): Pair<String, String> {
        val id = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull().orEmpty()
        val raw = id.replace(':', '/').replace('\\', '/').split('/').filter(String::isNotBlank)
        val key = raw.joinToString("/") { it.lowercase() }
        val display = raw.drop(1).joinToString("/").ifBlank { "Almacenamiento" }
        return key to display
    }

    private fun folderModifiedKey(uri: Uri): String = "folder_modified_${uri.toString().hashCode()}"

    private companion object {
        const val KEY_FOLDERS = "tree_uris"
        const val KEY_EXCLUDED = "excluded_tree_uris"
    }
}
