package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorDialog(
    initialFile: File? = null,
    targetDir: File? = null,
    onSaveFile: (File, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current

    var fileName by remember { mutableStateOf(initialFile?.name ?: "new_file.txt") }
    var textContent by remember {
        mutableStateOf(
            if (initialFile != null && initialFile.exists() && initialFile.isFile) {
                try {
                    initialFile.readText()
                } catch (e: Exception) {
                    AppStrings.getRes(R.string.file_read_error_fmt, context, appLanguage, e.message ?: "") + "\n"
                }
            } else {
                """
                // Awan Editor - Code & Text Editor

                package com.awan.editor;

                public class MainService {
                    public static void main(String[] args) {
                        System.out.println("Awan Editor Ready!");
                    }
                }
                """.trimIndent()
            }
        )
    }

    var saveStatus by remember { mutableStateOf<String?>(null) }
    val lines = textContent.lines()

    fun performSave() {
        val cleanName = fileName.trim().ifBlank { "new_file.txt" }
        val destination = if (initialFile != null) {
            initialFile
        } else {
            val baseDir = targetDir?.takeIf { it.exists() && it.canWrite() }
                ?: File(context.filesDir, "storage_0").apply { mkdirs() }
            File(baseDir, cleanName)
        }
        try {
            destination.parentFile?.mkdirs()
            destination.writeText(textContent)
            onSaveFile(destination, textContent)
            saveStatus = AppStrings.getRes(R.string.file_saved_success, context, appLanguage)
        } catch (e: Exception) {
            saveStatus = AppStrings.getRes(R.string.file_save_error_fmt, context, appLanguage, e.message ?: "")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.text_editor),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { performSave() }) {
                            Icon(Icons.Default.Save, contentDescription = appString(R.string.save), tint = MaterialTheme.colorScheme.primary)
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = appString(R.string.close))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // File Name Input & Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text(appString(R.string.file_name_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(fontSize = 14.sp)
                    )
                    Text(
                        text = appStringFormat(R.string.editor_stats_fmt, lines.size, textContent.length),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                saveStatus?.let { status ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick symbol toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val symbols = listOf("{", "}", "(", ")", ";", "=", "\"", "<", ">", "/")
                    symbols.forEach { sym ->
                        FilledTonalButton(
                            onClick = { textContent += sym },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(text = sym, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Code Editor Box with Line Numbers
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Line numbers
                        val lineNumbers = (1..lines.size).joinToString("\n")
                        Text(
                            text = lineNumbers,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(end = 12.dp)
                        )

                        // Editable Text
                        BasicTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { textContent = "" }) {
                        Text(appString(R.string.clear))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { performSave() }) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(appString(R.string.save_file))
                    }
                }
            }
        }
    }
}
