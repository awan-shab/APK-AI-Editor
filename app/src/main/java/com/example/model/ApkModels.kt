package com.example.model

data class ApkInfo(
    val fileName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val fileSize: String,
    val minSdk: Int,
    val targetSdk: Int,
    val signedStatus: String,
    val activities: List<ActivityNode>,
    val services: List<String>,
    val permissions: List<String>,
    val strings: Map<String, String>,
    val appLabel: String = fileName.substringBeforeLast("."),
    val compileSdk: Int = targetSdk,
    val installLocation: String = "Auto",
    val isDebuggable: Boolean = false,
    val allowBackup: Boolean = true,
    val receivers: List<String> = emptyList(),
    val providers: List<String> = emptyList(),
    val features: List<String> = emptyList(),
    val nativeAbis: List<String> = emptyList(),
    val nativeLibraries: List<String> = emptyList(),
    val dexFiles: List<String> = listOf("classes.dex"),
    val resourceCount: Int = 0,
    val assetCount: Int = 0,
    val totalArchiveEntries: Int = 0,
    val supportedLocales: List<String> = listOf("en", "ur"),
    val signingSchemes: String = "v1 + v2",
    val sha256Digest: String = "",
    val signerSubject: String = ""
)

data class ActivityNode(
    val name: String,
    val type: ActivityType,
    val description: String,
    val iconName: String,
    val nextActivities: List<String>,
    val conditionQuestion: String? = null,
    val yesBranchLabel: String? = null,
    val noBranchLabel: String? = null
)

enum class ActivityType {
    LAUNCHER, MAIN, DETAIL, CHECKOUT, SETTINGS, AUTH
}

data class ConditionalFlowStep(
    val id: String,
    val activityTitle: String,
    val conditionQuestion: String,
    val trueOutcome: String,
    val falseOutcome: String,
    val isTrueSelected: Boolean = true
)
