package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.util.ApkParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ApkFileActionDialog(
    file: File,
    onDismiss: () -> Unit,
    onOpenInFlowchart: ((File) -> Unit)? = null,
    onOpenInConditionalFlowchart: ((File) -> Unit)? = null,
    onOpenInApkInfo: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    val details by produceState<ApkParser.ApkDialogDetails?>(initialValue = null, key1 = file.absolutePath) {
        value = withContext(Dispatchers.IO) {
            ApkParser.inspectApkDialogDetails(context, file)
        }
    }

    var showFunctionMenu by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var expandedFieldKey by remember { mutableStateOf<String?>(null) }

    val noProtectionText = appString(R.string.apk_no_protection)
    val notInstalledText = appString(R.string.apk_not_installed)
    val copiedToastText = appString(R.string.apk_copied_to_clipboard)
    val notInstallableText = appString(R.string.apk_install_not_valid)
    val permissionNeededText = appString(R.string.apk_install_permission_needed)

    fun copyToClipboard(label: String, value: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
            feedbackMessage = "$copiedToastText: $label"
        } catch (_: Exception) {
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .testTag("apk_action_dialog"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 22.dp, vertical = 20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val info = details
                // Header: APK Icon + App Name + Version Name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconBmp = info?.iconBitmap
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
                            contentDescription = info.appLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_generated),
                            contentDescription = info?.appLabel ?: file.nameWithoutExtension,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info?.appLabel ?: file.nameWithoutExtension,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = info?.versionName ?: "...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Details Key-Value Rows matching screenshot
                val rows = if (info != null) {
                    listOf(
                        "pkg" to (appString(R.string.apk_field_package_name) to info.packageName),
                        "ver_code" to (appString(R.string.apk_field_version_code) to info.versionCode.toString()),
                        "size" to (appString(R.string.apk_field_file_size) to info.fileSizeCompact),
                        "sig" to (appString(R.string.apk_field_signature) to info.signatureShort),
                        "prot" to (appString(R.string.apk_field_protection) to (info.protectionDetected ?: noProtectionText)),
                        "installed" to (appString(R.string.apk_field_installed) to (info.installedVersionText ?: notInstalledText)),
                        "data_dir" to (appString(R.string.apk_field_data_dir) to (info.dataDirectory ?: "—")),
                        "apk_path" to (appString(R.string.apk_field_apk_path) to info.apkPath),
                        "uid" to (appString(R.string.apk_field_uid) to (info.uid ?: "—"))
                    )
                } else {
                    listOf(
                        "apk_path" to (appString(R.string.apk_field_apk_path) to file.absolutePath),
                        "size" to (appString(R.string.apk_field_file_size) to ApkParser.formatCompactSize(file.length()))
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { (key, pair) ->
                        val (label, value) = pair
                        val isExpanded = expandedFieldKey == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedFieldKey = if (isExpanded) null else key
                                    if (value != "—") {
                                        copyToClipboard(label, value)
                                    }
                                }
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(128.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                maxLines = if (isExpanded) 5 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Action Row: FUNCTION on left, VIEW + INSTALL on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        TextButton(
                            onClick = { showFunctionMenu = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("apk_dialog_function_btn")
                        ) {
                            Text(
                                text = appString(R.string.apk_btn_function),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        DropdownMenu(
                            expanded = showFunctionMenu,
                            onDismissRequest = { showFunctionMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(appString(R.string.open_flowchart)) },
                                leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
                                onClick = {
                                    showFunctionMenu = false
                                    onOpenInFlowchart?.invoke(file)
                                    onDismiss()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.apk_func_cond_flowchart)) },
                                leadingIcon = { Icon(Icons.Default.Schema, contentDescription = null) },
                                onClick = {
                                    showFunctionMenu = false
                                    onOpenInConditionalFlowchart?.invoke(file)
                                    onDismiss()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.open_full_apk_info)) },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = {
                                    showFunctionMenu = false
                                    onOpenInApkInfo?.invoke(file)
                                    onDismiss()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.apk_func_browse_archive)) },
                                leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                                onClick = {
                                    showFunctionMenu = false
                                    showArchiveDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.apk_func_copy_details)) },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showFunctionMenu = false
                                    val summaryText = rows.joinToString("\n") { (_, p) -> "${p.first}: ${p.second}" }
                                    copyToClipboard(file.name, summaryText)
                                }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (onOpenInApkInfo != null) {
                                    onOpenInApkInfo(file)
                                    onDismiss()
                                } else {
                                    showArchiveDialog = true
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("apk_dialog_view_btn")
                        ) {
                            Text(
                                text = appString(R.string.apk_btn_view),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TextButton(
                            onClick = {
                                val currentInfo = details
                                if (currentInfo == null || !currentInfo.isInstallableArchive) {
                                    feedbackMessage = notInstallableText
                                } else {
                                    val launched = launchApkInstall(context, file)
                                    if (!launched.first) {
                                        feedbackMessage = if (launched.second == "PERMISSION") {
                                            permissionNeededText
                                        } else {
                                            notInstallableText
                                        }
                                    } else {
                                        onDismiss()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("apk_dialog_install_btn")
                        ) {
                            Text(
                                text = appString(R.string.apk_btn_install),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showArchiveDialog) {
        ApkArchiveEntriesDialog(
            file = file,
            onDismiss = { showArchiveDialog = false }
        )
    }
}

@Composable
private fun ApkArchiveEntriesDialog(
    file: File,
    onDismiss: () -> Unit
) {
    val entries by produceState<List<Pair<String, Long>>?>(initialValue = null, key1 = file.absolutePath) {
        value = withContext(Dispatchers.IO) {
            ApkParser.readArchiveEntries(file)
        }
    }
    var filter by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .fillMaxHeight(0.8f),
        title = {
            Text(
                text = appString(R.string.apk_archive_entries_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text(appString(R.string.search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val list = entries
                if (list == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    val filtered = if (filter.isBlank()) list else list.filter { it.first.contains(filter, ignoreCase = true) }
                    if (filtered.isEmpty()) {
                        Text(
                            text = appString(R.string.apk_archive_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            items(filtered) { (path, size) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = path,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = ApkParser.formatCompactSize(size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp)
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

private fun launchApkInstall(context: Context, file: File): Pair<Boolean, String> {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false to "PERMISSION"
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true to ""
    } catch (_: Exception) {
        false to "ERROR"
    }
}
