package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActivityNode
import com.example.model.ActivityType
import com.example.model.ApkInfo

@Composable
fun FlowchartView(
    apkInfo: ApkInfo,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    conditionBranchStates: Map<String, Boolean> = emptyMap(),
    onToggleConditionBranch: (String, Boolean) -> Unit = { _, _ -> },
    onAddConditionActivity: (String, ActivityType, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    var flowchartMode by remember { mutableStateOf(0) } // 0: Vertical Real APK Flow, 1: Horizontal Real APK Diagram
    var selectedActivity by remember { mutableStateOf<ActivityNode?>(null) }
    var showAddConditionDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val verticalListState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    val scaleAnim = remember { Animatable(1f) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }

    val resetView: () -> Unit = {
        coroutineScope.launch {
            launch { scaleAnim.animateTo(1f, animationSpec = spring()) }
            launch { offsetXAnim.animateTo(0f, animationSpec = spring()) }
            launch { offsetYAnim.animateTo(0f, animationSpec = spring()) }
            launch {
                if (flowchartMode == 0) {
                    verticalListState.animateScrollToItem(0)
                } else {
                    horizontalScrollState.animateScrollTo(0)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // APK Header Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${appString(R.string.flowchart_title)}: ${apkInfo.fileName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${apkInfo.packageName} • ${apkInfo.activities.size} ${appString(R.string.screen_details)} • ${apkInfo.permissions.size} ${appString(R.string.declared_permissions)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddConditionDialog = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Default.AddCircleOutline,
                            contentDescription = appString(R.string.add_condition_step),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = resetView,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("header_reset_view_button")
                    ) {
                        Icon(
                            Icons.Default.CenterFocusStrong,
                            contentDescription = appString(R.string.reset_view, appLanguage),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = resetView,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("header_auto_align_button")
                    ) {
                        Icon(
                            Icons.Default.GridView,
                            contentDescription = appString(R.string.auto_align, appLanguage),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Mode Switcher Toggle + Add Condition Quick Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = flowchartMode == 0,
                    onClick = { flowchartMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = appString(R.string.vertical_flow),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = flowchartMode == 1,
                    onClick = { flowchartMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = appString(R.string.horizontal_flow),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = { showAddConditionDialog = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(appString(R.string.add_condition_step), fontSize = 11.sp, maxLines = 1)
            }
        }

        Text(
            text = appString(R.string.tap_branch_to_toggle),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // Flowchart Canvas Container with Pinch-to-Zoom, Pan & Floating Reset View Control
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scaleAnim.value * zoom).coerceIn(0.5f, 3.5f)
                            val newOffsetX = offsetXAnim.value + pan.x
                            val newOffsetY = offsetYAnim.value + pan.y
                            coroutineScope.launch {
                                scaleAnim.snapTo(newScale)
                                offsetXAnim.snapTo(newOffsetX)
                                offsetYAnim.snapTo(newOffsetY)
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = scaleAnim.value,
                        scaleY = scaleAnim.value,
                        translationX = offsetXAnim.value,
                        translationY = offsetYAnim.value
                    )
            ) {
                if (flowchartMode == 0) {
                    VerticalApkFlowchart(
                        apkInfo = apkInfo,
                        appLanguage = appLanguage,
                        conditionBranchStates = conditionBranchStates,
                        onToggleConditionBranch = onToggleConditionBranch,
                        onSelectActivity = { selectedActivity = it },
                        listState = verticalListState
                    )
                } else {
                    HorizontalApkFlowchart(
                        apkInfo = apkInfo,
                        appLanguage = appLanguage,
                        conditionBranchStates = conditionBranchStates,
                        onToggleConditionBranch = onToggleConditionBranch,
                        onSelectActivity = { selectedActivity = it },
                        horizontalScrollState = horizontalScrollState
                    )
                }
            }

            // Always-accessible Reset View button pinned outside the transformed canvas
            FilledTonalButton(
                onClick = resetView,
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 4.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("reset_view_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = appString(R.string.reset_view, appLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }

    selectedActivity?.let { activity ->
        ActivityDetailBottomSheet(
            activity = activity,
            appLanguage = appLanguage,
            onDismiss = { selectedActivity = null }
        )
    }

    if (showAddConditionDialog) {
        AddConditionStepDialog(
            onAdd = { title, question, yesOutcome, noOutcome ->
                onAddConditionActivity(
                    title,
                    ActivityType.DETAIL,
                    question,
                    question,
                    yesOutcome,
                    noOutcome
                )
                showAddConditionDialog = false
            },
            onDismiss = { showAddConditionDialog = false }
        )
    }
}

// -------------------------------------------------------------
// Vertical Real APK Flowchart (Top-to-Bottom)
// -------------------------------------------------------------
@Composable
fun VerticalApkFlowchart(
    apkInfo: ApkInfo,
    appLanguage: AppLanguage,
    conditionBranchStates: Map<String, Boolean>,
    onToggleConditionBranch: (String, Boolean) -> Unit,
    onSelectActivity: (ActivityNode) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // START Terminal Oval
        item {
            TerminalNodePill(
                title = appStringFormat(R.string.start_launch_fmt, apkInfo.fileName),
                subtitle = appString(R.string.os_intent_entry),
                color = Color(0xFF2563EB),
                isStart = true
            )
            FlowArrowDown()
        }

        // Manifest & Permission Verification Diamond
        item {
            val sigKey = "sig_gate_${apkInfo.packageName}"
            DecisionDiamond(
                question = appString(R.string.signature_perms_question),
                yesBranch = appString(R.string.yes_proceed_launcher),
                noBranch = appString(R.string.no_security_abort),
                selectedBranch = conditionBranchStates[sigKey],
                onSelectBranch = { onToggleConditionBranch(sigKey, it) }
            )
            FlowArrowDown()
        }

        // Each Screen / Activity as Process Rectangle + Decision Diamond
        itemsIndexed(apkInfo.activities) { index, activity ->
            val isLast = index == apkInfo.activities.size - 1
            val hasCustomCondition = !activity.conditionQuestion.isNullOrBlank()

            // Real Screen Process Rectangle
            ScreenProcessRectangle(
                activity = activity,
                appLanguage = appLanguage,
                onClick = { onSelectActivity(activity) }
            )

            if (!isLast || hasCustomCondition) {
                FlowArrowDown()

                val (decisionQuestion, yesPath, noPath) = if (hasCustomCondition) {
                    Triple(
                        activity.conditionQuestion!!,
                        activity.yesBranchLabel ?: appString(R.string.yes_upper),
                        activity.noBranchLabel ?: appString(R.string.no_upper)
                    )
                } else {
                    getScreenDecision(activity, appLanguage)
                }
                val nodeKey = "${apkInfo.packageName}_${index}_${activity.name}"
                DecisionDiamond(
                    question = decisionQuestion,
                    yesBranch = yesPath,
                    noBranch = noPath,
                    selectedBranch = conditionBranchStates[nodeKey],
                    onSelectBranch = { onToggleConditionBranch(nodeKey, it) }
                )

                if (!isLast) {
                    FlowArrowDown()
                }
            }
        }

        // END Terminal Oval
        item {
            FlowArrowDown()
            TerminalNodePill(
                title = appString(R.string.end_session_title),
                subtitle = appString(R.string.end_session_subtitle),
                color = Color(0xFF1E293B),
                isStart = false
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// -------------------------------------------------------------
// Horizontal Real APK Flowchart (Left-to-Right with Horizontal Scroll)
// -------------------------------------------------------------
@Composable
fun HorizontalApkFlowchart(
    apkInfo: ApkInfo,
    appLanguage: AppLanguage,
    conditionBranchStates: Map<String, Boolean>,
    onToggleConditionBranch: (String, Boolean) -> Unit,
    onSelectActivity: (ActivityNode) -> Unit,
    horizontalScrollState: ScrollState = rememberScrollState()
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .horizontalScroll(horizontalScrollState),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Start Oval
        TerminalNodePill(
            title = appString(R.string.start_node),
            subtitle = apkInfo.fileName,
            color = Color(0xFF2563EB),
            isStart = true,
            modifier = Modifier.width(130.dp)
        )

        FlowArrowRight()

        // Signature & Security Decision Diamond
        val sigKey = "sig_gate_${apkInfo.packageName}"
        DecisionDiamond(
            question = appString(R.string.signature_ok_short),
            yesBranch = appString(R.string.yes_upper),
            noBranch = appString(R.string.no_upper),
            selectedBranch = conditionBranchStates[sigKey],
            onSelectBranch = { onToggleConditionBranch(sigKey, it) },
            modifier = Modifier.width(155.dp)
        )

        FlowArrowRight()

        // Real Screens Connected Left-to-Right
        apkInfo.activities.forEachIndexed { index, activity ->
            val isLast = index == apkInfo.activities.size - 1
            val hasCustomCondition = !activity.conditionQuestion.isNullOrBlank()

            // Screen Process Rectangle
            ScreenProcessRectangle(
                activity = activity,
                appLanguage = appLanguage,
                onClick = { onSelectActivity(activity) },
                modifier = Modifier.width(220.dp)
            )

            if (!isLast || hasCustomCondition) {
                FlowArrowRight()

                val (decisionQuestion, yesPath, noPath) = if (hasCustomCondition) {
                    Triple(
                        activity.conditionQuestion!!,
                        activity.yesBranchLabel ?: appString(R.string.yes_upper),
                        activity.noBranchLabel ?: appString(R.string.no_upper)
                    )
                } else {
                    getScreenDecision(activity, appLanguage)
                }
                val nodeKey = "${apkInfo.packageName}_${index}_${activity.name}"
                DecisionDiamond(
                    question = decisionQuestion,
                    yesBranch = yesPath,
                    noBranch = noPath,
                    selectedBranch = conditionBranchStates[nodeKey],
                    onSelectBranch = { onToggleConditionBranch(nodeKey, it) },
                    modifier = Modifier.width(165.dp)
                )

                FlowArrowRight()
            }
        }

        // End Oval
        TerminalNodePill(
            title = appString(R.string.end_node),
            subtitle = appString(R.string.complete_label),
            color = Color(0xFF1E293B),
            isStart = false,
            modifier = Modifier.width(130.dp)
        )
    }
}

// -------------------------------------------------------------
// Real Screen Process Rectangle
// -------------------------------------------------------------
@Composable
fun ScreenProcessRectangle(
    activity: ActivityNode,
    appLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (typeColor, iconVector) = when (activity.type) {
        ActivityType.LAUNCHER -> Pair(Color(0xFF3B82F6), Icons.Default.Home)
        ActivityType.AUTH -> Pair(Color(0xFF8B5CF6), Icons.Default.Lock)
        ActivityType.MAIN -> Pair(Color(0xFF10B981), Icons.Default.Dashboard)
        ActivityType.DETAIL -> Pair(Color(0xFFF59E0B), Icons.Default.Info)
        ActivityType.CHECKOUT -> Pair(Color(0xFFEC4899), Icons.Default.CreditCard)
        ActivityType.SETTINGS -> Pair(Color(0xFF64748B), Icons.Default.Settings)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(2.dp, typeColor, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(typeColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = iconVector, contentDescription = null, tint = typeColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = activity.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = appString(R.string.process_rectangle),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = typeColor
                        )
                    }
                }

                Surface(
                    color = typeColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = activity.type.name,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = activity.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (activity.nextActivities.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${appString(R.string.target_screen)} ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = activity.nextActivities.joinToString(", "),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Decision Diamond (Geometric Diamond Shape via Canvas)
// -------------------------------------------------------------
@Composable
fun DecisionDiamond(
    question: String,
    yesBranch: String,
    noBranch: String,
    selectedBranch: Boolean? = null,
    onSelectBranch: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val diamondBorderColor = when (selectedBranch) {
        true -> Color(0xFF10B981)
        false -> Color(0xFFEF4444)
        null -> Color(0xFFF59E0B)
    }

    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Geometric Diamond Shape
        Box(
            modifier = Modifier
                .width(196.dp)
                .height(90.dp)
                .then(
                    if (onSelectBranch != null) {
                        Modifier.clickable { onSelectBranch(!(selectedBranch ?: false)) }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height / 2f)
                    close()
                }
                drawPath(path, color = diamondBorderColor.copy(alpha = 0.16f))
                drawPath(
                    path,
                    color = diamondBorderColor,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = appString(R.string.decision_diamond),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = diamondBorderColor
                )
                Text(
                    text = question,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Two Interactive Branches: YES & NO
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val yesAlpha = if (selectedBranch == false) 0.45f else 1f
            val noAlpha = if (selectedBranch == true) 0.45f else 1f

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .alpha(yesAlpha)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (onSelectBranch != null) Modifier.clickable { onSelectBranch(true) } else Modifier
                    )
                    .border(
                        width = if (selectedBranch == true) 1.5.dp else 1.dp,
                        color = Color(0xFF10B981).copy(alpha = if (selectedBranch == true) 1f else 0.35f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                color = Color(0xFF10B981).copy(alpha = if (selectedBranch == true) 0.18f else 0.06f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = yesBranch,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .alpha(noAlpha)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (onSelectBranch != null) Modifier.clickable { onSelectBranch(false) } else Modifier
                    )
                    .border(
                        width = if (selectedBranch == false) 1.5.dp else 1.dp,
                        color = Color(0xFFEF4444).copy(alpha = if (selectedBranch == false) 1f else 0.35f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                color = Color(0xFFEF4444).copy(alpha = if (selectedBranch == false) 0.18f else 0.06f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = noBranch,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Terminal Oval (Start / End)
// -------------------------------------------------------------
@Composable
fun TerminalNodePill(
    title: String,
    subtitle: String,
    color: Color,
    isStart: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, color, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isStart) Icons.Default.PlayArrow else Icons.Default.Stop,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = color
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Arrows
// -------------------------------------------------------------
@Composable
fun FlowArrowDown() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(18.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        )
        Icon(
            imageVector = Icons.Default.ArrowDownward,
            contentDescription = appString(R.string.arrow_desc),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun FlowArrowRight() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .height(2.5.dp)
                .width(20.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        )
        Icon(
            imageVector = Icons.Default.ArrowForward,
            contentDescription = appString(R.string.arrow_desc),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}

// -------------------------------------------------------------
// Decision Rules per Screen from APK
// -------------------------------------------------------------
@Composable
fun getScreenDecision(activity: ActivityNode, appLanguage: AppLanguage): Triple<String, String, String> {
    return when (activity.type) {
        ActivityType.LAUNCHER -> Triple(
            appString(R.string.decision_launcher_q, appLanguage),
            appString(R.string.decision_launcher_yes, appLanguage),
            appString(R.string.decision_launcher_no, appLanguage)
        )
        ActivityType.AUTH -> Triple(
            appString(R.string.decision_auth_q, appLanguage),
            appString(R.string.decision_auth_yes, appLanguage),
            appString(R.string.decision_auth_no, appLanguage)
        )
        ActivityType.MAIN -> Triple(
            appString(R.string.decision_main_q, appLanguage),
            appString(R.string.decision_main_yes, appLanguage),
            appString(R.string.decision_main_no, appLanguage)
        )
        ActivityType.DETAIL -> Triple(
            appString(R.string.decision_detail_q, appLanguage),
            appString(R.string.decision_detail_yes, appLanguage),
            appString(R.string.decision_detail_no, appLanguage)
        )
        ActivityType.CHECKOUT -> Triple(
            appString(R.string.decision_checkout_q, appLanguage),
            appString(R.string.decision_checkout_yes, appLanguage),
            appString(R.string.decision_checkout_no, appLanguage)
        )
        ActivityType.SETTINGS -> Triple(
            appString(R.string.decision_settings_q, appLanguage),
            appString(R.string.decision_settings_yes, appLanguage),
            appString(R.string.decision_settings_no, appLanguage)
        )
    }
}

// -------------------------------------------------------------
// Activity Detail Bottom Sheet
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailBottomSheet(activity: ActivityNode, appLanguage: AppLanguage, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DeveloperMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = activity.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = appStringFormat(R.string.component_type_fmt, activity.type.name, appLanguage = appLanguage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Divider()

            Text(
                text = appString(R.string.screen_spec_execution, appLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = appStringFormat(R.string.description_bullet_fmt, activity.description, appLanguage = appLanguage),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = appString(R.string.shape_process_rect_bullet, appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (activity.nextActivities.isNotEmpty()) {
                Text(
                    text = appString(R.string.next_transitions, appLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activity.nextActivities.forEach { next ->
                        AssistChip(
                            onClick = {},
                            label = { Text(next) },
                            leadingIcon = { Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
