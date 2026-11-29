package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FileItem
import com.example.viewmodel.FileManagerViewModel
import com.example.viewmodel.PanelId
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerPanel(
    panelId: PanelId,
    viewModel: FileManagerViewModel,
    modifier: Modifier = Modifier
) {
    val state = if (panelId == PanelId.LEFT) viewModel.leftPanel.collectAsState().value else viewModel.rightPanel.collectAsState().value
    val otherPanelId = if (panelId == PanelId.LEFT) PanelId.RIGHT else PanelId.LEFT

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var fileToRename by remember { mutableStateOf<File?>(null) }
    var newNameInput by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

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
                        Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = state.currentDir.absolutePath,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { viewModel.navigateTo(panelId, viewModel.leftPanel.value.currentDir) }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Home, contentDescription = "Home", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.CreateNewFolder, contentDescription = "New Folder", modifier = Modifier.size(18.dp))
                    }
                }

                if (showSearch) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(panelId, it) },
                        placeholder = { Text("Search files...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                }

                // Selection & Action Bar if items selected
                if (state.selectedFiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.selectedFiles.size} selected",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = { viewModel.copySelected(panelId, otherPanelId) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Copy", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { viewModel.moveSelected(panelId, otherPanelId) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Move", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { viewModel.clearSelection(panelId) }, modifier = Modifier.size(28.dp)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // File List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(state.files) { item ->
                val isSelected = state.selectedFiles.contains(item.file)
                FileItemRow(
                    item = item,
                    isSelected = isSelected,
                    onItemClick = {
                        if (item.isDirectory) {
                            viewModel.navigateTo(panelId, item.file)
                        } else {
                            viewModel.setPreviewFile(panelId, item.file)
                        }
                    },
                    onItemLongClick = {
                        viewModel.toggleSelection(panelId, item.file)
                    },
                    onDelete = { viewModel.deleteFile(panelId, item.file) },
                    onRename = {
                        fileToRename = item.file
                        newNameInput = item.name
                    }
                )
            }
        }
    }

    // Preview Dialog
    state.previewFile?.let { file ->
        FilePreviewDialog(
            file = file,
            onDismiss = { viewModel.setPreviewFile(panelId, null) },
            onSaveText = { viewModel.navigateTo(panelId, state.currentDir) }
        )
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createNewFolder(panelId, newFolderName)
                    newFolderName = ""
                    showNewFolderDialog = false
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Rename Dialog
    fileToRename?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    label = { Text("New Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameFile(panelId, file, newNameInput)
                    fileToRename = null
                }) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text("Cancel")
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
    onItemClick: () -> Unit,
    onItemLongClick: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit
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
            Icon(
                imageVector = when {
                    item.isDirectory -> Icons.Default.Folder
                    item.extension in listOf("apk", "zip") -> Icons.Default.Archive
                    item.extension in listOf("java", "kt", "xml", "smali", "json") -> Icons.Default.Code
                    item.extension in listOf("png", "jpg", "jpeg") -> Icons.Default.Image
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
                    text = if (item.isDirectory) "Folder" else "${item.size} bytes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More", modifier = Modifier.size(18.dp))
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    onClick = {
                        showMenu = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}
