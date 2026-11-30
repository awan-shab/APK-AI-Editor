package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.R

data class AppInfo(val name: String, val packageName: String, val version: String, val size: String)

@Composable
fun ExtractApkDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var extractedAppName by remember { mutableStateOf<String?>(null) }
    val installedApps = remember {
        listOf(
            AppInfo("Awan Editor", "com.aistudio.awaneditor.abc", "v1.0", "12.4 MB"),
            AppInfo("Google Chrome", "com.android.chrome", "v120.0", "85.2 MB"),
            AppInfo("WhatsApp Messenger", "com.whatsapp", "v2.24.1", "48.0 MB"),
            AppInfo("Telegram", "org.telegram.messenger", "v10.5", "56.3 MB"),
            AppInfo("YouTube", "com.google.android.youtube", "v19.1", "92.1 MB"),
            AppInfo("Spotify", "com.spotify.music", "v8.9", "64.0 MB")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GetApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.extract_apk))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                extractedAppName?.let { appName ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = AppStrings.getRes(R.string.extracted_success_fmt, context, appLanguage, appName),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Text(
                    text = appString(R.string.extract_apk_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(installedApps) { app ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = app.name, style = MaterialTheme.typography.titleSmall)
                                    Text(text = app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(text = "${app.version} • ${app.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { extractedAppName = app.name }) {
                                    Icon(Icons.Default.Save, contentDescription = appString(R.string.extract_action))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.close))
            }
        }
    )
}
