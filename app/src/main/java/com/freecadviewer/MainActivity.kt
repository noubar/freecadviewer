package com.freecadviewer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.freecadviewer.file.CacheDeletionResult
import com.freecadviewer.file.CachedFreeCadFile
import com.freecadviewer.file.FilePickerManager
import com.freecadviewer.file.FileSelectionResult
import com.freecadviewer.file.FreeCadCacheManager
import com.freecadviewer.file.RecentFileStore
import com.freecadviewer.file.RecentFreeCadFile
import com.freecadviewer.ui.HomeScreen
import com.freecadviewer.ui.PrivacyScreen
import com.freecadviewer.ui.ViewerScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FreeCadViewerTheme {
                FreeCadViewerApp()
            }
        }
    }
}

private val LightColors = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF1F5F7A),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = androidx.compose.ui.graphics.Color(0xFF455A64),
    background = androidx.compose.ui.graphics.Color(0xFFF7F9FA),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE7EEF2),
    outline = androidx.compose.ui.graphics.Color(0xFFB8C4CC),
    error = androidx.compose.ui.graphics.Color(0xFFB42318)
)

private val DarkColors = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF7DB7D0),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF082A36),
    secondary = androidx.compose.ui.graphics.Color(0xFFA7C2CD),
    background = androidx.compose.ui.graphics.Color(0xFF101418),
    surface = androidx.compose.ui.graphics.Color(0xFF171D21),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF243039),
    outline = androidx.compose.ui.graphics.Color(0xFF52636D),
    error = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
)

@Composable
private fun FreeCadViewerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

private enum class Screen {
    Home,
    Privacy,
    Viewer
}

@Composable
fun FreeCadViewerApp() {
    var screen by remember { mutableStateOf(Screen.Home) }
    var selectedFile by remember { mutableStateOf<CachedFreeCadFile?>(null) }
    var isOpeningFile by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var cacheSizeText by remember { mutableStateOf("0 B") }
    var cacheMessage by remember { mutableStateOf<String?>(null) }
    var isClearingCache by remember { mutableStateOf(false) }
    var recentFiles by remember { mutableStateOf<List<RecentFreeCadFile>>(emptyList()) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val cacheManager = remember { FreeCadCacheManager() }
    val filePicker = remember { FilePickerManager(cacheManager) }
    val recentFileStore = remember(context) { RecentFileStore(context) }

    fun refreshCacheSize() {
        coroutineScope.launch {
            val sizeBytes = withContext(Dispatchers.IO) {
                cacheManager.cacheSizeBytes(context.cacheDir)
            }
            cacheSizeText = formatBytes(sizeBytes)
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            cacheManager.deleteOldCachedFiles(context.cacheDir)
        }
        recentFiles = withContext(Dispatchers.IO) {
            recentFileStore.pruneUnavailable(cacheManager, context.cacheDir)
        }
        cacheSizeText = formatBytes(
            withContext(Dispatchers.IO) {
                cacheManager.cacheSizeBytes(context.cacheDir)
            }
        )
    }

    LaunchedEffect(screen) {
        if (screen == Screen.Privacy) {
            cacheMessage = null
            cacheSizeText = formatBytes(
                withContext(Dispatchers.IO) {
                    cacheManager.cacheSizeBytes(context.cacheDir)
                }
            )
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            isOpeningFile = false
            return@rememberLauncherForActivityResult
        }

        isOpeningFile = true
        fileError = null
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                filePicker.copySelectedFreeCadFile(
                    contentResolver = context.contentResolver,
                    cacheDir = context.cacheDir,
                    uri = uri
                )
            }

            isOpeningFile = false
            when (result) {
                is FileSelectionResult.Success -> {
                    selectedFile = result.file
                    withContext(Dispatchers.IO) {
                        recentFileStore.add(result.file)
                    }
                    recentFiles = withContext(Dispatchers.IO) {
                        recentFileStore.pruneUnavailable(cacheManager, context.cacheDir)
                    }
                    refreshCacheSize()
                    screen = Screen.Viewer
                }

                FileSelectionResult.CannotOpen -> {
                    fileError = "That file could not be opened. Choose a local FreeCAD .FCStd file you have access to."
                }

                FileSelectionResult.CopyFailed -> {
                    fileError = "The file could not be copied into private app storage. Please try again."
                }

                FileSelectionResult.EmptyFile -> {
                    fileError = "That .FCStd file is empty. Choose a valid FreeCAD file."
                }

                is FileSelectionResult.FileTooLarge -> {
                    fileError = "That .FCStd file is too large for this MVP. The current limit is ${result.maxFileSizeBytes / 1024 / 1024} MB."
                }

                FileSelectionResult.UnsupportedExtension -> {
                    fileError = "Unsupported file type. This MVP opens FreeCAD .FCStd files only."
                }
            }
        }
    }

    when (screen) {
        Screen.Home -> HomeScreen(
            isOpeningFile = isOpeningFile,
            errorMessage = fileError,
            recentFiles = recentFiles,
            onOpenFile = {
                fileError = null
                isOpeningFile = true
                filePicker.openFreeCadFile(launcher)
            },
            onOpenRecentFile = { recentFile ->
                fileError = null
                coroutineScope.launch {
                    val cachedFileExists = withContext(Dispatchers.IO) {
                        cacheManager.cachedFile(context.cacheDir, recentFile.cachedFileName)?.isFile == true
                    }
                    if (cachedFileExists) {
                        selectedFile = recentFile.toCachedFile()
                        withContext(Dispatchers.IO) {
                            recentFileStore.add(selectedFile!!)
                        }
                        recentFiles = withContext(Dispatchers.IO) {
                            recentFileStore.pruneUnavailable(cacheManager, context.cacheDir)
                        }
                        screen = Screen.Viewer
                    } else {
                        withContext(Dispatchers.IO) {
                            recentFileStore.remove(recentFile.cachedFileName)
                        }
                        recentFiles = withContext(Dispatchers.IO) {
                            recentFileStore.pruneUnavailable(cacheManager, context.cacheDir)
                        }
                        fileError = "That temporary copy is no longer available. Open the .FCStd file again from local storage."
                    }
                }
            },
            onOpenPrivacy = { screen = Screen.Privacy }
        )

        Screen.Privacy -> PrivacyScreen(
            cacheSizeText = cacheSizeText,
            isClearingCache = isClearingCache,
            cacheMessage = cacheMessage,
            onClearTemporaryFiles = {
                isClearingCache = true
                cacheMessage = null
                coroutineScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        cacheManager.clearTemporaryFiles(context.cacheDir)
                    }

                    selectedFile = null
                    withContext(Dispatchers.IO) {
                        recentFileStore.clear()
                    }
                    recentFiles = emptyList()
                    cacheSizeText = formatBytes(
                        withContext(Dispatchers.IO) {
                            cacheManager.cacheSizeBytes(context.cacheDir)
                        }
                    )
                    cacheMessage = result.toUserMessage()
                    isClearingCache = false
                }
            },
            onBack = { screen = Screen.Home }
        )

        Screen.Viewer -> ViewerScreen(
            selectedFile = selectedFile,
            onBack = { screen = Screen.Home },
            onRetry = {
                selectedFile = selectedFile?.copy()
            },
            onOpenAnotherFile = {
                fileError = null
                isOpeningFile = true
                filePicker.openFreeCadFile(launcher)
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppPreview() {
    FreeCadViewerTheme {
        FreeCadViewerApp()
    }
}

private fun CacheDeletionResult.toUserMessage(): String {
    return if (hasFailures) {
        "Some temporary files could not be deleted. You can try again later."
    } else if (deletedFiles == 0) {
        "No temporary files to clear."
    } else {
        "Cleared $deletedFiles temporary file(s), freeing ${formatBytes(deletedBytes)}."
    }
}

private fun formatBytes(bytes: Long): String {
    val units = listOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex += 1
    }

    return if (unitIndex == 0) {
        "${bytes.coerceAtLeast(0L)} ${units[unitIndex]}"
    } else {
        String.format(java.util.Locale.US, "%.1f %s", value, units[unitIndex])
    }
}
