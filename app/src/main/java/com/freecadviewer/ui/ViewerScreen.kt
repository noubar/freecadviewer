package com.freecadviewer.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.freecadviewer.file.CachedFreeCadFile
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
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = selectedFile?.let {
                    "${it.originalDisplayName} copied to private cache"
                } ?: "No .FCStd file selected",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
            )
            if (selectedFile != null) {
                Text(
                    text = "Cached reference: ${selectedFile.cachedPath}",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f)
                )
            }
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
                            SelectedFreeCadFilePathHandler(selectedFile)
                        )
                        .build()

                    WebView(context).apply {
                        configureOfflineViewerWebView(selectedFile)
                        webViewClient = OfflineOnlyWebViewClient(assetLoader)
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

private class OfflineOnlyWebViewClient(
    private val assetLoader: WebViewAssetLoader
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        val uri = request.url
        if (uri.isAllowedLocalUrl()) return false

        Log.w(LogTag, "Blocked external navigation: $uri")
        return true
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val uri = request.url
        if (uri.isAllowedLocalUrl()) {
            return assetLoader.shouldInterceptRequest(uri)
        }

        Log.w(LogTag, "Blocked non-local WebView request: $uri")
        return blockedResponse()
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

        return JSONObject()
            .put("available", true)
            .put("displayName", file.originalDisplayName)
            .put("localUrl", SelectedFileUrl)
            .put("sizeBytes", file.sizeBytes)
            .toString()
    }
}

private class SelectedFreeCadFilePathHandler(
    private val selectedFile: CachedFreeCadFile?
) : WebViewAssetLoader.PathHandler {
    override fun handle(path: String): WebResourceResponse? {
        if (path != "model.fcstd") {
            Log.w(LogTag, "Blocked unknown selected-file request: $path")
            return null
        }

        val file = selectedFile?.let { File(it.cachedPath) }
        if (file == null || !file.isFile) {
            Log.w(LogTag, "Selected .FCStd file is unavailable in private cache")
            return null
        }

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
