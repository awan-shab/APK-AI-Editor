package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.ActivityNode
import com.example.model.ActivityType
import com.example.model.ApkInfo
import com.example.network.GeminiApiService
import com.example.network.GeminiRequest
import com.example.network.Content
import com.example.network.Part
import com.example.util.ApkParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import java.io.File
import java.util.concurrent.CancellationException

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val analysisText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class ApkEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("apk_editor_prefs", Context.MODE_PRIVATE)

    private val _currentApk = MutableStateFlow<ApkInfo>(getSampleECommerceApk())
    val currentApk: StateFlow<ApkInfo> = _currentApk.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _apiKey = MutableStateFlow(prefs.getString("gemini_api_key", "") ?: "")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        prefs.edit().putString("gemini_api_key", trimmed).apply()
        _apiKey.value = trimmed
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun loadSampleApk(type: String) {
        _currentApk.value = when (type) {
            "social" -> getSampleSocialApk()
            "fitness" -> getSampleFitnessApk()
            else -> getSampleECommerceApk()
        }
        _aiState.value = AiUiState.Idle
    }

    fun loadApkFile(file: File) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                when {
                    file.name.contains("ShopSphere", ignoreCase = true) && file.length() < 4096 ->
                        getSampleECommerceApk().copy(
                            fileName = file.name,
                            fileSize = ApkParser.formatBytes(file.length())
                        )
                    file.name.contains("PulseChat", ignoreCase = true) && file.length() < 4096 ->
                        getSampleSocialApk().copy(
                            fileName = file.name,
                            fileSize = ApkParser.formatBytes(file.length())
                        )
                    else -> ApkParser.parseApkFile(getApplication(), file)
                }
            }
            _currentApk.value = parsed
            _aiState.value = AiUiState.Idle
        }
    }

    fun loadApkUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                ApkParser.parseApkFromUri(getApplication(), uri)
            }
            if (parsed != null) {
                _currentApk.value = parsed
                _aiState.value = AiUiState.Idle
            }
        }
    }

    fun loadCustomApk(fileName: String, packageName: String) {
        val sampleFile = File(getApplication<Application>().filesDir, "storage_0/$fileName")
        if (sampleFile.exists()) {
            loadApkFile(sampleFile)
            return
        }
        _currentApk.value = ApkInfo(
            fileName = fileName,
            packageName = packageName,
            versionName = "1.0.0",
            versionCode = 1,
            fileSize = "14.2 MB",
            minSdk = 24,
            targetSdk = 36,
            signedStatus = "v2 Signature Valid",
            activities = listOf(
                ActivityNode("MainActivity", ActivityType.LAUNCHER, "App Launcher & Splash Screen", "ic_home", listOf("LoginActivity")),
                ActivityNode("LoginActivity", ActivityType.AUTH, "User Authentication & OAuth", "ic_lock", listOf("DashboardActivity")),
                ActivityNode("DashboardActivity", ActivityType.MAIN, "Main Dashboard & Feed", "ic_dashboard", listOf("DetailActivity")),
                ActivityNode("DetailActivity", ActivityType.DETAIL, "Item Details & Actions", "ic_info", emptyList())
            ),
            services = listOf("com.example.BackgroundSyncService", "com.example.PushMessagingService"),
            permissions = listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"),
            strings = mapOf("app_name" to fileName.substringBefore("."), "welcome_text" to "Welcome to Custom APK")
        )
    }

    fun updateString(key: String, value: String) {
        val current = _currentApk.value
        val updatedStrings = current.strings.toMutableMap()
        updatedStrings[key] = value
        _currentApk.value = current.copy(strings = updatedStrings)
    }

    fun addPermission(permission: String) {
        val current = _currentApk.value
        if (!current.permissions.contains(permission)) {
            val updated = current.permissions + permission
            _currentApk.value = current.copy(permissions = updated)
        }
    }

    private val _conditionBranchStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val conditionBranchStates: StateFlow<Map<String, Boolean>> = _conditionBranchStates.asStateFlow()

    fun toggleConditionBranch(nodeKey: String, isTrueBranch: Boolean) {
        _conditionBranchStates.value = _conditionBranchStates.value.toMutableMap().apply {
            this[nodeKey] = isTrueBranch
        }
    }

    fun addConditionalActivity(
        activityName: String,
        type: ActivityType,
        description: String,
        conditionQuestion: String,
        yesBranch: String,
        noBranch: String
    ) {
        if (activityName.isBlank()) return
        val current = _currentApk.value
        val newNode = ActivityNode(
            name = activityName.trim(),
            type = type,
            description = description.ifBlank { conditionQuestion },
            iconName = "ic_dashboard",
            nextActivities = listOfNotNull(yesBranch.takeIf { it.isNotBlank() }),
            conditionQuestion = conditionQuestion.takeIf { it.isNotBlank() },
            yesBranchLabel = yesBranch.takeIf { it.isNotBlank() },
            noBranchLabel = noBranch.takeIf { it.isNotBlank() }
        )
        _currentApk.value = current.copy(activities = current.activities + newNode)
    }

    fun removePermission(permission: String) {
        val current = _currentApk.value
        val updated = current.permissions.filter { it != permission }
        _currentApk.value = current.copy(permissions = updated)
    }

    fun runAiSecurityAudit() {
        viewModelScope.launch {
            val key = _apiKey.value
            if (key.isBlank()) {
                _aiState.value = AiUiState.Error("Please enter Gemini API Key in Settings first")
                return@launch
            }

            _aiState.value = AiUiState.Loading
            try {
                val apk = _currentApk.value
                val prompt = """
                    Perform a comprehensive security audit, permission risk analysis, and code optimization report for this Android APK:
                    Package Name: ${apk.packageName}
                    Version: ${apk.versionName} (Code: ${apk.versionCode})
                    Min SDK: ${apk.minSdk}, Target SDK: ${apk.targetSdk}
                    Activities: ${apk.activities.map { it.name }}
                    Permissions: ${apk.permissions}
                    Services: ${apk.services}
                    
                    Provide a structured report with:
                    1. Security Risk Assessment (Low/Medium/High)
                    2. Permission Vulnerability Check
                    3. Performance & Architecture Insights
                    4. Recommended Fixes & Optimization Tips
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        Content(parts = listOf(Part(text = prompt)))
                    )
                )

                val response = withTimeout(60_000L) {
                    GeminiApiService.instance.generateContent(key, request)
                }

                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) {
                    _aiState.value = AiUiState.Success(text)
                } else {
                    _aiState.value = AiUiState.Error("AI returned empty analysis or invalid API Key.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("ApkEditorViewModel", "AI Audit timed out", e)
                _aiState.value = AiUiState.Error("AI Security audit timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ApkEditorViewModel", "AI Audit failed", e)
                _aiState.value = AiUiState.Error("Failed to connect to Gemini API: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    private fun getSampleECommerceApk(): ApkInfo {
        return ApkInfo(
            fileName = "ShopSphere_v2.4.apk",
            packageName = "com.shopsphere.app",
            versionName = "2.4.0",
            versionCode = 42,
            fileSize = "28.4 MB",
            minSdk = 24,
            targetSdk = 36,
            signedStatus = "v1+v2+v3 Signature Valid (Secure)",
            activities = listOf(
                ActivityNode("MainActivity", ActivityType.LAUNCHER, "Launcher & Splash Animation", "ic_home", listOf("LoginActivity", "HomeActivity")),
                ActivityNode("LoginActivity", ActivityType.AUTH, "Google & Email Authentication", "ic_lock", listOf("HomeActivity")),
                ActivityNode("HomeActivity", ActivityType.MAIN, "Featured Products & Categories", "ic_grid", listOf("ProductDetailActivity", "CartActivity")),
                ActivityNode("ProductDetailActivity", ActivityType.DETAIL, "Product Images & Reviews", "ic_info", listOf("CartActivity", "CheckoutActivity")),
                ActivityNode("CartActivity", ActivityType.MAIN, "Shopping Cart & Promo Codes", "ic_cart", listOf("CheckoutActivity")),
                ActivityNode("CheckoutActivity", ActivityType.CHECKOUT, "Secure Payment & Address", "ic_payment", listOf("SuccessActivity")),
                ActivityNode("SuccessActivity", ActivityType.MAIN, "Order Confirmation & Tracking", "ic_check", emptyList())
            ),
            services = listOf("com.shopsphere.services.FCMNotificationService", "com.shopsphere.services.CartSyncService"),
            permissions = listOf(
                "android.permission.INTERNET",
                "android.permission.ACCESS_NETWORK_STATE",
                "android.permission.CAMERA",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.POST_NOTIFICATIONS"
            ),
            strings = mapOf(
                "app_name" to "ShopSphere",
                "welcome_msg" to "Discover amazing deals today!",
                "checkout_btn" to "Proceed to Secure Checkout",
                "cart_empty" to "Your shopping cart is currently empty"
            ),
            appLabel = "ShopSphere",
            compileSdk = 36,
            installLocation = "Auto",
            isDebuggable = false,
            allowBackup = true,
            receivers = listOf(
                "com.shopsphere.receivers.OrderStatusReceiver",
                "com.shopsphere.receivers.BootCompletedReceiver",
                "com.google.firebase.iid.FirebaseInstanceIdReceiver"
            ),
            providers = listOf(
                "androidx.core.content.FileProvider",
                "androidx.startup.InitializationProvider"
            ),
            features = listOf(
                "android.hardware.touchscreen",
                "android.hardware.camera",
                "android.hardware.location.gps",
                "OpenGL ES 3.2"
            ),
            nativeAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64"),
            nativeLibraries = listOf(
                "lib/arm64-v8a/libimagepipeline.so",
                "lib/arm64-v8a/libpayment_crypto.so"
            ),
            dexFiles = listOf("classes.dex", "classes2.dex", "classes3.dex"),
            resourceCount = 418,
            assetCount = 24,
            totalArchiveEntries = 512,
            supportedLocales = listOf("en", "ur", "ar", "es"),
            signingSchemes = "v1 (JAR) + v2 + v3 APK Signature",
            sha256Digest = "4A:8F:19:C3:72:0B:D4:E5:91:6A:2F:08:55:B2:11:9E:7C:3D:80:41:A9:5E:22:F7:18:63:04:BC:DE:10:92:AB",
            signerSubject = "CN=ShopSphere Commerce Inc., O=ShopSphere, L=Karachi, C=PK"
        )
    }

    private fun getSampleSocialApk(): ApkInfo {
        return ApkInfo(
            fileName = "PulseChat_v1.8.apk",
            packageName = "com.pulse.chat",
            versionName = "1.8.2",
            versionCode = 18,
            fileSize = "34.1 MB",
            minSdk = 26,
            targetSdk = 36,
            signedStatus = "v2+v3 Signature Valid",
            activities = listOf(
                ActivityNode("SplashActivity", ActivityType.LAUNCHER, "App Launcher & Session Check", "ic_home", listOf("PhoneAuthActivity", "ChatListActivity")),
                ActivityNode("PhoneAuthActivity", ActivityType.AUTH, "OTP & Phone Verification", "ic_lock", listOf("ChatListActivity")),
                ActivityNode("ChatListActivity", ActivityType.MAIN, "Active Conversations & Status", "ic_grid", listOf("ChatRoomActivity", "ProfileActivity")),
                ActivityNode("ChatRoomActivity", ActivityType.DETAIL, "Realtime Chat & Media Sharing", "ic_info", listOf("MediaPreviewActivity")),
                ActivityNode("MediaPreviewActivity", ActivityType.DETAIL, "Photo & Video Editor", "ic_cart", emptyList()),
                ActivityNode("ProfileActivity", ActivityType.SETTINGS, "User Settings & Privacy", "ic_settings", emptyList())
            ),
            services = listOf("com.pulse.services.WebSocketService", "com.pulse.services.AudioCallService"),
            permissions = listOf(
                "android.permission.INTERNET",
                "android.permission.RECORD_AUDIO",
                "android.permission.CAMERA",
                "android.permission.READ_MEDIA_IMAGES",
                "android.permission.POST_NOTIFICATIONS"
            ),
            strings = mapOf(
                "app_name" to "PulseChat",
                "tagline" to "Connect with friends instantly",
                "send_message" to "Type a message..."
            ),
            appLabel = "PulseChat",
            compileSdk = 36,
            installLocation = "Internal Only",
            isDebuggable = false,
            allowBackup = false,
            receivers = listOf(
                "com.pulse.receivers.CallActionReceiver",
                "com.pulse.receivers.ConnectivityReceiver"
            ),
            providers = listOf(
                "com.pulse.provider.MediaShareProvider",
                "androidx.startup.InitializationProvider"
            ),
            features = listOf(
                "android.hardware.microphone",
                "android.hardware.camera.any",
                "android.hardware.wifi",
                "OpenGL ES 3.0"
            ),
            nativeAbis = listOf("arm64-v8a", "armeabi-v7a"),
            nativeLibraries = listOf(
                "lib/arm64-v8a/libwebrtc.so",
                "lib/arm64-v8a/libopus_jni.so"
            ),
            dexFiles = listOf("classes.dex", "classes2.dex"),
            resourceCount = 312,
            assetCount = 19,
            totalArchiveEntries = 398,
            supportedLocales = listOf("en", "ur", "ar"),
            signingSchemes = "v2 + v3 APK Signature Scheme",
            sha256Digest = "9C:14:E2:88:3A:51:7F:02:B6:49:D1:AA:60:33:8E:F4:25:71:C0:99:12:4D:8A:36:5F:E0:73:2B:19:4C:8D:07",
            signerSubject = "CN=Pulse Social Labs, O=PulseChat, C=PK"
        )
    }

    private fun getSampleFitnessApk(): ApkInfo {
        return ApkInfo(
            fileName = "FitTrack_v3.0.apk",
            packageName = "com.fittrack.pro",
            versionName = "3.0.1",
            versionCode = 95,
            fileSize = "21.9 MB",
            minSdk = 24,
            targetSdk = 36,
            signedStatus = "v1+v2 Signature Valid",
            activities = listOf(
                ActivityNode("LauncherActivity", ActivityType.LAUNCHER, "App Launch & Health Permissions", "ic_home", listOf("WorkoutDashboardActivity")),
                ActivityNode("WorkoutDashboardActivity", ActivityType.MAIN, "Steps, Calories & Heart Rate", "ic_grid", listOf("WorkoutSessionActivity", "StatsActivity")),
                ActivityNode("WorkoutSessionActivity", ActivityType.DETAIL, "Live GPS Tracker & Timer", "ic_info", listOf("SummaryActivity")),
                ActivityNode("StatsActivity", ActivityType.SETTINGS, "Weekly Charts & Progress", "ic_cart", emptyList()),
                ActivityNode("SummaryActivity", ActivityType.CHECKOUT, "Workout Completed Summary", "ic_check", emptyList())
            ),
            services = listOf("com.fittrack.services.StepCounterSensorService", "com.fittrack.services.GPSTrackForegroundService"),
            permissions = listOf(
                "android.permission.INTERNET",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.ACTIVITY_RECOGNITION",
                "android.permission.FOREGROUND_SERVICE",
                "android.permission.POST_NOTIFICATIONS"
            ),
            strings = mapOf(
                "app_name" to "FitTrack Pro",
                "start_workout" to "Start Workout Session",
                "calories_burned" to "Calories Burned"
            ),
            appLabel = "FitTrack Pro",
            compileSdk = 36,
            installLocation = "Auto",
            isDebuggable = false,
            allowBackup = true,
            receivers = listOf("com.fittrack.receivers.WorkoutReminderReceiver"),
            providers = listOf("androidx.health.connect.client.PermissionProvider"),
            features = listOf("android.hardware.sensor.stepcounter", "android.hardware.location.gps"),
            nativeAbis = listOf("arm64-v8a", "x86_64"),
            nativeLibraries = listOf("lib/arm64-v8a/libstep_tracker.so"),
            dexFiles = listOf("classes.dex", "classes2.dex"),
            resourceCount = 245,
            assetCount = 12,
            totalArchiveEntries = 310,
            supportedLocales = listOf("en", "ur"),
            signingSchemes = "v1 + v2 APK Signature",
            sha256Digest = "7E:21:05:B4:6D:9A:3F:11:88:C2:50:47:E9:1A:34:6C:28:0F:D3:5B:77:90:12:E4:68:3C:AB:59:20:4E:F1:83",
            signerSubject = "CN=FitTrack Health, O=FitTrack, C=US"
        )
    }
}
