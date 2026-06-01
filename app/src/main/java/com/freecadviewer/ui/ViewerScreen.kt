package com.freecadviewer.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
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
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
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
                    webViewClient = OfflineOnlyWebViewClient(assetLoader)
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
                    webView.loadUrl(ViewerAssetUrl)
                }
            }
        )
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
    private val assetLoader: WebViewAssetLoader
) : WebViewClient() {
    override fun onPageFinished(view: WebView, url: String) {
        debugLog("Viewer page finished: $url")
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
