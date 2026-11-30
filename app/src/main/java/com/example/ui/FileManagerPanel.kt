package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FileItem
import com.example.util.ApkParser
import com.example.viewmodel.FileManagerViewModel
import com.example.viewmodel.PanelId
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerPanel(
    panelId: PanelId,
    viewModel: FileManagerViewModel,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier,
    onOpenApkInFlowchart: ((File) -> Unit)? = null,
    onOpenApkInConditionalFlowchart: ((File) -> Unit)? = null,
    onOpenApkInInfo: ((File) -> Unit)? = null,
    onOpenMediaPlayer: (() -> Unit)? = null
) {
    val state = if (panelId == PanelId.LEFT) viewModel.leftPanel.collectAsState().value else viewModel.rightPanel.collectAsState().value
    val otherPanelId = if (panelId == PanelId.LEFT) PanelId.RIGHT else PanelId.LEFT

    var showCreateDialog by remember { mutableStateOf(false) }
    var createAsFolder by remember { mutableStateOf(true) }
    var newEntryName by remember { mutableStateOf("") }
    var fileToRename by remember { mutableStateOf<File?>(null) }
    var newNameInput by remember { mutableStateOf("") }
    var fileForInfo by remember { mutableStateOf<File?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    val isSelectionActive = selectionMode || state.selectedFiles.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        // Top Path Bar & Toolbar
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = { viewModel.navigateUp(panelId) }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = appString(R.string.up), modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = state.currentDir.absolutePath,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { viewModel.navigateTo(panelId, viewModel.storageDir) }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Home, contentDescription = appString(R.string.home), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = appString(R.string.search), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { createAsFolder = true; showCreateDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.CreateNewFolder, contentDescription = appString(R.string.new_folder), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { createAsFolder = false; showCreateDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.NoteAdd, contentDescription = appString(R.string.new_file), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (isSelectionActive) {
                                selectionMode = false
                                viewModel.clearSelection(panelId)
                            } else {
                                selectionMode = true
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("panel_select_mode_${panelId.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = appString(R.string.select_files, appLanguage),
                            tint = if (isSelectionActive) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onOpenMediaPlayer != null) {
                        IconButton(onClick = onOpenMediaPlayer, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.PermMedia, contentDescription = appString(R.string.open_media_player), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (showSearch) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(panelId, it) },
                        placeholder = { Text(appString(R.string.search_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                }

                // Selection & Action Bar if selection mode or items selected
                if (isSelectionActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.selectedFiles.size} ${appString(R.string.selected, appLanguage)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.selectAll(panelId) },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("select_all_${panelId.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = appString(R.string.select_all, appLanguage),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (state.selectedFiles.isNotEmpty()) {
                                Button(
                                    onClick = { showBatchRenameDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("batch_rename_action_${panelId.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DriveFileRenameOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(appString(R.string.batch_rename, appLanguage), style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { viewModel.copySelected(panelId, otherPanelId) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(appString(R.string.copy, appLanguage), style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { viewModel.moveSelected(panelId, otherPanelId) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(appString(R.string.move, appLanguage), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectionMode = false
                                    viewModel.clearSelection(panelId)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = appString(R.string.clear, appLanguage), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Files List
        val displayFiles = if (state.searchQuery.isBlank()) {
            state.files
        } else {
            state.files.filter { it.name.contains(state.searchQuery, ignoreCase = true) }
        }

        if (displayFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = appString(R.string.empty_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(displayFiles, key = { it.file.absolutePath }) { item ->
                    val isSelected = state.selectedFiles.contains(item.file)
                    FileItemRow(
                        item = item,
                        isSelected = isSelected,
                        showCheckbox = isSelectionActive,
                        appLanguage = appLanguage,
                        onItemClick = {
                            if (isSelectionActive) {
                                viewModel.toggleSelection(panelId, item.file)
                            } else if (item.isDirectory) {
                                viewModel.navigateTo(panelId, item.file)
                            } else {
                                viewModel.setPreviewFile(panelId, item.file)
                            }
                        },
                        onItemLongClick = {
                            selectionMode = true
                            viewModel.toggleSelection(panelId, item.file)
                        },
                        onToggleSelect = {
                            selectionMode = true
                            viewModel.toggleSelection(panelId, item.file)
                        },
                        onDelete = { viewModel.deleteFile(panelId, item.file) },
                        onRename = {
                            fileToRename = item.file
                            newNameInput = item.name
                        },
                        onShowInfo = {
                            fileForInfo = item.file
                        }
                    )
                }
            }
        }
    }

    // Batch Rename Dialog
    if (showBatchRenameDialog && state.selectedFiles.isNotEmpty()) {
        val orderedSelected = remember(state.files, state.selectedFiles) {
            state.files.filter { state.selectedFiles.contains(it.file) }.map { it.file }
        }
        BatchRenameDialog(
            selectedFiles = orderedSelected,
            appLanguage = appLanguage,
            onConfirm = { previewItems ->
                viewModel.batchRenameFiles(panelId, previewItems)
                selectionMode = false
                showBatchRenameDialog = false
            },
            onDismiss = { showBatchRenameDialog = false }
        )
    }

    // Preview Dialog
    state.previewFile?.let { file ->
        FilePreviewDialog(
            file = file,
            onDismiss = { viewModel.setPreviewFile(panelId, null) },
            onSaveText = { viewModel.navigateTo(panelId, state.currentDir) },
            onOpenInFlowchart = onOpenApkInFlowchart,
            onOpenInConditionalFlowchart = onOpenApkInConditionalFlowchart,
            onOpenInApkInfo = onOpenApkInInfo
        )
    }

    // File Info Dialog
    fileForInfo?.let { file ->
        FileInfoDialog(
            file = file,
            appLanguage = appLanguage,
            onDismiss = { fileForInfo = null }
        )
    }

    // New Folder / New File Dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    if (createAsFolder) appString(R.string.create_folder_title) else appString(R.string.create_file_title)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = createAsFolder,
                            onClick = { createAsFolder = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.type_folder))
                        }
                        SegmentedButton(
                            selected = !createAsFolder,
                            onClick = { createAsFolder = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Icon(Icons.Default.InsertDriveFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.type_file))
                        }
                    }

                    OutlinedTextField(
                        value = newEntryName,
                        onValueChange = { newEntryName = it },
                        label = {
                            Text(
                                if (createAsFolder) appString(R.string.folder_name_hint) else appString(R.string.file_name_hint)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newEntryName.isNotBlank()) {
                        if (createAsFolder) {
                            viewModel.createNewFolder(panelId, newEntryName)
                        } else {
                            viewModel.createNewFile(panelId, newEntryName)
                        }
                    }
                    newEntryName = ""
                    showCreateDialog = false
                }) {
                    Text(appString(R.string.create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(appString(R.string.cancel))
                }
            }
        )
    }

    // Rename Dialog
    fileToRename?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            title = { Text(appString(R.string.rename_file_title)) },
            text = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    label = { Text(appString(R.string.new_name_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameFile(panelId, file, newNameInput)
                    fileToRename = null
                }) {
                    Text(appString(R.string.rename))
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text(appString(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileItemRow(
    item: FileItem,
    isSelected: Boolean,
    showCheckbox: Boolean = false,
    appLanguage: AppLanguage,
    onItemClick: () -> Unit,
    onItemLongClick: () -> Unit,
    onToggleSelect: () -> Unit = {},
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onItemClick,
                onLongClick = onItemLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCheckbox) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = when {
                    item.isDirectory -> Icons.Default.Folder
                    detectMediaKind(item.extension) == MediaKind.IMAGE -> Icons.Default.Image
                    detectMediaKind(item.extension) == MediaKind.VIDEO -> Icons.Default.VideoFile
                    detectMediaKind(item.extension) == MediaKind.AUDIO -> Icons.Default.AudioFile
                    item.extension in listOf("apk", "zip") -> Icons.Default.Archive
                    item.extension in listOf("java", "kt", "xml", "smali", "json") -> Icons.Default.Code
                    else -> Icons.Default.InsertDriveFile
                },
                contentDescription = null,
                tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isDirectory) appString(R.string.folder_label) else ApkParser.formatBytes(item.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                Icon(imageVector = Icons.Default.MoreVert, contentDescription = appString(R.string.more_options), modifier = Modifier.size(18.dp))
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(appString(R.string.file_info)) },
                    onClick = {
                        showMenu = false
                        onShowInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text(appString(R.string.rename)) },
                    onClick = {
                        showMenu = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text(appString(R.string.delete)) },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}
