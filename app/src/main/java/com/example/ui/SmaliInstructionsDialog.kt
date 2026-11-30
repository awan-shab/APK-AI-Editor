package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R

data class SmaliOpcode(val opcode: String, val syntax: String, @StringRes val descriptionRes: Int)

@Composable
fun SmaliInstructionsDialog(onDismiss: () -> Unit) {
    val opcodes = remember {
        listOf(
            SmaliOpcode("const/4", "const/4 v0, 0x1", R.string.smali_const4_desc),
            SmaliOpcode("invoke-virtual", "invoke-virtual {v0, v1}, Ljava/lang/String;->equals(...)V", R.string.smali_invoke_desc),
            SmaliOpcode("return-void", "return-void", R.string.smali_return_desc),
            SmaliOpcode("iget-object", "iget-object v0, p0, Lcom/App;->field:Ljava/lang/String;", R.string.smali_iget_desc),
            SmaliOpcode("sput-object", "sput-object v0, Lcom/App;->staticField:Ljava/lang/String;", R.string.smali_sput_desc),
            SmaliOpcode("if-eq", "if-eq v0, v1, :cond_0", R.string.smali_ifeq_desc),
            SmaliOpcode("new-instance", "new-instance v0, Ljava/lang/StringBuilder;", R.string.smali_new_desc)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.smali_instructions))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                Text(
                    text = appString(R.string.smali_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(opcodes) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = item.opcode, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = item.syntax, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = appString(item.descriptionRes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
