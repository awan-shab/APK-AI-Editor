package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActivityNode
import com.example.model.ActivityType
import com.example.model.ApkInfo

@Composable
fun FlowchartView(apkInfo: ApkInfo, modifier: Modifier = Modifier) {
    var selectedActivity by remember { mutableStateOf<ActivityNode?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Interactive APK Architecture Flowchart",
                                style = MaterialTheme.appBarMediumStyleOrTitleMedium() ?: MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Visual map of navigation flow & screen transitions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        itemsIndexed(apkInfo.activities) { index, activity ->
            FlowchartNodeCard(
                activity = activity,
                isLast = index == apkInfo.activities.size - 1,
                onClick = { selectedActivity = activity }
            )
        }
    }

    selectedActivity?.let { activity ->
        ActivityDetailBottomSheet(
            activity = activity,
            onDismiss = { selectedActivity = null }
        )
    }
}

@Composable
fun FlowchartNodeCard(activity: ActivityNode, isLast: Boolean, onClick: () -> Unit) {
    val (bgColor, borderColor, iconVector) = when (activity.type) {
        ActivityType.LAUNCHER -> Triple(
            Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
            Color(0xFF60A5FA),
            Icons.Default.Home
        )
        ActivityType.AUTH -> Triple(
            Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))),
            Color(0xFFA78BFA),
            Icons.Default.Lock
        )
        ActivityType.MAIN -> Triple(
            Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF047857))),
            Color(0xFF34D399),
            Icons.Default.Dashboard
        )
        ActivityType.DETAIL -> Triple(
            Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309))),
            Color(0xFFFBBF24),
            Icons.Default.Info
        )
        ActivityType.CHECKOUT -> Triple(
            Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFBE185D))),
            Color(0xFFF472B6),
            Icons.Default.CreditCard
        )
        ActivityType.SETTINGS -> Triple(
            Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF334155))),
            Color(0xFF94A3B8),
            Icons.Default.Settings
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .border(2.dp, borderColor, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activity.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            if (activity.type == ActivityType.LAUNCHER) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = Color.White.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "LAUNCHER",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activity.description,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Details",
                        tint = Color.White
                    )
                }
            }
        }

        if (!isLast) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            )
            Icon(
                imageVector = Icons.Default.ArrowDownward,
                contentDescription = "Flow Arrow",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailBottomSheet(activity: ActivityNode, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        text = "Component Type: ${activity.type}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Divider()

            Text(
                text = "Purpose & Behavior",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = activity.description,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Exported & Intent Filters",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "• exported = true", style = MaterialTheme.typography.bodySmall)
                    Text(text = "• action = android.intent.action.MAIN", style = MaterialTheme.typography.bodySmall)
                    Text(text = "• category = android.intent.category.LAUNCHER", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (activity.nextActivities.isNotEmpty()) {
                Text(
                    text = "Navigates To:",
                    style = MaterialTheme.typography.titleMedium,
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

@Composable
fun MaterialTheme.appBarMediumStyleOrTitleMedium() = typography.titleMedium
