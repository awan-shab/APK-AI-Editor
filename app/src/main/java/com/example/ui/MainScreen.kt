package com.example.ui

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.viewmodel.ApkEditorViewModel
import com.example.viewmodel.FileManagerViewModel
import com.example.viewmodel.PanelId
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ApkEditorViewModel) {
    val context = LocalContext.current
    val apkInfo by viewModel.currentApk.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val conditionBranchStates by viewModel.conditionBranchStates.collectAsState()

    val fileManagerViewModel: FileManagerViewModel = viewModel()
    val isDualPanel by fileManagerViewModel.isDualPanel.collectAsState()
    val appLanguage by fileManagerViewModel.appLanguage.collectAsState()
    val themeMode by fileManagerViewModel.themeMode.collectAsState()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<String?>(null) }
    var drawerMessage by remember { mutableStateOf<String?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by fileManagerViewModel.statusMessage.collectAsState()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            fileManagerViewModel.clearStatusMessage()
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isWideScreen = configuration.screenWidthDp >= 600

    var splitRatio by remember { mutableStateOf(0.5f) }

    LaunchedEffect(isLandscape || isWideScreen) {
        if (isLandscape || isWideScreen) {
            fileManagerViewModel.setDualPanel(true)
        }
    }

    val locale = if (appLanguage == AppLanguage.URDU) Locale.forLanguageTag("ur") else Locale.forLanguageTag("en")
    val localizedConfig = remember(locale, configuration) {
        Configuration(configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val layoutDirection = if (appLanguage == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides appLanguage
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier
                        .width(300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Drawer Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(24.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_generated),
                                contentDescription = appString(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = appString(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    HorizontalDivider()

                    // Local Storage Section
                    Text(
                        text = appString(R.string.local_storage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.root_directory)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            fileManagerViewModel.navigateTo(PanelId.LEFT, File("/"))
                            viewModel.selectTab(0)
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.storage_directory)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Storage, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            fileManagerViewModel.navigateTo(PanelId.LEFT, fileManagerViewModel.storageDir)
                            viewModel.selectTab(0)
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.sd_card)) },
                        selected = false,
                        icon = { Icon(Icons.Default.SdCard, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            fileManagerViewModel.navigateTo(PanelId.LEFT, File(fileManagerViewModel.storageDir, "Download"))
                            viewModel.selectTab(0)
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    // Tools Section
                    Text(
                        text = appString(R.string.tools),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.plugin_manager)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Extension, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "plugin" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.remote_management)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Cloud, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "remote" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.color_picker)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "color" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.extract_apk)) },
                        selected = false,
                        icon = { Icon(Icons.Default.GetApp, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "extract" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.text_editor)) },
                        selected = false,
                        icon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "text_editor" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.terminal_simulator)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "terminal" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.activity_record)) },
                        selected = false,
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "activity" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.smali_instructions)) },
                        selected = false,
                        icon = { Icon(Icons.Default.Code, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "smali" }
                    )
                    NavigationDrawerItem(
                        label = { Text(appString(R.string.media_player)) },
                        selected = false,
                        icon = { Icon(Icons.Default.PermMedia, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() }; activeDialog = "media_player" }
                    )

                    // Manage All Files Access action if on Android 11+
                    val needsAllFilesAccess = remember {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && try {
                            !Environment.isExternalStorageManager()
                        } catch (_: Throwable) {
                            false
                        }
                    }
                    if (needsAllFilesAccess) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        NavigationDrawerItem(
                            label = { Text(appString(R.string.grant_all_files)) },
                            selected = false,
                            icon = { Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                    context.startActivity(intent)
                                }
                            }
                        )
                    }
                }
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_generated),
                                    contentDescription = appString(R.string.app_name),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = appString(R.string.app_name),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val leftState = fileManagerViewModel.leftPanel.collectAsState().value
                                    val foldersCount = leftState.files.count { it.isDirectory }
                                    val filesCount = leftState.files.count { !it.isDirectory }
                                    Text(
                                        text = "${leftState.currentDir.absolutePath} | ${appString(R.string.folders)}: $foldersCount ${appString(R.string.files)}: $filesCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(imageVector = Icons.Default.Menu, contentDescription = appString(R.string.menu))
                            }
                        },
                        actions = {
                            // Settings Button
                            IconButton(onClick = { showSettingsDialog = true }) {
                                Icon(imageVector = Icons.Default.Settings, contentDescription = appString(R.string.settings))
                            }

                            // Dual Panel Toggle Button
                            FilledTonalButton(
                                onClick = { fileManagerViewModel.toggleDualPanel() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDualPanel) Icons.Default.VerticalSplit else Icons.AutoMirrored.Filled.CallSplit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isDualPanel) appString(R.string.dual_panel_on) else appString(R.string.dual_panel_off),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { viewModel.selectTab(0) },
                            icon = { Icon(Icons.Default.Folder, contentDescription = appString(R.string.file_manager)) },
                            label = {
                                Text(
                                    text = appString(R.string.file_manager),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { viewModel.selectTab(1) },
                            icon = { Icon(Icons.Default.AccountTree, contentDescription = appString(R.string.flowchart)) },
                            label = {
                                Text(
                                    text = appString(R.string.flowchart),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { viewModel.selectTab(2) },
                            icon = { Icon(Icons.Default.Schema, contentDescription = appString(R.string.conditional_flowchart_tab)) },
                            label = {
                                Text(
                                    text = appString(R.string.conditional_flowchart_tab),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { viewModel.selectTab(3) },
                            icon = { Icon(Icons.Default.Info, contentDescription = appString(R.string.apk_info)) },
                            label = {
                                Text(
                                    text = appString(R.string.apk_info),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val totalWidth = maxWidth

                    when (selectedTab) {
                        0 -> {
                            if (isDualPanel) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(splitRatio.coerceIn(0.2f, 0.8f))
                                    ) {
                                        FileManagerPanel(
                                            panelId = PanelId.LEFT,
                                            viewModel = fileManagerViewModel,
                                            appLanguage = appLanguage,
                                            onOpenApkInFlowchart = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(1)
                                            },
                                            onOpenApkInConditionalFlowchart = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(2)
                                            },
                                            onOpenApkInInfo = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(3)
                                            },
                                            onOpenMediaPlayer = { activeDialog = "media_player" }
                                        )
                                    }

                                    // Draggable Divider
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(12.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val newRatio = splitRatio + (dragAmount / totalWidth.value)
                                                    splitRatio = newRatio.coerceIn(0.2f, 0.8f)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .width(4.dp)
                                                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight((1f - splitRatio).coerceIn(0.2f, 0.8f))
                                    ) {
                                        FileManagerPanel(
                                            panelId = PanelId.RIGHT,
                                            viewModel = fileManagerViewModel,
                                            appLanguage = appLanguage,
                                            onOpenApkInFlowchart = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(1)
                                            },
                                            onOpenApkInConditionalFlowchart = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(2)
                                            },
                                            onOpenApkInInfo = { apkFile ->
                                                viewModel.loadApkFile(apkFile)
                                                viewModel.selectTab(3)
                                            },
                                            onOpenMediaPlayer = { activeDialog = "media_player" }
                                        )
                                    }
                                }
                            } else {
                                FileManagerPanel(
                                    panelId = PanelId.LEFT,
                                    viewModel = fileManagerViewModel,
                                    appLanguage = appLanguage,
                                    onOpenApkInFlowchart = { apkFile ->
                                        viewModel.loadApkFile(apkFile)
                                        viewModel.selectTab(1)
                                    },
                                    onOpenApkInConditionalFlowchart = { apkFile ->
                                        viewModel.loadApkFile(apkFile)
                                        viewModel.selectTab(2)
                                    },
                                    onOpenApkInInfo = { apkFile ->
                                        viewModel.loadApkFile(apkFile)
                                        viewModel.selectTab(3)
                                    },
                                    onOpenMediaPlayer = { activeDialog = "media_player" }
                                )
                            }
                        }
                        1 -> FlowchartView(
                            apkInfo = apkInfo,
                            appLanguage = appLanguage,
                            conditionBranchStates = conditionBranchStates,
                            onToggleConditionBranch = { key, isTrue ->
                                viewModel.toggleConditionBranch(key, isTrue)
                            },
                            onAddConditionActivity = { name, type, desc, q, yes, no ->
                                viewModel.addConditionalActivity(name, type, desc, q, yes, no)
                            }
                        )
                        2 -> ConditionalFlowchartScreen(apkInfo = apkInfo, appLanguage = appLanguage)
                        3 -> ApkInfoScreen(
                            apkInfo = apkInfo,
                            appLanguage = appLanguage,
                            onPickApkUri = { uri -> viewModel.loadApkUri(uri) }
                        )
                    }
                }
            }
        }

        if (showSettingsDialog) {
            SettingsDialog(
                currentLanguage = appLanguage,
                currentThemeMode = themeMode,
                onLanguageChange = { fileManagerViewModel.setLanguage(it) },
                onThemeModeChange = { fileManagerViewModel.setThemeMode(it) },
                onDismiss = { showSettingsDialog = false }
            )
        }

        when (activeDialog) {
            "text_editor" -> TextEditorDialog(
                targetDir = fileManagerViewModel.getWritableDir(PanelId.LEFT),
                onSaveFile = { _, _ -> fileManagerViewModel.refreshAll() },
                onDismiss = { activeDialog = null }
            )
            "plugin" -> PluginManagerDialog(onDismiss = { activeDialog = null })
            "remote" -> RemoteManagementDialog(onDismiss = { activeDialog = null })
            "color" -> ScreenColorPickerModal(onDismiss = { activeDialog = null })
            "extract" -> ExtractApkDialog(onDismiss = { activeDialog = null })
            "terminal" -> TerminalSimulatorDialog(onDismiss = { activeDialog = null })
            "activity" -> ActivityRecordDialog(onDismiss = { activeDialog = null })
            "smali" -> SmaliInstructionsDialog(onDismiss = { activeDialog = null })
            "media_player" -> MediaPlayerDialog(onDismiss = { activeDialog = null })
        }

        drawerMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { drawerMessage = null },
                title = { Text(appString(R.string.app_name)) },
                text = { Text(msg) },
                confirmButton = {
                    Button(onClick = { drawerMessage = null }) { Text(appString(R.string.ok)) }
                }
            )
        }
    }
}
