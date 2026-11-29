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
    val strings: Map<String, String>
)

data class ActivityNode(
    val name: String,
    val type: ActivityType,
    val description: String,
    val iconName: String,
    val nextActivities: List<String>
)

enum class ActivityType {
    LAUNCHER, MAIN, DETAIL, CHECKOUT, SETTINGS, AUTH
}
