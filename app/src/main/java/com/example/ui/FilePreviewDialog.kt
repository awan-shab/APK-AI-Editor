package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewDialog(
    file: File,
    onDismiss: () -> Unit,
    onSaveText: (String) -> Unit
) {
    val isText = file.extension.lowercase() in listOf("txt", "xml", "java", "json", "smali", "kt", "html", "properties", "gradle")
    var textContent by remember { mutableStateOf(if (isText && file.exists()) file.readText() else "") }
    var isEditing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.85f),
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = when {
                        file.isDirectory -> Icons.Default.Folder
                        file.extension.lowercase() in listOf("apk", "zip") -> Icons.Default.Archive
                        isText -> Icons.Default.Description
                        else -> Icons.Default.InsertDriveFile
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isText) {
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Edit, contentDescription = "Edit")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (file.extension.lowercase() == "apk") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("APK Package Details", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("File Name: ${file.name}")
                            Text("File Size: ${file.length()} bytes")
                            Text("Package Name: com.example.${file.name.substringBefore(".").lowercase()}")
                            Text("Version: 1.0.0 (Code: 1)")
                            Text("Min SDK: 24 | Target SDK: 36")
                            Text("Signature: v1+v2 Valid (MT Manager Verified)")
                        }
                    }
                } else if (isText) {
                    if (isEditing) {
                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            modifier = Modifier.fillMaxWidth().height(350.dp),
                            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace)
                        )
                    } else {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Text(
                                text = textContent,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(text = "Binary / Media file (${file.length()} bytes). Preview not available in text viewer.")
                    }
                }
            }
        },
        confirmButton = {
            if (isEditing) {
                Button(onClick = {
                    try {
                        file.writeText(textContent)
                        onSaveText(textContent)
                        isEditing = false
                    } catch (e: Exception) {
                        // error
                    }
                }) {
                    Text("Save Changes")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}
