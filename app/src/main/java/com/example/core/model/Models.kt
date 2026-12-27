package com.example.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ShizukuStatus(val label: String) {
    ACTIVE("ACTIVE"),
    INACTIVE("INACTIVE"),
    PERMISSION_REQUIRED("PERMISSION REQUIRED"),
    NOT_INSTALLED("NOT INSTALLED"),
    CONNECTION_ERROR("CONNECTION ERROR")
}

enum class PerformanceProfile(val id: String, val title: String, val animScale: Float) {
    BALANCED("balanced", "BALANCED MODE", 1.0f),
    PERFORMANCE("performance", "PERFORMANCE MODE", 0.5f),
    BATTERY_SAVER("battery_saver", "BATTERY SAVER MODE", 1.0f),
    CUSTOM("custom", "CUSTOM", 0.5f)
}

enum class AppThemeMode(val id: String, val label: String) {
    OLED_BLACK("oled_black", "OLED Black"),
    CRIMSON_CARBON("crimson_carbon", "Crimson Carbon"),
    STEALTH_SLATE("stealth_slate", "Stealth Slate")
}

enum class RgbMode(val id: String, val label: String) {
    OFF("off", "Off"),
    CRIMSON_PULSE("crimson_pulse", "Crimson Pulse"),
    SPECTRUM("spectrum", "RGB Spectrum")
}

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    PT_BR("pt-BR", "Português (BR)"),
    ES("es", "Español")
}

enum class ScriptCategory(val id: String, val label: String) {
    DEVICE_INFO("DEVICE INFORMATION", "Device Info"),
    DISPLAY("DISPLAY CONTROL", "Display"),
    INPUT("INPUT SETTINGS", "Input"),
    PERFORMANCE("PERFORMANCE DIAGNOSTICS", "Performance"),
    STORAGE("STORAGE MANAGEMENT", "Storage"),
    MAINTENANCE("SYSTEM MAINTENANCE", "Maintenance")
}

enum class CommandRiskLevel {
    SAFE,
    CAUTION,
    BLOCKED
}

data class CommandValidationResult(
    val risk: CommandRiskLevel,
    val reasons: List<String> = emptyList()
)

data class ShellExecutionResult(
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val wasBlocked: Boolean = false
)

data class InputDeviceSummary(
    val id: Int,
    val name: String,
    val sources: String,
    val isExternal: Boolean,
    val isKeyboard: Boolean,
    val hasTouchscreen: Boolean,
    val hasMouseOrPointer: Boolean
)

data class LaunchableAppInfo(
    val packageName: String,
    val label: String,
    val isLikelyGame: Boolean
)

data class StorageCategorySummary(
    val name: String,
    val bytes: Long,
    val fileCount: Int
)

data class CleanableFileItem(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val category: String,
    val sizeBytes: Long,
    val isSafDocument: Boolean = false,
    val selected: Boolean = false,
    val duplicateGroup: String? = null
)

data class DisplayBackup(
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val densityDpi: Int = 0,
    val savedAtMs: Long = 0L
) {
    val isValid: Boolean get() = widthPx > 0 && heightPx > 0 && densityDpi > 0
}

data class DisplayPreset(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int,
    val dpi: Int,
    val note: String
)

data class TouchComparisonSnapshot(
    val label: String,
    val pointerSpeed: Int,
    val xSensitivity: Float,
    val ySensitivity: Float,
    val avgLatencyMs: Long?,
    val maxSwipeSpeedPxPerSec: Float?
)

data class GamingSessionState(
    val isActive: Boolean = false,
    val startedAtMs: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val startRamUsedMb: Long = 0L,
    val startBatteryPercent: Int = 0,
    val startTempC: Float = 0f,
    val activeProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val lastLaunchedApp: String? = null
)

data class DeviceTelemetry(
    val manufacturer: String = "",
    val model: String = "",
    val deviceCodename: String = "",
    val board: String = "",
    val hardware: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val buildNumber: String = "",
    val securityPatch: String = "",
    val cpuAbi: String = "",
    val cpuCores: Int = 0,
    val cpuMaxFreqMhz: Int = 0,
    val cpuCurFreqMhz: Int = 0,
    val cpuModel: String = "",
    val gpuInfo: String = "Standard Android Graphics Pipeline",
    val ramTotalBytes: Long = 0L,
    val ramAvailableBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val storageAvailableBytes: Long = 0L,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val densityDpi: Int = 0,
    val refreshRateHz: Float = 60f,
    val supportedRefreshRates: List<Float> = emptyList(),
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryHealthLabel: String = "Unknown",
    val batteryTechnology: String = "Unknown",
    val isCharging: Boolean = false,
    val networkStatus: String = "Offline",
    val installedAppsCount: Int = 0,
    val isLowRamDevice: Boolean = false,
    val isDeveloperOptionsEnabled: Boolean = false,
    val isAdbEnabled: Boolean = false,
    val windowAnimScale: String = "1.0",
    val transitionAnimScale: String = "1.0",
    val animatorDurationScale: String = "1.0",
    val pointerSpeed: Int = 0,
    val updatedAtMs: Long = 0L
) {
    val ramUsedBytes: Long get() = (ramTotalBytes - ramAvailableBytes).coerceAtLeast(0L)
    val ramUsedFraction: Float
        get() = if (ramTotalBytes > 0L) ramUsedBytes.toFloat() / ramTotalBytes.toFloat() else 0f
    val storageUsedBytes: Long get() = (storageTotalBytes - storageAvailableBytes).coerceAtLeast(0L)
    val storageUsedFraction: Float
        get() = if (storageTotalBytes > 0L) storageUsedBytes.toFloat() / storageTotalBytes.toFloat() else 0f
    val resolutionText: String get() = "${screenWidthPx} × ${screenHeightPx}"
}

data class UserSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.OLED_BLACK,
    val rgbMode: RgbMode = RgbMode.CRIMSON_PULSE,
    val language: AppLanguage = AppLanguage.EN,
    val notificationsEnabled: Boolean = true,
    val defaultProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val activeProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val pointerSpeedLocal: Int = 0,
    val xSensitivity: Float = 1.0f,
    val ySensitivity: Float = 1.0f,
    val displayBackup: DisplayBackup = DisplayBackup(),
    val previousAnimScale: Float = 1.0f,
    val pinnedGamePackages: Set<String> = emptySet(),
    val responsibleUseAccepted: Boolean = true
)

@Entity(tableName = "shell_scripts")
data class ShellScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val description: String,
    val content: String,
    val isBuiltIn: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "script_logs")
data class ScriptLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scriptTitle: String,
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val executedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cleanup_history")
data class CleanupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filesDeletedCount: Int,
    val bytesReclaimed: Long,
    val summary: String,
    val cleanedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_profiles")
data class AutomationProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val performanceProfileId: String,
    val animationScale: Float,
    val pointerSpeed: Int,
    val targetDpi: Int?,
    val isActive: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_history")
data class AutomationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileName: String,
    val action: String,
    val result: String,
    val timestampMs: Long = System.currentTimeMillis()
)
