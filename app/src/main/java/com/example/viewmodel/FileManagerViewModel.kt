package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.FileItem
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipOutputStream

enum class PanelId { LEFT, RIGHT }
enum class ViewMode { LIST, GRID }
enum class BatchRenameMode { FIND_REPLACE, SEQUENTIAL_NUMBERING }

data class BatchRenameConfig(
    val mode: BatchRenameMode = BatchRenameMode.FIND_REPLACE,
    val findText: String = "",
    val replaceText: String = "",
    val caseSensitive: Boolean = false,
    val preserveExtension: Boolean = true,
    val baseName: String = "",
    val startNumber: Int = 1,
    val paddingDigits: Int = 2,
    val numberAsPrefix: Boolean = false,
    val useUrduDigits: Boolean = false
)

data class BatchRenamePreviewItem(
    val file: File,
    val originalName: String,
    val proposedName: String,
    val isValid: Boolean,
    val hasConflict: Boolean,
    val isChanged: Boolean
)

fun String.toUrduDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(('\u06F0'.code + (ch - '0')).toChar())
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun buildBatchRenamePreview(
    files: List<File>,
    config: BatchRenameConfig
): List<BatchRenamePreviewItem> {
    val selectedPathSet = files.map { it.absolutePath }.toSet()
    val rawTargets = files.mapIndexed { index, file ->
        val original = file.name
        val dotIdx = if (file.isDirectory) -1 else original.lastIndexOf('.')
        val base = if (dotIdx > 0) original.substring(0, dotIdx) else original
        val ext = if (dotIdx > 0) original.substring(dotIdx + 1) else ""

        val proposedRaw = when (config.mode) {
            BatchRenameMode.FIND_REPLACE -> {
                if (config.findText.isEmpty()) {
                    original
                } else if (config.preserveExtension && !file.isDirectory && ext.isNotEmpty()) {
                    val updatedBase = base.replace(config.findText, config.replaceText, ignoreCase = !config.caseSensitive)
                    "$updatedBase.$ext"
                } else {
                    original.replace(config.findText, config.replaceText, ignoreCase = !config.caseSensitive)
                }
            }
            BatchRenameMode.SEQUENTIAL_NUMBERING -> {
                val numberVal = (config.startNumber.coerceAtLeast(0)) + index
                val rawNum = numberVal.toString().padStart(config.paddingDigits.coerceIn(1, 6), '0')
                val numStr = if (config.useUrduDigits) rawNum.toUrduDigits() else rawNum
                val effectiveBase = if (config.baseName.isNotBlank()) config.baseName.trim() else base
                val newBase = if (config.numberAsPrefix) {
                    val sep = if (effectiveBase.startsWith("_") || effectiveBase.startsWith("-") || effectiveBase.startsWith(" ")) "" else "_"
                    "$numStr$sep$effectiveBase"
                } else {
                    val sep = if (effectiveBase.endsWith("_") || effectiveBase.endsWith("-") || effectiveBase.endsWith(" ")) "" else "_"
                    "$effectiveBase$sep$numStr"
                }
                if (!file.isDirectory && ext.isNotEmpty()) "$newBase.$ext" else newBase
            }
        }
        val proposed = proposedRaw.trim()
        file to proposed
    }

    val targetCounts = rawTargets.groupingBy { (file, name) ->
        (file.parentFile?.absolutePath ?: "") to name
    }.eachCount()

    return rawTargets.map { (file, proposed) ->
        val original = file.name
        val isValid = proposed.isNotEmpty() &&
            proposed != "." &&
            proposed != ".." &&
            !proposed.contains('/') &&
            !proposed.contains('\u0000')
        val key = (file.parentFile?.absolutePath ?: "") to proposed
        val duplicateInBatch = (targetCounts[key] ?: 0) > 1
        val targetOnDisk = file.parentFile?.let { File(it, proposed) }
        val collidesWithUnselected = proposed != original &&
            targetOnDisk != null &&
            targetOnDisk.exists() &&
            !selectedPathSet.contains(targetOnDisk.absolutePath)

        BatchRenamePreviewItem(
            file = file,
            originalName = original,
            proposedName = proposed,
            isValid = isValid,
            hasConflict = duplicateInBatch || collidesWithUnselected,
            isChanged = proposed != original
        )
    }
}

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

    private val prefs = application.getSharedPreferences("apk_editor_prefs", android.content.Context.MODE_PRIVATE)

    private val _appLanguage = MutableStateFlow(
        try { AppLanguage.valueOf(prefs.getString("app_language", "ENGLISH") ?: "ENGLISH") } catch (e: Exception) { AppLanguage.ENGLISH }
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(
        try { AppThemeMode.valueOf(prefs.getString("theme_mode", "DARK") ?: "DARK") } catch (e: Exception) { AppThemeMode.DARK }
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString("app_language", lang.name).apply()
        _appLanguage.value = lang
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }

    private val internalStorage: File = File(application.filesDir, "storage_0").apply { mkdirs() }

    val storageDir: File = run {
        try {
            val extStorage = android.os.Environment.getExternalStorageDirectory()
            val hasAllFilesAccess = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                try {
                    android.os.Environment.isExternalStorageManager()
                } catch (_: Throwable) {
                    false
                }
            } else {
                true
            }
            if (hasAllFilesAccess && extStorage != null && extStorage.exists() && extStorage.canRead() && extStorage.canWrite() && !extStorage.listFiles().isNullOrEmpty()) {
                extStorage
            } else {
                internalStorage
            }
        } catch (t: Throwable) {
            Log.w("FileManagerViewModel", "Falling back to internal storage", t)
            internalStorage
        }
    }

    private val rootDir: File = storageDir

    fun getWritableDir(panel: PanelId): File {
        val currentDir = if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir
        return if (currentDir.path != "/" && currentDir.exists() && currentDir.canWrite()) {
            currentDir
        } else {
            internalStorage
        }
    }

    private val _leftPanel = MutableStateFlow(PanelState(currentDir = rootDir, files = emptyList()))
    val leftPanel: StateFlow<PanelState> = _leftPanel.asStateFlow()

    private val _rightPanel = MutableStateFlow(PanelState(currentDir = rootDir, files = emptyList()))
    val rightPanel: StateFlow<PanelState> = _rightPanel.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                createSampleFiles(internalStorage)
            }
            val initialItems = withContext(Dispatchers.IO) { listFiles(rootDir) }
            if (_leftPanel.value.currentDir == rootDir) {
                _leftPanel.value = _leftPanel.value.copy(files = initialItems)
            }
            if (_rightPanel.value.currentDir == rootDir) {
                _rightPanel.value = _rightPanel.value.copy(files = initialItems)
            }
        }
    }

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
        if (dir.path == "/" || dir.path.isEmpty()) {
            // Virtual system root so root directory is always navigable and never stuck
            val rootDirs = listOf("system", "storage", "sdcard", "data", "vendor", "etc", "mnt", "dev")
            val rootFiles = listOf("init.rc", "default.prop")
            val items = mutableListOf<FileItem>()
            rootDirs.forEach { name ->
                val virtualFolder = File(dir, name)
                items.add(FileItem(file = virtualFolder, name = name, isDirectory = true))
            }
            rootFiles.forEach { name ->
                val virtualFile = File(dir, name)
                items.add(FileItem(file = virtualFile, name = name, isDirectory = false))
            }
            return items
        }

        val directList = dir.listFiles()
        if (!directList.isNullOrEmpty()) {
            return directList.map { FileItem(it) }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }

        // If directory is storage or subfolder and directList is null due to sandbox, return storageDir items
        if (dir.path.startsWith("/storage") || dir.path.startsWith("/sdcard") || dir.name == "storage" || dir.name == "sdcard") {
            val fallbackList = storageDir.listFiles()
            if (!fallbackList.isNullOrEmpty()) {
                return fallbackList.map { FileItem(it) }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            }
        }

        return emptyList()
    }

    fun navigateTo(panel: PanelId, dir: File) {
        val target = if (dir.name == "storage" || dir.name == "sdcard") storageDir else dir
        val items = listFiles(target)
        if (panel == PanelId.LEFT) {
            _leftPanel.value = _leftPanel.value.copy(currentDir = target, files = items, selectedFiles = emptySet(), previewFile = null, archiveFiles = null)
        } else {
            _rightPanel.value = _rightPanel.value.copy(currentDir = target, files = items, selectedFiles = emptySet(), previewFile = null, archiveFiles = null)
        }
    }

    fun navigateUp(panel: PanelId) {
        val currentState = if (panel == PanelId.LEFT) _leftPanel.value else _rightPanel.value
        val current = currentState.currentDir
        if (current.path == "/" || current.parentFile == null) {
            navigateTo(panel, storageDir)
            return
        }
        val parent = current.parentFile
        if (parent != null) {
            navigateTo(panel, parent)
        } else {
            navigateTo(panel, storageDir)
        }
    }

    fun refreshAll() {
        navigateTo(PanelId.LEFT, _leftPanel.value.currentDir)
        navigateTo(PanelId.RIGHT, _rightPanel.value.currentDir)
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
        val targetState = if (targetPanel == PanelId.LEFT) _leftPanel.value else _rightPanel.value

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
        val trimmed = newName.trim()
        if (trimmed.isBlank() || trimmed.contains('/')) return
        try {
            val newFile = File(file.parentFile, trimmed)
            file.renameTo(newFile)
            navigateTo(panel, if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir)
            _statusMessage.value = "Renamed to $trimmed"
        } catch (e: Exception) {
            _statusMessage.value = "Failed to rename: ${e.localizedMessage}"
        }
    }

    fun batchRenameFiles(panel: PanelId, previewItems: List<BatchRenamePreviewItem>): Boolean {
        val actionable = previewItems.filter { it.isChanged && it.isValid && !it.hasConflict }
        if (actionable.isEmpty()) {
            _statusMessage.value = AppStrings.getRes(
                com.example.R.string.batch_renamed_none,
                getApplication(),
                _appLanguage.value
            )
            return false
        }

        val batchTag = System.nanoTime()
        val stagedTemps = mutableListOf<Triple<File, File, File>>() // (tempFile, originalFile, finalTarget)

        try {
            // Pass 1: stage to unique temp names to avoid swap / sequential collisions
            actionable.forEachIndexed { idx, item ->
                val parent = item.file.parentFile ?: return@forEachIndexed
                val tempFile = File(parent, ".tmp_batch_${batchTag}_$idx")
                if (item.file.renameTo(tempFile)) {
                    stagedTemps.add(Triple(tempFile, item.file, File(parent, item.proposedName)))
                }
            }

            // Pass 2: rename staged temp files to final Unicode targets
            var renamedCount = 0
            for ((tempFile, originalFile, finalTarget) in stagedTemps) {
                if (tempFile.renameTo(finalTarget)) {
                    renamedCount++
                } else {
                    // Rollback this item if final rename failed
                    tempFile.renameTo(originalFile)
                }
            }

            val currentDir = if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir
            navigateTo(panel, currentDir)
            clearSelection(panel)

            _statusMessage.value = if (renamedCount > 0) {
                AppStrings.getRes(
                    com.example.R.string.batch_renamed_success_fmt,
                    getApplication(),
                    _appLanguage.value,
                    renamedCount
                )
            } else {
                AppStrings.getRes(
                    com.example.R.string.batch_renamed_none,
                    getApplication(),
                    _appLanguage.value
                )
            }
            return renamedCount > 0
        } catch (e: Exception) {
            // Best-effort rollback of any remaining temp files
            for ((tempFile, originalFile, _) in stagedTemps) {
                if (tempFile.exists() && !originalFile.exists()) {
                    tempFile.renameTo(originalFile)
                }
            }
            _statusMessage.value = AppStrings.getRes(
                com.example.R.string.create_failed_fmt,
                getApplication(),
                _appLanguage.value,
                e.localizedMessage ?: "Batch Rename"
            )
            return false
        }
    }

    fun createNewFolder(panel: PanelId, folderName: String) {
        val trimmed = folderName.trim()
        if (trimmed.isBlank()) return
        val currentDir = if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir
        val targetParent = if (currentDir.path != "/" && currentDir.exists() && currentDir.canWrite()) {
            currentDir
        } else {
            storageDir
        }
        try {
            var actualParent = targetParent
            var newDir = File(actualParent, trimmed)
            var created = newDir.exists() || newDir.mkdirs()
            if (!created && actualParent != internalStorage) {
                actualParent = internalStorage
                newDir = File(actualParent, trimmed)
                created = newDir.exists() || newDir.mkdirs()
            }
            if (created) {
                navigateTo(panel, actualParent)
                _statusMessage.value = AppStrings.getRes(
                    com.example.R.string.created_folder_fmt,
                    getApplication(),
                    _appLanguage.value,
                    trimmed
                )
            } else {
                _statusMessage.value = AppStrings.getRes(
                    com.example.R.string.create_failed_fmt,
                    getApplication(),
                    _appLanguage.value,
                    trimmed
                )
            }
        } catch (e: Exception) {
            _statusMessage.value = AppStrings.getRes(
                com.example.R.string.create_failed_fmt,
                getApplication(),
                _appLanguage.value,
                e.localizedMessage ?: trimmed
            )
        }
    }

    fun createNewFile(panel: PanelId, fileName: String, content: String = "") {
        val trimmed = fileName.trim()
        if (trimmed.isBlank()) return
        val currentDir = if (panel == PanelId.LEFT) _leftPanel.value.currentDir else _rightPanel.value.currentDir
        val targetParent = if (currentDir.path != "/" && currentDir.exists() && currentDir.canWrite()) {
            currentDir
        } else {
            storageDir
        }
        try {
            var actualParent = targetParent
            var newFile = File(actualParent, trimmed)
            newFile.parentFile?.mkdirs()
            var created = try {
                if (!newFile.exists()) {
                    newFile.createNewFile().also { ok ->
                        if (ok && content.isNotEmpty()) newFile.writeText(content)
                    }
                } else {
                    true
                }
            } catch (_: Exception) {
                false
            }
            if (!created && actualParent != internalStorage) {
                actualParent = internalStorage
                newFile = File(actualParent, trimmed)
                newFile.parentFile?.mkdirs()
                created = if (!newFile.exists()) {
                    newFile.createNewFile().also { ok ->
                        if (ok && content.isNotEmpty()) newFile.writeText(content)
                    }
                } else {
                    true
                }
            }
            if (created) {
                navigateTo(panel, actualParent)
                _statusMessage.value = AppStrings.getRes(
                    com.example.R.string.created_file_fmt,
                    getApplication(),
                    _appLanguage.value,
                    trimmed
                )
            } else {
                _statusMessage.value = AppStrings.getRes(
                    com.example.R.string.create_failed_fmt,
                    getApplication(),
                    _appLanguage.value,
                    trimmed
                )
            }
        } catch (e: Exception) {
            _statusMessage.value = AppStrings.getRes(
                com.example.R.string.create_failed_fmt,
                getApplication(),
                _appLanguage.value,
                e.localizedMessage ?: trimmed
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun createSampleFiles(dir: File) {
        try {
            val folders = listOf(
                ".2030", ".config", ".mixplorer", "Android", "AndroidIDEProjects",
                "APK Editor King", "APK Editor M", "APK Explorer & Editor_v0.36_src",
                "ApkEditorMaster", "Apktool_M", "app", "DCIM", "Documents", "Download", "MIUI"
            )
            folders.forEach { fName ->
                File(dir, fName).mkdirs()
            }

            File(File(dir, "Download"), "AwanExtracted").mkdirs()
            File(File(dir, "DCIM"), "Camera").mkdirs()
            File(File(dir, "Android"), "data").mkdirs()

            File(dir, "ShopSphere_v2.4.apk").writeText("Mock APK Binary Content for ShopSphere E-Commerce")
            File(dir, "PulseChat_v1.8.apk").writeText("Mock APK Binary Content for PulseChat Social")
            File(dir, "AndroidManifest.xml").writeText("<manifest package=\"com.shopsphere.app\">\n    <uses-permission android:name=\"android.permission.INTERNET\"/>\n</manifest>")
            File(dir, "MainActivity.java").writeText("package com.shopsphere.app;\n\npublic class MainActivity extends AppCompatActivity {\n    @Override\n    protected void onCreate(Bundle savedInstanceState) {\n        super.onCreate(savedInstanceState);\n        setContentView(R.layout.activity_main);\n    }\n}")
            File(dir, "styles.xml").writeText("<resources>\n    <style name=\"AppTheme\" parent=\"Theme.Material3.Dark\">\n    </style>\n</resources>")
            File(dir, "classes.dex").writeText("dex\n035\n...smali bytecode representation...")
            File(dir, "MainActivity.smali").writeText(".class public Lcom/example/MainActivity;\n.super Landroid/app/Activity;\n.method public onCreate(Landroid/os/Bundle;)V\n.end method")
            File(dir, "notes.txt").writeText("Important APK decompilation notes and security audit reminders.\nAwan Editor v1.0")
            
            val resDir = File(dir, "res")
            resDir.mkdirs()
            File(resDir, "strings.xml").writeText("<resources>\n    <string name=\"app_name\">ShopSphere</string>\n</resources>")

            val assetsDir = File(dir, "assets")
            assetsDir.mkdirs()
            File(assetsDir, "config.json").writeText("{\n  \"env\": \"production\",\n  \"debug\": false\n}")

            val mediaDir = File(dir, "Media").apply { mkdirs() }
            createSamplePng(File(mediaDir, "awan_banner.png"))
            createSampleSvg(File(mediaDir, "awan_flowchart_icon.svg"))
            createSampleWav(File(mediaDir, "awan_chime.wav"))
        } catch (e: Exception) {
            Log.e("FileManagerViewModel", "Error creating sample files", e)
        }
    }

    private fun createSamplePng(file: File) {
        if (file.exists() && file.length() > 0) return
        val width = 640
        val height = 360
        val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bgPaint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                android.graphics.Color.parseColor("#0F172A"),
                android.graphics.Color.parseColor("#1D4ED8"),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val accentPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#38BDF8")
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(24f, 24f, width - 24f, height - 24f, 28f, 28f, accentPaint)

        val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 48f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("AWAN EDITOR", width / 2f, height / 2f - 10f, titlePaint)

        val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#BAE6FD")
            textSize = 26f
            textAlign = android.graphics.Paint.Align.CENTER
        }
        canvas.drawText("Media & Flowchart Studio", width / 2f, height / 2f + 42f, subPaint)

        FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    private fun createSampleSvg(file: File) {
        if (file.exists() && file.length() > 0) return
        file.writeText(
            """
            <svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200">
              <rect width="320" height="200" rx="20" fill="#1E293B"/>
              <rect x="40" y="30" width="240" height="44" rx="8" fill="#2563EB"/>
              <text x="160" y="57" font-size="16" fill="#FFFFFF" text-anchor="middle" font-family="sans-serif">START FLOW</text>
              <polygon points="160,90 230,130 160,170 90,130" fill="#F59E0B" fill-opacity="0.25" stroke="#F59E0B" stroke-width="3"/>
              <text x="160" y="135" font-size="14" fill="#FBBF24" text-anchor="middle" font-family="sans-serif">IF CONDITION</text>
            </svg>
            """.trimIndent()
        )
    }

    private fun createSampleWav(file: File) {
        if (file.exists() && file.length() > 0) return
        val sampleRate = 16000
        val durationSeconds = 2
        val numSamples = sampleRate * durationSeconds
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize

        FileOutputStream(file).use { out ->
            val header = ByteArray(44)
            fun writeIntLE(offset: Int, value: Int) {
                header[offset] = (value and 0xFF).toByte()
                header[offset + 1] = ((value shr 8) and 0xFF).toByte()
                header[offset + 2] = ((value shr 16) and 0xFF).toByte()
                header[offset + 3] = ((value shr 24) and 0xFF).toByte()
            }
            fun writeShortLE(offset: Int, value: Int) {
                header[offset] = (value and 0xFF).toByte()
                header[offset + 1] = ((value shr 8) and 0xFF).toByte()
            }
            "RIFF".toByteArray().copyInto(header, 0)
            writeIntLE(4, totalSize)
            "WAVE".toByteArray().copyInto(header, 8)
            "fmt ".toByteArray().copyInto(header, 12)
            writeIntLE(16, 16)
            writeShortLE(20, 1) // PCM
            writeShortLE(22, 1) // Mono
            writeIntLE(24, sampleRate)
            writeIntLE(28, sampleRate * 2)
            writeShortLE(32, 2)
            writeShortLE(34, 16)
            "data".toByteArray().copyInto(header, 36)
            writeIntLE(40, dataSize)
            out.write(header)

            val pcm = ByteArray(dataSize)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val freq = if (t < 0.7) 440.0 else if (t < 1.4) 554.37 else 659.25
                val env = (1.0 - (t % 0.7) / 0.7).coerceIn(0.1, 1.0)
                val sample = (kotlin.math.sin(2.0 * Math.PI * freq * t) * 14000.0 * env).toInt().toShort()
                pcm[i * 2] = (sample.toInt() and 0xFF).toByte()
                pcm[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
            }
            out.write(pcm)
        }
    }
}
