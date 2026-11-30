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
import androidx.compose.ui.unit.dp
import com.example.R

data class PluginItem(
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val version: String,
    var isEnabled: Boolean
)

@Composable
fun PluginManagerDialog(onDismiss: () -> Unit) {
    var plugins by remember {
        mutableStateOf(
            listOf(
                PluginItem(R.string.plugin_smali_name, R.string.plugin_smali_desc, "v2.1", true),
                PluginItem(R.string.plugin_signer_name, R.string.plugin_signer_desc, "v1.8", true),
                PluginItem(R.string.plugin_dex_name, R.string.plugin_dex_desc, "v3.0", false),
                PluginItem(R.string.plugin_renamer_name, R.string.plugin_renamer_desc, "v1.2", true),
                PluginItem(R.string.plugin_hex_name, R.string.plugin_hex_desc, "v1.5", true)
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.plugin_manager))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(350.dp)) {
                Text(
                    text = appString(R.string.plugin_manager_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(plugins) { plugin ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = appString(plugin.nameRes), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = appString(plugin.descriptionRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(text = plugin.version, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Switch(
                                    checked = plugin.isEnabled,
                                    onCheckedChange = { checked ->
                                        plugins = plugins.map { if (it.nameRes == plugin.nameRes) it.copy(isEnabled = checked) else it }
                                    }
                                )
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
