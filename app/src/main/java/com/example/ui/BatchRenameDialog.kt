package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.viewmodel.BatchRenameConfig
import com.example.viewmodel.BatchRenameMode
import com.example.viewmodel.BatchRenamePreviewItem
import com.example.viewmodel.buildBatchRenamePreview
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchRenameDialog(
    selectedFiles: List<File>,
    appLanguage: AppLanguage,
    onConfirm: (List<BatchRenamePreviewItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(BatchRenameMode.FIND_REPLACE) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var preserveExtension by remember { mutableStateOf(true) }

    var baseName by remember { mutableStateOf("") }
    var startNumberText by remember { mutableStateOf("1") }
    var paddingDigits by remember { mutableIntStateOf(2) }
    var numberAsPrefix by remember { mutableStateOf(false) }
    var useUrduDigits by remember { mutableStateOf(appLanguage == AppLanguage.URDU) }

    val startNumber = startNumberText.toIntOrNull()?.coerceAtLeast(0) ?: 1

    val config = BatchRenameConfig(
        mode = mode,
        findText = findText,
        replaceText = replaceText,
        caseSensitive = caseSensitive,
        preserveExtension = preserveExtension,
        baseName = baseName,
        startNumber = startNumber,
        paddingDigits = paddingDigits,
        numberAsPrefix = numberAsPrefix,
        useUrduDigits = useUrduDigits
    )

    val previewItems = remember(selectedFiles, config) {
        buildBatchRenamePreview(selectedFiles, config)
    }

    val hasAnyIssue = previewItems.any { !it.isValid || it.hasConflict }
    val actionableCount = previewItems.count { it.isChanged && it.isValid && !it.hasConflict }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.DriveFileRenameOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = appString(R.string.batch_rename_title, appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode Switcher: Find & Replace vs Sequential Numbering
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == BatchRenameMode.FIND_REPLACE,
                        onClick = { mode = BatchRenameMode.FIND_REPLACE },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("batch_mode_find_replace")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FindReplace,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = appString(R.string.batch_mode_find_replace, appLanguage),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = mode == BatchRenameMode.SEQUENTIAL_NUMBERING,
                        onClick = { mode = BatchRenameMode.SEQUENTIAL_NUMBERING },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("batch_mode_sequential")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatListNumbered,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = appString(R.string.batch_mode_sequential, appLanguage),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (mode == BatchRenameMode.FIND_REPLACE) {
                    OutlinedTextField(
                        value = findText,
                        onValueChange = { findText = it },
                        label = { Text(appString(R.string.find_text_label, appLanguage)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_find_input")
                    )
                    OutlinedTextField(
                        value = replaceText,
                        onValueChange = { replaceText = it },
                        label = { Text(appString(R.string.replace_text_label, appLanguage)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_replace_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = caseSensitive,
                            onClick = { caseSensitive = !caseSensitive },
                            label = {
                                Text(
                                    text = appString(R.string.case_sensitive_label, appLanguage),
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = preserveExtension,
                            onClick = { preserveExtension = !preserveExtension },
                            label = {
                                Text(
                                    text = appString(R.string.preserve_extension_label, appLanguage),
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = baseName,
                        onValueChange = { baseName = it },
                        label = { Text(appString(R.string.base_name_label, appLanguage)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_base_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = startNumberText,
                            onValueChange = { input ->
                                startNumberText = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text(appString(R.string.start_number_label, appLanguage)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("batch_start_number_input")
                        )

                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(
                                text = appString(R.string.padding_digits_label, appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(1, 2, 3).forEach { digits ->
                                    FilterChip(
                                        selected = paddingDigits == digits,
                                        onClick = { paddingDigits = digits },
                                        label = { Text("${digits}", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !numberAsPrefix,
                            onClick = { numberAsPrefix = false },
                            label = {
                                Text(
                                    text = appString(R.string.position_suffix, appLanguage),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = numberAsPrefix,
                            onClick = { numberAsPrefix = true },
                            label = {
                                Text(
                                    text = appString(R.string.position_prefix, appLanguage),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = useUrduDigits,
                            onCheckedChange = { useUrduDigits = it },
                            modifier = Modifier.testTag("batch_urdu_digits_checkbox")
                        )
                        Text(
                            text = appString(R.string.urdu_numerals_label, appLanguage),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (hasAnyIssue) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.batch_rename_collision_warning, appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = appStringFormat(
                        R.string.preview_changes_fmt,
                        previewItems.size,
                        appLanguage = appLanguage
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp, max = 160.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(previewItems, key = { it.file.absolutePath }) { item ->
                        val targetColor = when {
                            !item.isValid || item.hasConflict -> MaterialTheme.colorScheme.error
                            item.isChanged -> Color(0xFF10B981)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.originalName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = targetColor,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = item.proposedName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (item.isChanged) FontWeight.Bold else FontWeight.Normal,
                                color = targetColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(previewItems) },
                enabled = !hasAnyIssue && actionableCount > 0,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("batch_rename_confirm_button")
            ) {
                Text(appString(R.string.apply_rename, appLanguage))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(appString(R.string.cancel, appLanguage))
            }
        }
    )
}
