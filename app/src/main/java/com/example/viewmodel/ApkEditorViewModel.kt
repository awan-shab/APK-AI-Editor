package com.example.viewmodel

import android.app.Application
import android.content.Context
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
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

    fun loadCustomApk(fileName: String, packageName: String) {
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
            signedStatus = "v1+v2 Signature Valid (Secure)",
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
            )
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
            signedStatus = "v2 Signature Valid",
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
            )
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
            )
        )
    }
}
