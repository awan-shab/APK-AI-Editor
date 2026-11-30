package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun TerminalSimulatorDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val welcomeLine = appString(R.string.terminal_welcome)
    val helpHintLine = appString(R.string.terminal_help_hint)

    var inputCommand by remember { mutableStateOf("") }
    var logs by remember(appLanguage) {
        mutableStateOf(
            listOf(
                welcomeLine,
                helpHintLine,
                "$ pwd",
                "/storage/emulated/0"
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.terminal_simulator))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(logs) { log ->
                            Text(
                                text = log,
                                color = if (log.startsWith("$")) Color.Green else Color.LightGray,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = inputCommand,
                        onValueChange = { inputCommand = it },
                        placeholder = { Text(appString(R.string.terminal_cmd_placeholder)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        if (inputCommand.isNotBlank()) {
                            val cmd = inputCommand.trim()
                            val response = when (cmd) {
                                "help" -> "Commands: ls, cd, pwd, uname, pm list, clear, exit"
                                "ls" -> "Android/ Download/ Documents/ DCIM/ Music/ Pictures/"
                                "pwd" -> "/storage/emulated/0"
                                "uname" -> "Linux armv8l Android 14 (AwanOS)"
                                "clear" -> { logs = emptyList(); inputCommand = ""; return@Button }
                                else -> AppStrings.getRes(R.string.terminal_cmd_not_found_fmt, context, appLanguage, cmd)
                            }
                            logs = logs + "$ $cmd" + response
                            inputCommand = ""
                        }
                    }) {
                        Icon(Icons.Default.Send, contentDescription = appString(R.string.terminal_run))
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
