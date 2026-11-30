package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ApkInfo

private val RUNTIME_PERMISSIONS = setOf(
    "CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION",
    "POST_NOTIFICATIONS", "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO",
    "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE", "READ_CONTACTS", "CALL_PHONE",
    "ACTIVITY_RECOGNITION", "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkInfoScreen(
    apkInfo: ApkInfo,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onPickApkUri: ((Uri) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickApkUri?.invoke(uri)
        }
    }

    val filteredPermissions = remember(apkInfo.permissions, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.permissions
        else apkInfo.permissions.filter { it.contains(searchQuery, ignoreCase = true) }
    }
    val filteredActivities = remember(apkInfo.activities, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.activities
        else apkInfo.activities.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredServices = remember(apkInfo.services, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.services
        else apkInfo.services.filter { it.contains(searchQuery, ignoreCase = true) }
    }
    val filteredReceivers = remember(apkInfo.receivers, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.receivers
        else apkInfo.receivers.filter { it.contains(searchQuery, ignoreCase = true) }
    }
    val filteredProviders = remember(apkInfo.providers, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.providers
        else apkInfo.providers.filter { it.contains(searchQuery, ignoreCase = true) }
    }
    val filteredFeatures = remember(apkInfo.features, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.features
        else apkInfo.features.filter { it.contains(searchQuery, ignoreCase = true) }
    }
    val filteredStrings = remember(apkInfo.strings, searchQuery) {
        if (searchQuery.isBlank()) apkInfo.strings.entries.toList()
        else apkInfo.strings.entries.filter {
            it.key.contains(searchQuery, ignoreCase = true) ||
                it.value.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Search + Open Real APK File
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = apkInfo.appLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = apkInfo.fileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onPickApkUri != null) {
                        FilledTonalButton(
                            onClick = {
                                apkPickerLauncher.launch(
                                    arrayOf("application/vnd.android.package-archive", "*/*")
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_apk_file_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.inspect_apk_file, appLanguage), fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(appString(R.string.search_apk_info_hint, appLanguage)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = appString(R.string.clear, appLanguage))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apk_info_search_input")
                )
            }
        }

        // 1. Package Identity & Flags Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow(appString(R.string.app_label, appLanguage), apkInfo.appLabel)
                    InfoRow(appString(R.string.package_name, appLanguage), apkInfo.packageName)
                    InfoRow(appString(R.string.version_name, appLanguage), "${apkInfo.versionName} (${apkInfo.versionCode})")
                    InfoRow(appString(R.string.file_size, appLanguage), apkInfo.fileSize)
                    InfoRow(appString(R.string.install_location, appLanguage), apkInfo.installLocation)
                    InfoRow(
                        appString(R.string.apk_flags, appLanguage),
                        "debuggable=${apkInfo.isDebuggable} | allowBackup=${apkInfo.allowBackup}"
                    )
                }
            }
        }

        // 2. SDK & Build Compatibility Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${appString(R.string.min_sdk, appLanguage)} / ${appString(R.string.target_sdk, appLanguage)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                    InfoRow(appString(R.string.min_sdk, appLanguage), "API ${apkInfo.minSdk} (${androidCodename(apkInfo.minSdk)})")
                    InfoRow(appString(R.string.target_sdk, appLanguage), "API ${apkInfo.targetSdk} (${androidCodename(apkInfo.targetSdk)})")
                    InfoRow(appString(R.string.compile_sdk, appLanguage), "API ${apkInfo.compileSdk}")
                    InfoRow(
                        appString(R.string.supported_locales_label, appLanguage),
                        apkInfo.supportedLocales.joinToString(", ")
                    )
                }
            }
        }

        // 3. Signing & Security Certificate Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.signature_status, appLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                    InfoRow(appString(R.string.signature_status, appLanguage), apkInfo.signedStatus)
                    InfoRow(appString(R.string.signing_scheme, appLanguage), apkInfo.signingSchemes)
                    if (apkInfo.signerSubject.isNotBlank()) {
                        InfoRow(appString(R.string.signer_info, appLanguage), apkInfo.signerSubject)
                    }
                    if (apkInfo.sha256Digest.isNotBlank()) {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = appString(R.string.sha256_fingerprint, appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = apkInfo.sha256Digest,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. DEX, Native ABIs & Archive Breakdown
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.dex_archive_section, appLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                    InfoRow(
                        appString(R.string.dex_files_label, appLanguage),
                        "${apkInfo.dexFiles.size} (${apkInfo.dexFiles.joinToString(", ")})"
                    )
                    InfoRow(
                        appString(R.string.resources_assets_label, appLanguage),
                        "${apkInfo.resourceCount} / ${apkInfo.assetCount}"
                    )
                    InfoRow(
                        appString(R.string.total_entries_label, appLanguage),
                        apkInfo.totalArchiveEntries.toString()
                    )
                    if (apkInfo.nativeAbis.isNotEmpty()) {
                        Text(
                            text = appString(R.string.native_abis_section, appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            apkInfo.nativeAbis.forEach { abi ->
                                AssistChip(onClick = {}, label = { Text(abi, fontSize = 11.sp) })
                            }
                        }
                    }
                    apkInfo.nativeLibraries.forEach { lib ->
                        Text(
                            text = "• $lib",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 5. Activities
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.activities_section, appLanguage)} (${filteredActivities.size})",
                icon = Icons.Default.Widgets,
                accentColor = MaterialTheme.colorScheme.primary,
                initiallyExpanded = true
            ) {
                if (filteredActivities.isEmpty()) {
                    Text(appString(R.string.none_declared, appLanguage), style = MaterialTheme.typography.bodySmall)
                } else {
                    filteredActivities.forEach { act ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(act.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = act.type.name,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Permissions
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.declared_permissions, appLanguage)} (${filteredPermissions.size})",
                icon = Icons.Default.Security,
                accentColor = MaterialTheme.colorScheme.secondary,
                initiallyExpanded = true
            ) {
                if (filteredPermissions.isEmpty()) {
                    Text(appString(R.string.none_declared, appLanguage), style = MaterialTheme.typography.bodySmall)
                } else {
                    filteredPermissions.forEach { permission ->
                        val shortPerm = permission.substringAfterLast('.')
                        val isRuntime = shortPerm in RUNTIME_PERMISSIONS
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = permission,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = (if (isRuntime) Color(0xFFF59E0B) else Color(0xFF10B981)).copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (isRuntime) {
                                            appString(R.string.permission_runtime, appLanguage)
                                        } else {
                                            appString(R.string.permission_normal, appLanguage)
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRuntime) Color(0xFFF59E0B) else Color(0xFF10B981),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Services
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.services_components, appLanguage)} (${filteredServices.size})",
                icon = Icons.Default.MiscellaneousServices,
                accentColor = MaterialTheme.colorScheme.tertiary,
                initiallyExpanded = false
            ) {
                SimpleComponentList(filteredServices, appString(R.string.none_declared, appLanguage))
            }
        }

        // 8. Broadcast Receivers
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.receivers_section, appLanguage)} (${filteredReceivers.size})",
                icon = Icons.Default.BroadcastOnPersonal,
                accentColor = Color(0xFF8B5CF6),
                initiallyExpanded = false
            ) {
                SimpleComponentList(filteredReceivers, appString(R.string.none_declared, appLanguage))
            }
        }

        // 9. Content Providers
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.providers_section, appLanguage)} (${filteredProviders.size})",
                icon = Icons.Default.Storage,
                accentColor = Color(0xFF06B6D4),
                initiallyExpanded = false
            ) {
                SimpleComponentList(filteredProviders, appString(R.string.none_declared, appLanguage))
            }
        }

        // 10. Hardware & Software Features
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.features_section, appLanguage)} (${filteredFeatures.size})",
                icon = Icons.Default.Memory,
                accentColor = Color(0xFFEC4899),
                initiallyExpanded = false
            ) {
                SimpleComponentList(filteredFeatures, appString(R.string.none_declared, appLanguage))
            }
        }

        // 11. Strings Table
        item {
            ExpandableApkSectionCard(
                title = "${appString(R.string.strings_table_section, appLanguage)} (${filteredStrings.size})",
                icon = Icons.Default.TextFields,
                accentColor = MaterialTheme.colorScheme.primary,
                initiallyExpanded = false
            ) {
                if (filteredStrings.isEmpty()) {
                    Text(appString(R.string.none_declared, appLanguage), style = MaterialTheme.typography.bodySmall)
                } else {
                    filteredStrings.forEach { (k, v) ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = k,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = v,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ExpandableApkSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    initiallyExpanded: Boolean,
    content: @Composable () -> Unit
) {
    var expanded by remember(title, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SimpleComponentList(itemsList: List<String>, emptyText: String) {
    if (itemsList.isEmpty()) {
        Text(emptyText, style = MaterialTheme.typography.bodySmall)
    } else {
        itemsList.forEach { entry ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = entry,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

private fun androidCodename(apiLevel: Int): String = when (apiLevel) {
    24, 25 -> "Android 7"
    26, 27 -> "Android 8"
    28 -> "Android 9"
    29 -> "Android 10"
    30 -> "Android 11"
    31, 32 -> "Android 12"
    33 -> "Android 13"
    34 -> "Android 14"
    35 -> "Android 15"
    36 -> "Android 16"
    else -> "API $apiLevel"
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}
