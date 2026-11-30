package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileInfoDialog(
    file: File,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val lastModified = dateFormat.format(Date(file.lastModified()))

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = appString(R.string.file_information), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileInfoRow(label = appString(R.string.info_name), value = file.name)
                FileInfoRow(label = appString(R.string.info_path), value = file.absolutePath)
                FileInfoRow(
                    label = appString(R.string.info_type),
                    value = if (file.isDirectory) {
                        appString(R.string.directory_folder)
                    } else {
                        appStringFormat(R.string.file_extension_fmt, file.extension.uppercase())
                    }
                )
                FileInfoRow(
                    label = appString(R.string.info_size),
                    value = if (file.isDirectory) {
                        appStringFormat(R.string.items_count_fmt, file.listFiles()?.size ?: 0)
                    } else {
                        appStringFormat(R.string.bytes_size_fmt, file.length())
                    }
                )
                FileInfoRow(label = appString(R.string.info_last_modified), value = lastModified)
                FileInfoRow(
                    label = appString(R.string.info_readable),
                    value = if (file.canRead()) appString(R.string.yes) else appString(R.string.no)
                )
                FileInfoRow(
                    label = appString(R.string.info_writable),
                    value = if (file.canWrite()) appString(R.string.yes) else appString(R.string.no)
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(appString(R.string.ok))
            }
        }
    )
}

@Composable
fun FileInfoRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
