package com.freecadviewer.file

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class RecentFileStore(context: Context) {
    companion object {
        private const val PreferencesName = "recent_freecad_files"
        private const val RecentFilesKey = "files"
        private const val MaxRecentFiles = 10
    }

    private val preferences = context.applicationContext.getSharedPreferences(
        PreferencesName,
        Context.MODE_PRIVATE
    )

    fun load(): List<RecentFreeCadFile> {
        val raw = preferences.getString(RecentFilesKey, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val displayName = item.optString("displayName").takeIf { it.isNotBlank() }
                        ?: continue
                    val cachedFileName = item.optString("cachedFileName").takeIf { it.isNotBlank() }
                        ?: continue
                    val sizeBytes = item.optLong("sizeBytes", 0L)
                    val openedAtMillis = item.optLong("openedAtMillis", 0L)
                    add(
                        RecentFreeCadFile(
                            originalDisplayName = displayName,
                            cachedFileName = cachedFileName,
                            sizeBytes = sizeBytes,
                            openedAtMillis = openedAtMillis
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(file: CachedFreeCadFile) {
        val next = listOf(file.toRecentFile()) +
            load().filterNot { it.cachedFileName == file.cachedFileName }

        save(next.take(MaxRecentFiles))
    }

    fun remove(cachedFileName: String) {
        save(load().filterNot { it.cachedFileName == cachedFileName })
    }

    fun clear() {
        preferences.edit().remove(RecentFilesKey).apply()
    }

    fun pruneUnavailable(cacheManager: FreeCadCacheManager, cacheDir: java.io.File): List<RecentFreeCadFile> {
        val available = load().filter { recent ->
            cacheManager.cachedFile(cacheDir, recent.cachedFileName)?.isFile == true
        }
        save(available)
        return available
    }

    private fun save(files: List<RecentFreeCadFile>) {
        val array = JSONArray()
        files.take(MaxRecentFiles).forEach { file ->
            array.put(
                JSONObject()
                    .put("displayName", file.originalDisplayName)
                    .put("cachedFileName", file.cachedFileName)
                    .put("sizeBytes", file.sizeBytes)
                    .put("openedAtMillis", file.openedAtMillis)
            )
        }
        preferences.edit().putString(RecentFilesKey, array.toString()).apply()
    }

    private fun CachedFreeCadFile.toRecentFile(): RecentFreeCadFile {
        return RecentFreeCadFile(
            originalDisplayName = originalDisplayName,
            cachedFileName = cachedFileName,
            sizeBytes = sizeBytes,
            openedAtMillis = System.currentTimeMillis()
        )
    }
}

data class RecentFreeCadFile(
    val originalDisplayName: String,
    val cachedFileName: String,
    val sizeBytes: Long,
    val openedAtMillis: Long
) {
    fun toCachedFile(): CachedFreeCadFile {
        return CachedFreeCadFile(
            originalDisplayName = originalDisplayName,
            cachedFileName = cachedFileName,
            sizeBytes = sizeBytes
        )
    }
}
