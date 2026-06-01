package com.freecadviewer.file

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.ManagedActivityResultLauncher
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.Locale
import java.util.UUID

class FilePickerManager {
    companion object {
        const val MaxFreeCadFileSizeBytes: Long = 100L * 1024L * 1024L
    }

    fun openFreeCadFile(launcher: ManagedActivityResultLauncher<Array<String>, Uri?>) {
        launcher.launch(
            arrayOf(
                "application/octet-stream",
                "*/*"
            )
        )
    }

    fun copySelectedFreeCadFile(
        contentResolver: ContentResolver,
        cacheDir: File,
        uri: Uri,
        maxFileSizeBytes: Long = MaxFreeCadFileSizeBytes
    ): FileSelectionResult {
        val metadata = readMetadata(contentResolver, uri)
        val displayName = metadata.displayName ?: uri.lastPathSegment.orEmpty()

        if (!displayName.lowercase(Locale.US).endsWith(".fcstd")) {
            return FileSelectionResult.UnsupportedExtension
        }

        metadata.sizeBytes?.let { size ->
            if (size == 0L) return FileSelectionResult.EmptyFile
            if (size > maxFileSizeBytes) return FileSelectionResult.FileTooLarge(maxFileSizeBytes)
        }

        val viewerCacheDir = File(cacheDir, "freecad-viewer").apply {
            if (!exists() && !mkdirs()) {
                return FileSelectionResult.CopyFailed
            }
        }
        val cachedFile = File(viewerCacheDir, "freecad-${UUID.randomUUID()}.fcstd")

        try {
            val bytesCopied = contentResolver.openInputStream(uri)?.use { input ->
                cachedFile.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var totalBytes = 0L

                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break

                        totalBytes += read
                        if (totalBytes > maxFileSizeBytes) {
                            cachedFile.delete()
                            return FileSelectionResult.FileTooLarge(maxFileSizeBytes)
                        }
                        output.write(buffer, 0, read)
                    }

                    totalBytes
                }
            } ?: return FileSelectionResult.CannotOpen

            if (bytesCopied == 0L) {
                cachedFile.delete()
                return FileSelectionResult.EmptyFile
            }

            return FileSelectionResult.Success(
                CachedFreeCadFile(
                    originalDisplayName = displayName,
                    cachedPath = cachedFile.absolutePath,
                    sizeBytes = bytesCopied
                )
            )
        } catch (_: FileNotFoundException) {
            cachedFile.delete()
            return FileSelectionResult.CannotOpen
        } catch (_: SecurityException) {
            cachedFile.delete()
            return FileSelectionResult.CannotOpen
        } catch (_: IOException) {
            cachedFile.delete()
            return FileSelectionResult.CopyFailed
        }
    }

    private fun readMetadata(contentResolver: ContentResolver, uri: Uri): FileMetadata {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                FileMetadata(
                    displayName = cursor.stringValue(OpenableColumns.DISPLAY_NAME),
                    sizeBytes = cursor.longValue(OpenableColumns.SIZE)?.takeIf { it >= 0L }
                )
            } ?: FileMetadata()
        } catch (_: SecurityException) {
            FileMetadata()
        }
    }

    private fun Cursor.stringValue(columnName: String): String? {
        val index = getColumnIndex(columnName)
        if (index < 0 || !moveToFirst()) return null
        return getString(index)
    }

    private fun Cursor.longValue(columnName: String): Long? {
        val index = getColumnIndex(columnName)
        if (index < 0 || !moveToFirst()) return null
        return getLong(index)
    }
}

data class CachedFreeCadFile(
    val originalDisplayName: String,
    val cachedPath: String,
    val sizeBytes: Long
)

sealed interface FileSelectionResult {
    data class Success(val file: CachedFreeCadFile) : FileSelectionResult
    data object CannotOpen : FileSelectionResult
    data class FileTooLarge(val maxFileSizeBytes: Long) : FileSelectionResult
    data object UnsupportedExtension : FileSelectionResult
    data object EmptyFile : FileSelectionResult
    data object CopyFailed : FileSelectionResult
}

private data class FileMetadata(
    val displayName: String? = null,
    val sizeBytes: Long? = null
)
