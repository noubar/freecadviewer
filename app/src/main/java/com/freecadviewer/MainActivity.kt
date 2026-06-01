package com.freecadviewer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.freecadviewer.file.CachedFreeCadFile
import com.freecadviewer.file.FilePickerManager
import com.freecadviewer.file.FileSelectionResult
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
            FreeCadViewerApp()
        }
    }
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
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val filePicker = remember { FilePickerManager() }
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
            onOpenFile = {
                fileError = null
                isOpeningFile = true
                filePicker.openFreeCadFile(launcher)
            },
            onOpenPrivacy = { screen = Screen.Privacy }
        )

        Screen.Privacy -> PrivacyScreen(onBack = { screen = Screen.Home })

        Screen.Viewer -> ViewerScreen(
            selectedFile = selectedFile,
            onBack = { screen = Screen.Home }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppPreview() {
    FreeCadViewerApp()
}
