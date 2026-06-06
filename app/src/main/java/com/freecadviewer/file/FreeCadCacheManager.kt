package com.freecadviewer.file

import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class FreeCadCacheManager {
    companion object {
        private const val CacheDirectoryName = "freecad-viewer"
        private const val CacheFilePrefix = "freecad-"
        private const val CacheFileSuffix = ".fcstd"
        val OldFileAgeMillis: Long = TimeUnit.DAYS.toMillis(7)

        fun generateCacheFileName(): String {
            return "$CacheFilePrefix${UUID.randomUUID()}$CacheFileSuffix"
        }

        fun isGeneratedCacheFileName(fileName: String): Boolean {
            if (!fileName.startsWith(CacheFilePrefix) || !fileName.endsWith(CacheFileSuffix)) {
                return false
            }

            val id = fileName
                .removePrefix(CacheFilePrefix)
                .removeSuffix(CacheFileSuffix)
            return runCatching { UUID.fromString(id) }.isSuccess
        }
    }

    fun createCacheFile(cacheDir: File): File? {
        val viewerCacheDir = viewerCacheDir(cacheDir) ?: return null
        return File(viewerCacheDir, generateCacheFileName())
    }

    fun cachedFile(cacheDir: File, cachedFileName: String): File? {
        if (!isGeneratedCacheFileName(cachedFileName)) return null

        val viewerCacheDir = viewerCacheDir(cacheDir) ?: return null
        val file = File(viewerCacheDir, cachedFileName)
        return file.takeIf { it.isInside(viewerCacheDir) }
    }

    fun cacheSizeBytes(cacheDir: File): Long {
        val viewerCacheDir = existingViewerCacheDir(cacheDir) ?: return 0L
        return safeCacheFiles(viewerCacheDir).sumOf { it.length().coerceAtLeast(0L) }
    }

    fun deleteOldCachedFiles(
        cacheDir: File,
        maxAgeMillis: Long = OldFileAgeMillis,
        nowMillis: Long = System.currentTimeMillis()
    ): CacheDeletionResult {
        val viewerCacheDir = existingViewerCacheDir(cacheDir) ?: return CacheDeletionResult()
        val cutoffMillis = nowMillis - maxAgeMillis
        return deleteFiles(safeCacheFiles(viewerCacheDir).filter { it.lastModified() < cutoffMillis })
    }

    fun clearTemporaryFiles(cacheDir: File): CacheDeletionResult {
        val viewerCacheDir = existingViewerCacheDir(cacheDir) ?: return CacheDeletionResult()
        return deleteFiles(safeCacheFiles(viewerCacheDir))
    }

    private fun viewerCacheDir(cacheDir: File): File? {
        val viewerCacheDir = File(cacheDir, CacheDirectoryName)
        if (!viewerCacheDir.exists() && !viewerCacheDir.mkdirs()) {
            return null
        }
        return viewerCacheDir.takeIf { it.isDirectory && it.isInside(cacheDir) }
    }

    private fun existingViewerCacheDir(cacheDir: File): File? {
        val viewerCacheDir = File(cacheDir, CacheDirectoryName)
        return viewerCacheDir.takeIf { it.isDirectory && it.isInside(cacheDir) }
    }

    private fun safeCacheFiles(viewerCacheDir: File): List<File> {
        return viewerCacheDir.listFiles()
            ?.filter { it.isFile && isGeneratedCacheFileName(it.name) && it.isInside(viewerCacheDir) }
            .orEmpty()
    }

    private fun deleteFiles(files: List<File>): CacheDeletionResult {
        var deletedFiles = 0
        var deletedBytes = 0L
        var failedFiles = 0

        files.forEach { file ->
            val length = file.length().coerceAtLeast(0L)
            if (file.delete()) {
                deletedFiles += 1
                deletedBytes += length
            } else if (file.exists()) {
                failedFiles += 1
            }
        }

        return CacheDeletionResult(
            deletedFiles = deletedFiles,
            deletedBytes = deletedBytes,
            failedFiles = failedFiles
        )
    }

    private fun File.isInside(parent: File): Boolean {
        return runCatching {
            val parentPath = parent.canonicalFile.toPath()
            canonicalFile.toPath().startsWith(parentPath)
        }.getOrDefault(false)
    }
}

data class CacheDeletionResult(
    val deletedFiles: Int = 0,
    val deletedBytes: Long = 0L,
    val failedFiles: Int = 0
) {
    val hasFailures: Boolean = failedFiles > 0
}
