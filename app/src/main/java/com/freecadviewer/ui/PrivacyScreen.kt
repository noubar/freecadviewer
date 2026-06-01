package com.freecadviewer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyScreen(
    cacheSizeText: String,
    isClearingCache: Boolean,
    cacheMessage: String?,
    onClearTemporaryFiles: () -> Unit,
    onBack: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Privacy",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(20.dp))
            PrivacyLine("Files stay on this device and are opened from local storage.")
            PrivacyLine("The app declares no internet permission.")
            PrivacyLine("The app declares no analytics, ads, crash reporting, remote config, or tracking SDKs.")
            PrivacyLine("No account login is required.")
            PrivacyLine("Temporary files are local only and are not uploaded anywhere.")
            PrivacyLine("Temporary copied files are stored only inside this app's private storage.")
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Temporary file cache: $cacheSizeText",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !isClearingCache,
                onClick = onClearTemporaryFiles
            ) {
                Text(if (isClearingCache) "Clearing..." else "Clear temporary files")
            }
            cacheMessage?.let { message ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.74f)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onBack
            ) {
                Text("Back")
            }
        }
    }
}

@Composable
private fun PrivacyLine(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(vertical = 6.dp),
        style = MaterialTheme.typography.bodyLarge
    )
}
