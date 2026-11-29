package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.example.model.FileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipOutputStream

enum class PanelId { LEFT, RIGHT }
enum class ViewMode { LIST, GRID }

data class PanelState(
    val currentDir: File,
    val files: List<FileItem> = emptyList(),
    val selectedFiles: Set<File> = emptySet(),
    val viewMode: ViewMode = ViewMode.LIST,
    val searchQuery: String = "",
    val previewFile: File? = null,
    val archiveFiles: List<FileItem>? = null
)

class FileManagerViewModel(application: Application) : AndroidViewModel(application) {

    private val rootDir: File = application.filesDir.apply {
        // Create sample files if empty
        if (!this.exists() || this.listFiles().isNullOrEmpty()) {
            createSampleFiles(this)
        }
    }

    private val _leftPanel = MutableStateFlow(PanelState(currentDir = rootDir, files = listFiles(rootDir)))
    val leftPanel: StateFlow<PanelState> = _leftPanel.asStateFlow()

    private val _rightPanel = MutableStateFlow(PanelState(currentDir = rootDir, files = listFiles(rootDir)))
    val rightPanel: StateFlow<PanelState> = _rightPanel.asStateFlow()

    private val _isDualPanel = MutableStateFlow(true)
    val isDualPanel: StateFlow<Boolean> = _isDualPanel.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun toggleDualPanel() {
        _isDualPanel.value = !_isDualPanel.value
    }

    fun setDualPanel(enabled: Boolean) {
        _isDualPanel.value = enabled
    }

    fun listFiles(dir: File): List<FileItem> {
        return dir.listFiles()?.map { FileItem(it) }?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }

    fun navigateTo(panel: PanelId, dir: File) {
        if (!dir.exists() || !dir.isDirectory) return
        val items = listFiles(dir)
        if (panel == PanelId.LEFT) {
            _leftPanel.value = _leftPanel.value.copy(currentDir = dir, files = items, selectedFiles = emptySet(), previewFile = null, archiveFiles = null)
        } else {
            _rightPanel.value = _rightPanel.value.copy(currentDir = dir, files = items, selectedFiles = emptySet(), previewFile = null, archiveFiles = null)
        }
    }

    fun navigateUp(panel: PanelId) {
        val currentState = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val parent = currentState.currentDir.parentFile
        if (parent != null && parent.exists()) {
            navigateTo(panel, parent)
        }
    }

    fun toggleSelection(panel: PanelId, file: File) {
        val state = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val newSelected = if (state.selectedFiles.contains(file)) {
            state.selectedFiles - file
        } else {
            state.selectedFiles + file
        }
        if (panel == PanelId.LEFT) {
            _leftPanel.value = state.copy(selectedFiles = newSelected)
        } else {
            _rightPanel.value = state.copy(selectedFiles = newSelected)
        }
    }

    fun selectAll(panel: PanelId) {
        val state = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val allFiles = state.files.map { it.file }.toSet()
        if (panel == PanelId.LEFT) {
            _leftPanel.value = state.copy(selectedFiles = allFiles)
        } else {
            _rightPanel.value = state.copy(selectedFiles = allFiles)
        }
    }

    fun clearSelection(panel: PanelId) {
        val state = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        if (panel == PanelId.LEFT) {
            _leftPanel.value = state.copy(selectedFiles = emptySet())
        } else {
            _rightPanel.value = state.copy(selectedFiles = emptySet())
        }
    }

    fun setViewMode(panel: PanelId, mode: ViewMode) {
        if (panel == PanelId.LEFT) {
            _leftPanel.value = _leftPanel.value.copy(viewMode = mode)
        } else {
            _rightPanel.value = _rightPanel.value.copy(viewMode = mode)
        }
    }

    fun setSearchQuery(panel: PanelId, query: String) {
        val state = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val allFiles = listFiles(state.currentDir)
        val filtered = if (query.isBlank()) allFiles else allFiles.filter { it.name.contains(query, ignoreCase = true) }
        if (panel == PanelId.LEFT) {
            _leftPanel.value = state.copy(searchQuery = query, files = filtered)
        } else {
            _rightPanel.value = state.copy(searchQuery = query, files = filtered)
        }
    }

    fun setPreviewFile(panel: PanelId, file: File?) {
        val state = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        if (panel == PanelId.LEFT) {
            _leftPanel.value = state.copy(previewFile = file)
        } else {
            _rightPanel.value = state.copy(previewFile = file)
        }
    }

    fun copySelected(sourcePanel: PanelId, targetPanel: PanelId) {
        val sourceState = if (sourcePanel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val targetState = if (targetPanel == PanelId.LEFT) _leftPanel.value else _rightPanel.value

        if (sourceState.selectedFiles.isEmpty()) {
            _statusMessage.value = "No files selected to copy"
            return
        }

        val targetDir = targetState.currentDir
        var count = 0
        for (file in sourceState.selectedFiles) {
            try {
                val dest = File(targetDir, file.name)
                if (file.isDirectory) {
                    file.copyRecursively(dest, overwrite = true)
                } else {
                    file.copyTo(dest, overwrite = true)
                }
                count++
            } catch (e: Exception) {
                // handle error
            }
        }

        // Refresh target panel
        navigateTo(targetPanel, targetDir)
        clearSelection(sourcePanel)
        _statusMessage.value = "Copied $count item(s) successfully"
    }

    fun moveSelected(sourcePanel: PanelId, targetPanel: PanelId) {
        val sourceState = if (sourcePanel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val targetState = if (targetPanel == PanelId.LEFT) _rightPanel.value else _leftPanel.value // or targetPanel dir

        if (sourceState.selectedFiles.isEmpty()) {
            _statusMessage.value = "No files selected to move"
            return
        }

        val targetDir = targetState.currentDir
        var count = 0
        for (file in sourceState.selectedFiles) {
            try {
                val dest = File(targetDir, file.name)
                if (file.isDirectory) {
                    file.copyRecursively(dest, overwrite = true)
                    file.deleteRecursively()
                } else {
                    file.copyTo(dest, overwrite = true)
                    file.delete()
                }
                count++
            } catch (e: Exception) {
                // handle error
            }
        }

        navigateTo(PanelId.LEFT, _leftPanel.value.currentDir)
        navigateTo(PanelId.RIGHT, _rightPanel.value.currentDir)
        clearSelection(sourcePanel)
        _statusMessage.value = "Moved $count item(s) successfully"
    }

    fun deleteFile(panel: PanelId, file: File) {
        try {
            if (file.isDirectory) file.deleteRecursively() else file.delete()
            navigateTo(panel, if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir)
            _statusMessage.value = "Deleted ${file.name}"
        } catch (e: Exception) {
            _statusMessage.value = "Failed to delete: ${e.localizedMessage}"
        }
    }

    fun renameFile(panel: PanelId, file: File, newName: String) {
        if (newName.isBlank()) return
        try {
            val newFile = File(file.parentFile, newName)
            file.renameTo(newFile)
            navigateTo(panel, if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir)
            _statusMessage.value = "Renamed to $newName"
        } catch (e: Exception) {
            _statusMessage.value = "Failed to rename: ${e.localizedMessage}"
        }
    }

    fun createNewFolder(panel: PanelId, folderName: String) {
        if (folderName.isBlank()) return
        val currentDir = if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir
        try {
            val newDir = File(currentDir, folderName)
            newDir.mkdirs()
            navigateTo(panel, currentDir)
            _statusMessage.value = "Created folder $folderName"
        } catch (e: Exception) {
            _statusMessage.value = "Failed to create folder: ${e.localizedMessage}"
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun createSampleFiles(dir: File) {
        try {
            File(dir, "ShopSphere_v2.4.apk").writeText("Mock APK Binary Content for ShopSphere E-Commerce")
            File(dir, "PulseChat_v1.8.apk").writeText("Mock APK Binary Content for PulseChat Social")
            File(dir, "AndroidManifest.xml").writeText("<manifest package=\"com.shopsphere.app\">\n    <uses-permission android:name=\"android.permission.INTERNET\"/>\n</manifest>")
            File(dir, "MainActivity.java").writeText("package com.shopsphere.app;\n\npublic class MainActivity extends AppCompatActivity {\n    @Override\n    protected void onCreate(Bundle savedInstanceState) {\n        super.onCreate(savedInstanceState);\n        setContentView(R.layout.activity_main);\n    }\n}")
            File(dir, "styles.xml").writeText("<resources>\n    <style name=\"AppTheme\" parent=\"Theme.Material3.Dark\">\n    </style>\n</resources>")
            File(dir, "classes.dex").writeText("dex\n035\n...smali bytecode representation...")
            File(dir, "MainActivity.smali").writeText(".class public Lcom/example/MainActivity;\n.super Landroid/app/Activity;\n.method public onCreate(Landroid/os/Bundle;)V\n.end method")
            File(dir, "notes.txt").writeText("Important APK decompilation notes and security audit reminders.")
            
            val resDir = File(dir, "res")
            resDir.mkdirs()
            File(resDir, "strings.xml").writeText("<resources>\n    <string name=\"app_name\">ShopSphere</string>\n</resources>")

            val assetsDir = File(dir, "assets")
            assetsDir.mkdirs()
            File(assetsDir, "config.json").writeText("{\n  \"env\": \"production\",\n  \"debug\": false\n}")
        } catch (e: Exception) {
            Log.e("FileManagerViewModel", "Error creating sample files", e)
        }
    }
}
