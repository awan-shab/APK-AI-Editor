package com.example.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.viewmodel.ApkEditorViewModel
import com.example.viewmodel.FileManagerViewModel
import com.example.viewmodel.PanelId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ApkEditorViewModel) {
    val apkInfo by viewModel.currentApk.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val aiState by viewModel.aiState.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()

    val fileManagerViewModel: FileManagerViewModel = viewModel()
    val isDualPanel by fileManagerViewModel.isDualPanel.collectAsState()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isWideScreen = configuration.screenWidthDp >= 600

    var splitRatio by remember { mutableStateOf(0.5f) }

    // Default dual panel on landscape or wide screen initially
    LaunchedEffect(isLandscape || isWideScreen) {
        if (isLandscape || isWideScreen) {
            fileManagerViewModel.setDualPanel(true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MT Manager & APK AI Editor",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = apkInfo.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Dual Panel Toggle Button
                    FilledTonalButton(
                        onClick = { fileManagerViewModel.toggleDualPanel() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isDualPanel) Icons.Default.VerticalSplit else Icons.Default.CallSplit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isDualPanel) "Dual Panel: ON" else "Dual Panel: OFF",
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
                    icon = { Icon(Icons.Default.AccountTree, contentDescription = "Flowchart") },
                    label = { Text("Flowchart") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Default.Info, contentDescription = "APK Info") },
                    label = { Text("APK Info") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "File Manager") },
                    label = { Text("File Manager") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = { Icon(Icons.Default.SmartToy, contentDescription = "AI Inspector") },
                    label = { Text("AI Inspector") }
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
                0 -> FlowchartView(apkInfo = apkInfo)
                1 -> ApkInfoScreen(apkInfo = apkInfo)
                2 -> {
                    // MT Manager Style Dual File Manager View
                    if (isDualPanel) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(splitRatio.coerceIn(0.2f, 0.8f))
                            ) {
                                FileManagerPanel(panelId = PanelId.LEFT, viewModel = fileManagerViewModel)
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
                                FileManagerPanel(panelId = PanelId.RIGHT, viewModel = fileManagerViewModel)
                            }
                        }
                    } else {
                        // Single Panel File Manager
                        FileManagerPanel(panelId = PanelId.LEFT, viewModel = fileManagerViewModel)
                    }
                }
                3 -> AiInspectorScreen(
                    aiState = aiState,
                    apiKey = apiKey,
                    onSaveApiKey = { viewModel.saveApiKey(it) },
                    onRunAudit = { viewModel.runAiSecurityAudit() }
                )
            }
        }
    }
}
