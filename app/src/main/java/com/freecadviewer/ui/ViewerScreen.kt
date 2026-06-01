package com.freecadviewer.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.Alignment
import androidx.webkit.WebViewAssetLoader
import com.freecadviewer.BuildConfig
import com.freecadviewer.file.CachedFreeCadFile
import com.freecadviewer.file.FreeCadCacheManager
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

private const val LocalAssetHost = "appassets.androidplatform.net"
private const val ViewerAssetUrl = "https://$LocalAssetHost/assets/viewer/index.html"
private const val SelectedFileUrl = "https://$LocalAssetHost/selected-file/model.fcstd"
private const val BridgeName = "FreeCadViewer"
private const val LogTag = "FreeCadViewerWebView"

@Composable
fun ViewerScreen(
    selectedFile: CachedFreeCadFile?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenAnotherFile: () -> Unit
) {
    BackHandler(onBack = onBack)
    var isLoading by remember(selectedFile?.cachedFileName) { mutableStateOf(selectedFile != null) }
    var loadError by remember(selectedFile?.cachedFileName) { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedFile == null) {
                    ViewerErrorState(
                        title = "No .FCStd file selected",
                        details = "Open a local FreeCAD file to start the offline viewer.",
                        onRetry = onOpenAnotherFile,
                        retryLabel = "Open .FCStd File"
                    )
                } else if (loadError != null) {
                    ViewerErrorState(
                        title = "Could not load viewer",
                        details = loadError ?: "",
                        onRetry = {
                            onRetry()
                            loadError = null
                            isLoading = true
                            retryCount += 1
                        },
                        retryLabel = "Retry"
                    )
                } else {
                    key(selectedFile.cachedFileName, retryCount) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                val assetLoader = WebViewAssetLoader.Builder()
                                    .addPathHandler(
                                        "/assets/",
                                        WebViewAssetLoader.AssetsPathHandler(context)
                                    )
                                    .addPathHandler(
                                        "/selected-file/",
                                        SelectedFreeCadFilePathHandler(
                                            cacheDir = context.cacheDir,
                                            selectedFile = selectedFile
                                        )
                                    )
                                    .build()

                                WebView(context).apply {
                                    debugLog("Loading bundled viewer: $ViewerAssetUrl")
                                    configureOfflineViewerWebView(selectedFile)
                                    webViewClient = OfflineOnlyWebViewClient(
                                        assetLoader = assetLoader,
                                        onPageReady = { isLoading = false },
                                        onViewerLoadFailed = { message ->
                                            isLoading = false
                                            loadError = message
                                        }
                                    )
                                    webChromeClient = OfflineViewerChromeClient()
                                    loadUrl(ViewerAssetUrl)
                                }
                            },
                            update = { webView ->
                                webView.removeJavascriptInterface(BridgeName)
                                webView.addJavascriptInterface(
                                    ViewerBridge(selectedFile),
                                    BridgeName
                                )
                                if (!webView.url.toUriOrNull().isAllowedLocalUrl()) {
                                    isLoading = true
                                    webView.loadUrl(ViewerAssetUrl)
                                }
                            }
                        )
                    }
                }
            }
            ViewerTopBar(
                modifier = Modifier.align(Alignment.TopCenter),
                fileName = selectedFile?.originalDisplayName ?: "No .FCStd file selected",
                isLoading = isLoading,
                onBack = onBack,
                onOpenAnotherFile = onOpenAnotherFile
            )
        }
    }
}

@Composable
private fun ViewerTopBar(
    modifier: Modifier = Modifier,
    fileName: String,
    isLoading: Boolean,
    onBack: () -> Unit,
    onOpenAnotherFile: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    modifier = Modifier.size(36.dp),
                    contentPadding = PaddingValues(0.dp),
                    onClick = onBack
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    modifier = Modifier
                        .height(34.dp)
                        .widthIn(min = 56.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    onClick = onOpenAnotherFile
                ) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerErrorState(
    title: String,
    details: String,
    onRetry: () -> Unit,
    retryLabel: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
        Text(
            modifier = Modifier.padding(top = 12.dp),
            text = details,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.74f)
        )
        Text(
            modifier = Modifier.padding(top = 12.dp),
            text = "Some FreeCAD features may not be supported in this offline viewer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
        )
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(top = 24.dp),
            onClick = onRetry
        ) {
            Text(retryLabel)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.configureOfflineViewerWebView(selectedFile: CachedFreeCadFile?) {
    /*
     * JavaScript is enabled because the bundled FreeCAD viewer runs locally in JS.
     * Network navigation is still blocked by OfflineOnlyWebViewClient, the app has
     * no INTERNET permission, and the JS bridge exposes only the selected cached
     * file reference. It does not expose broad filesystem, network, or command APIs.
     */
    settings.javaScriptEnabled = true
    settings.cacheMode = WebSettings.LOAD_NO_CACHE
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(false)
    @Suppress("DEPRECATION")
    settings.saveFormData = false
    @Suppress("DEPRECATION")
    settings.savePassword = false
    @Suppress("DEPRECATION")
    settings.allowFileAccessFromFileURLs = false
    @Suppress("DEPRECATION")
    settings.allowUniversalAccessFromFileURLs = false

    addJavascriptInterface(ViewerBridge(selectedFile), BridgeName)
}

private class OfflineViewerChromeClient : WebChromeClient() {
    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
        if (BuildConfig.DEBUG) {
            Log.d(
                LogTag,
                "Viewer console ${consoleMessage.messageLevel()}: " +
                    "${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
            )
        }
        return true
    }
}

private class OfflineOnlyWebViewClient(
    private val assetLoader: WebViewAssetLoader,
    private val onPageReady: () -> Unit,
    private val onViewerLoadFailed: (String) -> Unit
) : WebViewClient() {
    override fun onPageFinished(view: WebView, url: String) {
        debugLog("Viewer page finished: $url")
        onPageReady()
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (request.isForMainFrame) {
            onViewerLoadFailed("The bundled local viewer page could not be opened.")
        }
    }

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        val uri = request.url
        if (uri.isAllowedLocalUrl()) return false

        debugWarn("Blocked external navigation: $uri")
        return true
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val uri = request.url
        if (uri.isAllowedLocalUrl()) {
            debugLog("Serving local WebView request: $uri")
            return assetLoader.shouldInterceptRequest(uri)
        }

        debugWarn("Blocked non-local WebView request: $uri")
        return blockedResponse()
    }

    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail
    ): Boolean {
        debugError(
            "WebView renderer stopped. didCrash=${detail.didCrash()}, " +
                "priority=${detail.rendererPriorityAtExit()}"
        )
        onViewerLoadFailed("The local viewer process stopped. Try loading the file again.")
        view.destroy()
        return true
    }

    private fun blockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}

private class ViewerBridge(
    private val selectedFile: CachedFreeCadFile?
) {
    @JavascriptInterface
    fun getSelectedFile(): String {
        val file = selectedFile ?: return JSONObject()
            .put("available", false)
            .toString()

        debugLog("JS bridge selected file requested: ${file.originalDisplayName}, ${file.sizeBytes} bytes")

        return JSONObject()
            .put("available", true)
            .put("displayName", file.originalDisplayName)
            .put("localUrl", SelectedFileUrl)
            .put("sizeBytes", file.sizeBytes)
            .toString()
    }

    @JavascriptInterface
    fun isDebugBuild(): Boolean = BuildConfig.DEBUG
}

private class SelectedFreeCadFilePathHandler(
    private val cacheDir: File,
    private val selectedFile: CachedFreeCadFile?
) : WebViewAssetLoader.PathHandler {
    private val cacheManager = FreeCadCacheManager()

    override fun handle(path: String): WebResourceResponse? {
        if (path.trimStart('/') != "model.fcstd") {
            debugWarn("Blocked unknown selected-file request: $path")
            return null
        }

        val file = selectedFile?.let { cacheManager.cachedFile(cacheDir, it.cachedFileName) }
        if (file == null || !file.isFile) {
            debugWarn("Selected .FCStd file is unavailable in private cache")
            return null
        }

        debugLog("Serving selected .FCStd from private cache: ${file.length()} bytes")

        return WebResourceResponse(
            "application/octet-stream",
            null,
            FileInputStream(file)
        )
    }
}

private fun Uri?.isAllowedLocalUrl(): Boolean {
    return this != null &&
        scheme == "https" &&
        host == LocalAssetHost &&
        (
            path?.startsWith("/assets/viewer/") == true ||
                path == "/selected-file/model.fcstd"
            )
}

private fun String?.toUriOrNull(): Uri? {
    return if (this == null) null else Uri.parse(this)
}

private fun debugLog(message: String) {
    if (BuildConfig.DEBUG) {
        Log.d(LogTag, message)
    }
}

private fun debugWarn(message: String) {
    if (BuildConfig.DEBUG) {
        Log.w(LogTag, message)
    }
}

private fun debugError(message: String) {
    if (BuildConfig.DEBUG) {
        Log.e(LogTag, message)
    }
}
