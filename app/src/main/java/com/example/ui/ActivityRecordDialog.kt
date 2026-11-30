package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ConditionalFlowStep
import java.util.UUID

data class ActivityLog(val timestamp: String, @StringRes val actionRes: Int, @StringRes val detailRes: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityRecordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current

    var selectedPageTab by remember { mutableStateOf(0) } // 0: Conditional Flowchart, 1: Activity Logs
    var showAddStepDialog by remember { mutableStateOf(false) }

    val initialSteps = remember(appLanguage) {
        listOf(
            ConditionalFlowStep(
                id = "step_1",
                activityTitle = AppStrings.getRes(R.string.cond_step_1_title, context, appLanguage),
                conditionQuestion = AppStrings.getRes(R.string.cond_step_1_q, context, appLanguage),
                trueOutcome = AppStrings.getRes(R.string.cond_step_1_yes, context, appLanguage),
                falseOutcome = AppStrings.getRes(R.string.cond_step_1_no, context, appLanguage),
                isTrueSelected = true
            ),
            ConditionalFlowStep(
                id = "step_2",
                activityTitle = AppStrings.getRes(R.string.cond_step_2_title, context, appLanguage),
                conditionQuestion = AppStrings.getRes(R.string.cond_step_2_q, context, appLanguage),
                trueOutcome = AppStrings.getRes(R.string.cond_step_2_yes, context, appLanguage),
                falseOutcome = AppStrings.getRes(R.string.cond_step_2_no, context, appLanguage),
                isTrueSelected = false
            ),
            ConditionalFlowStep(
                id = "step_3",
                activityTitle = AppStrings.getRes(R.string.cond_step_3_title, context, appLanguage),
                conditionQuestion = AppStrings.getRes(R.string.cond_step_3_q, context, appLanguage),
                trueOutcome = AppStrings.getRes(R.string.cond_step_3_yes, context, appLanguage),
                falseOutcome = AppStrings.getRes(R.string.cond_step_3_no, context, appLanguage),
                isTrueSelected = true
            )
        )
    }

    var flowSteps by remember(initialSteps) { mutableStateOf(initialSteps) }

    val logs = remember {
        listOf(
            ActivityLog("19:42:01", R.string.log_app_launch, R.string.log_app_launch_detail),
            ActivityLog("19:42:15", R.string.log_file_nav, R.string.log_file_nav_detail),
            ActivityLog("19:42:30", R.string.log_dual_panel, R.string.log_dual_panel_detail),
            ActivityLog("19:43:05", R.string.log_plugin_mgr, R.string.log_plugin_mgr_detail),
            ActivityLog("19:43:20", R.string.log_terminal, R.string.log_terminal_detail)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = appString(R.string.activity_page_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = appString(R.string.close))
                    }
                }

                // Segmented Switcher: Conditional Flowchart vs Activity Logs
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedPageTab == 0,
                        onClick = { selectedPageTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Icon(Icons.Default.Schema, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.conditional_flowchart_tab), fontSize = 12.sp)
                    }
                    SegmentedButton(
                        selected = selectedPageTab == 1,
                        onClick = { selectedPageTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.activity_logs_tab), fontSize = 12.sp)
                    }
                }

                if (selectedPageTab == 0) {
                    // Action bar with tip + Add Condition Step button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = appString(R.string.tap_branch_to_toggle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { showAddStepDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.add_condition_step), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Conditional Flowchart Canvas List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            TerminalNodePill(
                                title = appString(R.string.start_node),
                                subtitle = appString(R.string.app_name),
                                color = Color(0xFF2563EB),
                                isStart = true
                            )
                            FlowArrowDown()
                        }

                        itemsIndexed(flowSteps, key = { _, item -> item.id }) { index, step ->
                            // Activity Process Rectangle
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(2.dp, Color(0xFF3B82F6), RoundedCornerShape(10.dp)),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = appString(R.string.process_rectangle),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3B82F6)
                                        )
                                        Text(
                                            text = "${index + 1}. ${step.activityTitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (flowSteps.size > 1) {
                                        IconButton(
                                            onClick = { flowSteps = flowSteps.filterNot { it.id == step.id } },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = appString(R.string.remove_step),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            FlowArrowDown()

                            // Interactive Conditional Decision Diamond
                            DecisionDiamond(
                                question = step.conditionQuestion,
                                yesBranch = "${appString(R.string.yes_upper)}: ${step.trueOutcome}",
                                noBranch = "${appString(R.string.no_upper)}: ${step.falseOutcome}",
                                selectedBranch = step.isTrueSelected,
                                onSelectBranch = { chosenTrue ->
                                    flowSteps = flowSteps.map {
                                        if (it.id == step.id) it.copy(isTrueSelected = chosenTrue) else it
                                    }
                                }
                            )

                            // Selected Branch Result Pill
                            val activeColor = if (step.isTrueSelected) Color(0xFF10B981) else Color(0xFFEF4444)
                            val activeText = if (step.isTrueSelected) {
                                "${appString(R.string.active_path_true)} → ${step.trueOutcome}"
                            } else {
                                "${appString(R.string.active_path_false)} → ${step.falseOutcome}"
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        flowSteps = flowSteps.map {
                                            if (it.id == step.id) it.copy(isTrueSelected = !it.isTrueSelected) else it
                                        }
                                    },
                                color = activeColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = activeText,
                                    color = activeColor,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            FlowArrowDown()
                        }

                        item {
                            TerminalNodePill(
                                title = appString(R.string.end_session_title),
                                subtitle = appString(R.string.end_session_subtitle),
                                color = Color(0xFF1E293B),
                                isStart = false
                            )
                        }
                    }
                } else {
                    Text(
                        text = appString(R.string.activity_record_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(logs) { log ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = appString(log.actionRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(text = log.timestamp, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = appString(log.detailRes), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(appString(R.string.close))
                    }
                }
            }
        }
    }

    if (showAddStepDialog) {
        AddConditionStepDialog(
            onAdd = { title, question, yesOutcome, noOutcome ->
                flowSteps = flowSteps + ConditionalFlowStep(
                    id = UUID.randomUUID().toString(),
                    activityTitle = title,
                    conditionQuestion = question,
                    trueOutcome = yesOutcome,
                    falseOutcome = noOutcome,
                    isTrueSelected = true
                )
                showAddStepDialog = false
            },
            onDismiss = { showAddStepDialog = false }
        )
    }
}

@Composable
fun AddConditionStepDialog(
    onAdd: (title: String, question: String, yesOutcome: String, noOutcome: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var yesOutcome by remember { mutableStateOf("") }
    var noOutcome by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.add_condition_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(appString(R.string.activity_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text(appString(R.string.condition_question_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = yesOutcome,
                    onValueChange = { yesOutcome = it },
                    label = { Text(appString(R.string.true_branch_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noOutcome,
                    onValueChange = { noOutcome = it },
                    label = { Text(appString(R.string.false_branch_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && question.isNotBlank()) {
                        onAdd(
                            title.trim(),
                            question.trim(),
                            yesOutcome.ifBlank { "Continue" }.trim(),
                            noOutcome.ifBlank { "Retry / Exit" }.trim()
                        )
                    }
                }
            ) {
                Text(appString(R.string.add_step_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.cancel))
            }
        }
    )
}
