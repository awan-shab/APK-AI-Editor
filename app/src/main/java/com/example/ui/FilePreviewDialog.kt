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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewDialog(
    file: File,
    onDismiss: () -> Unit,
    onSaveText: (String) -> Unit,
    onOpenInFlowchart: ((File) -> Unit)? = null,
    onOpenInConditionalFlowchart: ((File) -> Unit)? = null,
    onOpenInApkInfo: ((File) -> Unit)? = null
) {
    val ext = file.extension.lowercase(Locale.US)
    val mediaKind = detectMediaKind(ext)
    val isMedia = mediaKind != MediaKind.OTHER

    // Always launch the full dedicated MediaPlayerDialog for pictures, videos, and audio
    if (isMedia) {
        MediaPlayerDialog(
            initialFile = file,
            onDismiss = onDismiss
        )
        return
    }

    // Launch screenshot-style APK summary & actions dialog when clicking an .apk file
    if (ext == "apk") {
        ApkFileActionDialog(
            file = file,
            onDismiss = onDismiss,
            onOpenInFlowchart = onOpenInFlowchart,
            onOpenInConditionalFlowchart = onOpenInConditionalFlowchart,
            onOpenInApkInfo = onOpenInApkInfo
        )
        return
    }

    val isText = ext in listOf("txt", "xml", "java", "json", "smali", "kt", "html", "properties", "gradle")
    var textContent by remember(file) { mutableStateOf(if (isText && file.exists()) file.readText() else "") }
    var isEditing by remember(file) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.85f),
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = when {
                        file.isDirectory -> Icons.Default.Folder
                        ext in listOf("apk", "zip") -> Icons.Default.Archive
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
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = appString(R.string.edit)
                        )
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
                if (isText) {
                    if (isEditing) {
                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(350.dp),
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = appStringFormat(R.string.binary_preview_unavailable_fmt, file.length()))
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
                    } catch (_: Exception) {
                    }
                }) {
                    Text(appString(R.string.save_changes))
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(appString(R.string.close))
                }
            }
        }
    )
}
