package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun RemoteManagementDialog(onDismiss: () -> Unit) {
    var isServerRunning by remember { mutableStateOf(false) }
    val serverUrl = "ftp://192.168.1.15:2121"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.remote_management))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = appString(R.string.remote_desc),
                    style = MaterialTheme.typography.bodyMedium
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isServerRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = if (isServerRunning) appString(R.string.ftp_status_running) else appString(R.string.ftp_status_stopped),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isServerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (isServerRunning) {
                            Text(text = appStringFormat(R.string.ftp_url_fmt, serverUrl), style = MaterialTheme.typography.bodyMedium)
                            Text(text = appString(R.string.ftp_credentials), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Button(
                    onClick = { isServerRunning = !isServerRunning },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = if (isServerRunning) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isServerRunning) appString(R.string.ftp_stop) else appString(R.string.ftp_start))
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
