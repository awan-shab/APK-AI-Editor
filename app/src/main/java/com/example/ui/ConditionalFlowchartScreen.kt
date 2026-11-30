package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActivityNode
import com.example.model.ApkInfo

private data class ChainStepInspectData(
    val activity: ActivityNode,
    val question: String,
    val yesOutcome: String,
    val noOutcome: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConditionalFlowchartScreen(
    apkInfo: ApkInfo,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    var branchSelections by remember(apkInfo.packageName) {
        mutableStateOf<Map<String, Boolean>>(emptyMap())
    }
    var inspectedStep by remember { mutableStateOf<ChainStepInspectData?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val yesColor = Color(0xFF10B981)
    val noColor = Color(0xFFEF4444)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Real APK Header Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("conditional_flowchart_banner"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountTree,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = appStringFormat(
                        R.string.cond_flow_banner_fmt,
                        apkInfo.fileName,
                        apkInfo.packageName,
                        appLanguage = appLanguage
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // START Pill of the real APK execution chain
        Surface(
            modifier = Modifier.testTag("conditional_chain_start"),
            shape = CircleShape,
            color = primaryColor,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${appString(R.string.start_node, appLanguage)} • ${apkInfo.fileName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val activities = apkInfo.activities
        if (activities.isEmpty()) {
            ChainDownArrow(color = primaryColor, height = 28.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = appString(R.string.empty_folder, appLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            activities.forEachIndexed { index, activity ->
                val stepKey = "${index}_${activity.name}"
                val nextInChain = activities.getOrNull(index + 1)
                val primaryTarget = activity.nextActivities.firstOrNull()
                    ?: nextInChain?.name
                    ?: appStringFormat(R.string.cond_finish_apk_fmt, apkInfo.fileName, appLanguage = appLanguage)

                val questionText = activity.conditionQuestion?.takeIf { it.isNotBlank() }
                    ?: appStringFormat(R.string.cond_if_fmt, activity.description, appLanguage = appLanguage)

                val yesOutcome = activity.yesBranchLabel?.takeIf { it.isNotBlank() }
                    ?: appStringFormat(R.string.cond_yes_go_fmt, primaryTarget, appLanguage = appLanguage)

                val noOutcome = activity.noBranchLabel?.takeIf { it.isNotBlank() }
                    ?: if (activity.nextActivities.size > 1) {
                        appStringFormat(
                            R.string.cond_no_alt_go_fmt,
                            primaryTarget,
                            activity.nextActivities[1],
                            appLanguage = appLanguage
                        )
                    } else {
                        appStringFormat(
                            R.string.cond_no_not_go_fmt,
                            primaryTarget,
                            activity.name,
                            appLanguage = appLanguage
                        )
                    }

                val selectedYes = branchSelections[stepKey] ?: true

                // Arrow entering this real APK step
                ChainDownArrow(color = primaryColor, height = 24.dp)

                // 1. Real APK Step Rectangle
                RealApkStepRectangle(
                    stepNumber = index + 1,
                    activity = activity,
                    onClick = {
                        inspectedStep = ChainStepInspectData(
                            activity = activity,
                            question = questionText,
                            yesOutcome = yesOutcome,
                            noOutcome = noOutcome
                        )
                    }
                )

                // Arrow from Step Rectangle into Decision Diamond
                ChainDownArrow(color = secondaryColor, height = 22.dp)

                // 2. If-This-Then-This Decision Diamond + YES / NO branch arrows
                IfThenDiamondBlock(
                    stepKey = stepKey,
                    question = questionText,
                    yesLabel = appString(R.string.yes_upper, appLanguage),
                    noLabel = appString(R.string.no_upper, appLanguage),
                    yesOutcome = yesOutcome,
                    noOutcome = noOutcome,
                    isYesSelected = selectedYes,
                    yesColor = yesColor,
                    noColor = noColor,
                    diamondAccent = secondaryColor,
                    onSelectBranch = { chosenYes ->
                        branchSelections = branchSelections + (stepKey to chosenYes)
                    }
                )
            }

            // Final arrow connecting last diamond to END
            ChainDownArrow(color = yesColor, height = 26.dp)

            Surface(
                modifier = Modifier.testTag("conditional_chain_end"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.StopCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${appString(R.string.end_node, appLanguage)} • ${
                            appStringFormat(R.string.cond_finish_apk_fmt, apkInfo.fileName, appLanguage = appLanguage)
                        }",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }

    inspectedStep?.let { details ->
        ModalBottomSheet(onDismissRequest = { inspectedStep = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = details.activity.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = details.activity.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider()
                Text(
                    text = details.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = details.yesOutcome,
                    color = yesColor,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = details.noOutcome,
                    color = noColor,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                Text(
                    text = appString(R.string.cond_detail_apk_source, appLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (details.activity.nextActivities.isNotEmpty()) {
                    Text(
                        text = "${appString(R.string.next_transitions, appLanguage)} ${details.activity.nextActivities.joinToString(" -> ")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = appStringFormat(R.string.cond_finish_apk_fmt, apkInfo.fileName, appLanguage = appLanguage),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RealApkStepRectangle(
    stepNumber: Int,
    activity: ActivityNode,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("cond_step_rect_${activity.name}")
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp)
            ),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activity.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun IfThenDiamondBlock(
    stepKey: String,
    question: String,
    yesLabel: String,
    noLabel: String,
    yesOutcome: String,
    noOutcome: String,
    isYesSelected: Boolean,
    yesColor: Color,
    noColor: Color,
    diamondAccent: Color,
    onSelectBranch: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Geometric Diamond for If-This Condition
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(82.dp)
                .testTag("cond_diamond_$stepKey"),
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
                drawPath(path, color = diamondAccent.copy(alpha = 0.14f))
                drawPath(
                    path = path,
                    color = diamondAccent,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Text(
                text = question,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 42.dp)
            )
        }

        // Two Diverging Branch Arrows (Left = YES, Right = NO)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val topMidX = size.width / 2f
            val leftX = size.width * 0.25f
            val rightX = size.width * 0.75f
            val endY = size.height - 2.dp.toPx()

            val leftColor = if (isYesSelected) yesColor else yesColor.copy(alpha = 0.4f)
            val rightColor = if (!isYesSelected) noColor else noColor.copy(alpha = 0.4f)

            // YES branch line & arrowhead
            drawLine(
                color = leftColor,
                start = Offset(topMidX - 12.dp.toPx(), 0f),
                end = Offset(leftX, endY),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = leftColor,
                start = Offset(leftX, endY),
                end = Offset(leftX + 6.dp.toPx(), endY - 4.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = leftColor,
                start = Offset(leftX, endY),
                end = Offset(leftX - 2.dp.toPx(), endY - 7.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // NO branch line & arrowhead
            drawLine(
                color = rightColor,
                start = Offset(topMidX + 12.dp.toPx(), 0f),
                end = Offset(rightX, endY),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = rightColor,
                start = Offset(rightX, endY),
                end = Offset(rightX - 6.dp.toPx(), endY - 4.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = rightColor,
                start = Offset(rightX, endY),
                end = Offset(rightX + 2.dp.toPx(), endY - 7.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // YES (Go here) & NO (Do not go here) Outcome Boxes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BranchOutcomeCard(
                tag = "cond_yes_btn_$stepKey",
                badge = yesLabel,
                outcomeText = yesOutcome,
                accentColor = yesColor,
                selected = isYesSelected,
                onClick = { onSelectBranch(true) },
                modifier = Modifier.weight(1f)
            )
            BranchOutcomeCard(
                tag = "cond_no_btn_$stepKey",
                badge = noLabel,
                outcomeText = noOutcome,
                accentColor = noColor,
                selected = !isYesSelected,
                onClick = { onSelectBranch(false) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BranchOutcomeCard(
    tag: String,
    badge: String,
    outcomeText: String,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(tag)
            .alpha(if (selected) 1f else 0.58f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 1.6.dp else 0.8.dp,
                color = accentColor,
                shape = RoundedCornerShape(8.dp)
            ),
        color = accentColor.copy(alpha = if (selected) 0.18f else 0.07f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = outcomeText,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChainDownArrow(
    color: Color,
    height: Dp
) {
    Canvas(
        modifier = Modifier
            .width(24.dp)
            .height(height)
    ) {
        val midX = size.width / 2f
        val endY = size.height - 2.dp.toPx()
        val stroke = 2.2.dp.toPx()
        drawLine(
            color = color,
            start = Offset(midX, 0f),
            end = Offset(midX, endY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(midX, endY),
            end = Offset(midX - 5.dp.toPx(), endY - 6.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(midX, endY),
            end = Offset(midX + 5.dp.toPx(), endY - 6.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
