package com.freecadviewer.ui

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
import com.freecadviewer.file.CachedFreeCadFile

private const val ViewerAssetUrl = "file:///android_asset/viewer/index.html"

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
                    WebView(context).apply {
                        webViewClient = WebViewClient()
                        settings.javaScriptEnabled = true
                        settings.allowFileAccess = true
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        loadUrl(ViewerAssetUrl)
                    }
                },
                update = { webView ->
                    if (webView.url != ViewerAssetUrl) {
                        webView.loadUrl(ViewerAssetUrl)
                    }
                }
            )
        }
    }
}
