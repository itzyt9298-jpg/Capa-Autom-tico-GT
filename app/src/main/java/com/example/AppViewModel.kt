package com.example

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.cleaner.SafeStorageScanner
import com.example.core.data.XtsRepository
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.AutomationHistoryEntity
import com.example.core.model.AutomationProfileEntity
import com.example.core.model.CleanableFileItem
import com.example.core.model.CleanupHistoryEntity
import com.example.core.model.DeviceTelemetry
import com.example.core.model.DisplayBackup
import com.example.core.model.DisplayPreset
import com.example.core.model.GamingSessionState
import com.example.core.model.InputDeviceSummary
import com.example.core.model.LaunchableAppInfo
import com.example.core.model.PerformanceProfile
import com.example.core.model.RgbMode
import com.example.core.model.ScriptLogEntity
import com.example.core.model.ShellExecutionResult
import com.example.core.model.ShellScriptEntity
import com.example.core.model.ShizukuStatus
import com.example.core.model.StorageCategorySummary
import com.example.core.model.TouchComparisonSnapshot
import com.example.core.model.UserSettingsState
import com.example.core.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(
    private val repository: XtsRepository,
    private val telemetryProvider: DeviceTelemetryProvider,
    val shizukuManager: ShizukuManager,
    private val storageScanner: SafeStorageScanner
) : ViewModel() {

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _inputDevices = MutableStateFlow<List<InputDeviceSummary>>(emptyList())
    val inputDevices: StateFlow<List<InputDeviceSummary>> = _inputDevices.asStateFlow()

    private val _launchableApps = MutableStateFlow<List<LaunchableAppInfo>>(emptyList())
    val launchableApps: StateFlow<List<LaunchableAppInfo>> = _launchableApps.asStateFlow()

    val shizukuStatus: StateFlow<ShizukuStatus> = shizukuManager.status
    val shizukuDetail: StateFlow<String> = shizukuManager.statusDetail
    val shizukuApiVersion: StateFlow<Int?> = shizukuManager.apiVersion

    val settings: StateFlow<UserSettingsState> = repository.settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettingsState())

    val scripts: StateFlow<List<ShellScriptEntity>> = repository.scripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scriptLogs: StateFlow<List<ScriptLogEntity>> = repository.scriptLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cleanupHistory: StateFlow<List<CleanupHistoryEntity>> = repository.cleanupHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationProfiles: StateFlow<List<AutomationProfileEntity>> = repository.automationProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationHistory: StateFlow<List<AutomationHistoryEntity>> = repository.automationHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cleanableFiles = MutableStateFlow<List<CleanableFileItem>>(emptyList())
    val cleanableFiles: StateFlow<List<CleanableFileItem>> = _cleanableFiles.asStateFlow()

    private val _storageSummaries = MutableStateFlow<List<StorageCategorySummary>>(emptyList())
    val storageSummaries: StateFlow<List<StorageCategorySummary>> = _storageSummaries.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isExecutingShell = MutableStateFlow(false)
    val isExecutingShell: StateFlow<Boolean> = _isExecutingShell.asStateFlow()

    private val _lastShellResult = MutableStateFlow<ShellExecutionResult?>(null)
    val lastShellResult: StateFlow<ShellExecutionResult?> = _lastShellResult.asStateFlow()

    private val _gamingSession = MutableStateFlow(GamingSessionState())
    val gamingSession: StateFlow<GamingSessionState> = _gamingSession.asStateFlow()

    private val _beforeTouchSnapshot = MutableStateFlow<TouchComparisonSnapshot?>(null)
    val beforeTouchSnapshot: StateFlow<TouchComparisonSnapshot?> = _beforeTouchSnapshot.asStateFlow()

    private val _afterTouchSnapshot = MutableStateFlow<TouchComparisonSnapshot?>(null)
    val afterTouchSnapshot: StateFlow<TouchComparisonSnapshot?> = _afterTouchSnapshot.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var sessionTimerJob: Job? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.seedDefaultsIfEmpty()
                shizukuManager.registerListeners()
                val snap = telemetryProvider.captureTelemetry()
                _telemetry.value = snap
                _inputDevices.value = telemetryProvider.getInputDevices()
                _launchableApps.value = telemetryProvider.getLaunchableApps()
            }
            delay(550)
            _isReady.value = true
        }
    }

    override fun onCleared() {
        super.onCleared()
        sessionTimerJob?.cancel()
        shizukuManager.unregisterListeners()
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _events.emit(msg) }
    }

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            shizukuManager.refreshStatus()
            val snap = telemetryProvider.captureTelemetry()
            _telemetry.value = snap
            _inputDevices.value = telemetryProvider.getInputDevices()
        }
    }

    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _launchableApps.value = telemetryProvider.getLaunchableApps()
        }
    }

    fun requestShizukuPermission() {
        val started = shizukuManager.requestPermission()
        if (!started) {
            emitMessage("Shizuku service is not active. Start Shizuku first.")
        }
    }

    fun formatTelemetryReport(): String = telemetryProvider.formatTelemetryReport(_telemetry.value)

    // Settings
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.settingsStore.setThemeMode(mode) }
    }

    fun setRgbMode(mode: RgbMode) {
        viewModelScope.launch { repository.settingsStore.setRgbMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.settingsStore.setLanguage(language) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setNotificationsEnabled(enabled) }
    }

    fun setDefaultProfile(profile: PerformanceProfile) {
        viewModelScope.launch { repository.settingsStore.setDefaultProfile(profile) }
    }

    fun applyPerformanceProfile(profile: PerformanceProfile, applySystemAnim: Boolean = false) {
        viewModelScope.launch {
            repository.settingsStore.setActiveProfile(profile)
            if (applySystemAnim && shizukuStatus.value == ShizukuStatus.ACTIVE) {
                val res = shizukuManager.applyAnimationScale(profile.animScale)
                refreshTelemetry()
                emitMessage(
                    if (res.exitCode == 0) "${profile.title} applied (anim ${profile.animScale}x)"
                    else "Profile saved locally; system anim failed: ${res.stderr}"
                )
            } else {
                emitMessage("${profile.title} activated")
            }
        }
    }

    fun applyAnimationScale(scale: Float) {
        viewModelScope.launch {
            val res = shizukuManager.applyAnimationScale(scale)
            refreshTelemetry()
            emitMessage(
                if (res.exitCode == 0) "System animation scale set to ${scale}x"
                else res.stderr.ifBlank { "Requires active Shizuku connection." }
            )
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            repository.settingsStore.resetAll()
            emitMessage("App settings reset to defaults")
        }
    }

    suspend fun exportSettingsJson(): String = repository.settingsStore.exportToJson()

    fun importSettingsJson(json: String) {
        viewModelScope.launch {
            val ok = repository.settingsStore.importFromJson(json)
            emitMessage(if (ok) "Settings backup restored" else "Invalid settings backup file")
        }
    }

    // Touch & Input
    fun saveTouchConfig(pointerSpeed: Int, xSens: Float, ySens: Float, applyViaShizuku: Boolean) {
        viewModelScope.launch {
            repository.settingsStore.setTouchConfig(pointerSpeed, xSens, ySens)
            if (applyViaShizuku) {
                val res = shizukuManager.applyPointerSpeed(pointerSpeed)
                refreshTelemetry()
                emitMessage(
                    if (res.exitCode == 0) "Pointer speed $pointerSpeed applied via Shizuku"
                    else "Saved app profile. System apply: ${res.stderr}"
                )
            } else {
                emitMessage("App X/Y sensitivity profile saved locally")
            }
        }
    }

    fun saveTouchSnapshot(isBefore: Boolean, avgLatencyMs: Long?, maxSwipePxPerSec: Float?) {
        val current = settings.value
        val snapshot = TouchComparisonSnapshot(
            label = if (isBefore) "BEFORE" else "AFTER",
            pointerSpeed = current.pointerSpeedLocal,
            xSensitivity = current.xSensitivity,
            ySensitivity = current.ySensitivity,
            avgLatencyMs = avgLatencyMs,
            maxSwipeSpeedPxPerSec = maxSwipePxPerSec
        )
        if (isBefore) _beforeTouchSnapshot.value = snapshot else _afterTouchSnapshot.value = snapshot
        emitMessage("${snapshot.label} comparison snapshot recorded")
    }

    // Display Control
    fun backupOriginalDisplay() {
        val t = _telemetry.value
        if (t.screenWidthPx > 0 && t.screenHeightPx > 0 && t.densityDpi > 0) {
            viewModelScope.launch {
                repository.settingsStore.saveDisplayBackup(
                    DisplayBackup(t.screenWidthPx, t.screenHeightPx, t.densityDpi, System.currentTimeMillis())
                )
                emitMessage("Original display configuration backed up")
            }
        }
    }

    fun buildSafeDisplayPresets(): List<DisplayPreset> {
        val t = _telemetry.value
        val w = t.screenWidthPx.coerceAtLeast(720)
        val h = t.screenHeightPx.coerceAtLeast(1600)
        val dpi = t.densityDpi.coerceAtLeast(320)
        val aspect = h.toFloat() / w.toFloat()
        val hdH = (720 * aspect).toInt() and 0xFFFE
        val fhdH = (1080 * aspect).toInt() and 0xFFFE

        return listOf(
            DisplayPreset("native", "Native Default", w, h, dpi, "Device factory size & density"),
            DisplayPreset("compact_hd", "720p Efficiency", 720, hdH.coerceAtLeast(1280), 300, "Lower GPU fill-rate, balanced readability"),
            DisplayPreset("sharp_fhd", "1080p Sharp", 1080, fhdH.coerceAtLeast(1920), 420, "Higher UI workspace (if panel supports)"),
            DisplayPreset("wide_dpi", "Competitive Workspace", w, h, (dpi - 40).coerceAtLeast(260), "Slightly smaller UI elements"),
            DisplayPreset("large_ui", "Comfort Large UI", w, h, (dpi + 40).coerceAtMost(560), "Larger text & buttons")
        )
    }

    fun applyDisplayConfig(width: Int?, height: Int?, dpi: Int?) {
        viewModelScope.launch {
            if (!settings.value.displayBackup.isValid) {
                backupOriginalDisplay()
            }
            val commands = buildList {
                if (width != null && height != null && width in 480..2400 && height in 800..4000) {
                    add("wm size ${width}x${height}")
                }
                if (dpi != null && dpi in 240..640) {
                    add("wm density $dpi")
                }
            }
            if (commands.isEmpty()) {
                emitMessage("Invalid resolution or DPI value")
                return@launch
            }
            val res = shizukuManager.executeCommand(commands.joinToString(" && "), allowCaution = true)
            refreshTelemetry()
            emitMessage(
                if (res.exitCode == 0) "Display configuration applied via Shizuku"
                else res.stderr.ifBlank { "Display change requires active Shizuku" }
            )
        }
    }

    fun restoreOriginalDisplay() {
        viewModelScope.launch {
            val res = shizukuManager.resetDisplay()
            refreshTelemetry()
            emitMessage(
                if (res.exitCode == 0) "Display reset to factory resolution & DPI"
                else res.stderr.ifBlank { "Run ADB recovery command manually if Shizuku is offline" }
            )
        }
    }

    // Cleaner
    fun scanAppCacheAndTemp() {
        viewModelScope.launch {
            _isScanning.value = true
            val result = storageScanner.scanAppAndTempTargets()
            _cleanableFiles.value = result.files
            _storageSummaries.value = result.summaries
            _isScanning.value = false
            emitMessage("Scan complete: ${result.files.size} safe items found")
        }
    }

    fun scanSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            val result = storageScanner.scanSafTree(treeUri)
            _cleanableFiles.value = result.files
            _storageSummaries.value = result.summaries
            _isScanning.value = false
            emitMessage("Folder analysis complete: ${result.files.size} candidate items")
        }
    }

    fun toggleCleanFileSelection(id: String) {
        _cleanableFiles.value = _cleanableFiles.value.map {
            if (it.id == id) it.copy(selected = !it.selected) else it
        }
    }

    fun selectAllCleanable(categoryFilter: String?, select: Boolean) {
        _cleanableFiles.value = _cleanableFiles.value.map { item ->
            if (categoryFilter == null || item.category == categoryFilter) item.copy(selected = select) else item
        }
    }

    fun deleteSelectedCleanableFiles() {
        viewModelScope.launch {
            val snapshot = _cleanableFiles.value
            val (deleted, bytes) = storageScanner.deleteSelectedFiles(snapshot)
            if (deleted > 0) {
                repository.recordCleanup(
                    filesDeleted = deleted,
                    bytesReclaimed = bytes,
                    summary = "Removed $deleted user-confirmed file(s)"
                )
            }
            _cleanableFiles.value = snapshot.filterNot { it.selected }
            refreshTelemetry()
            emitMessage("Cleaned $deleted file(s), freed ${DeviceTelemetryProvider.formatBytes(bytes)}")
        }
    }

    // Shell Engine
    fun saveScript(script: ShellScriptEntity) {
        viewModelScope.launch {
            repository.saveScript(script)
            emitMessage("Script '${script.title}' saved")
        }
    }

    fun deleteScript(script: ShellScriptEntity) {
        viewModelScope.launch {
            repository.deleteScript(script)
            emitMessage("Script '${script.title}' deleted")
        }
    }

    fun executeShellScript(title: String, command: String, allowCaution: Boolean = true) {
        if (_isExecutingShell.value) return
        viewModelScope.launch {
            _isExecutingShell.value = true
            val result = shizukuManager.executeCommand(command, allowCaution = allowCaution)
            _lastShellResult.value = result
            repository.recordScriptLog(
                ScriptLogEntity(
                    scriptTitle = title,
                    command = command,
                    stdout = result.stdout,
                    stderr = result.stderr,
                    exitCode = result.exitCode,
                    durationMs = result.durationMs
                )
            )
            _isExecutingShell.value = false
        }
    }

    fun stopShellExecution() {
        shizukuManager.stopActiveProcess()
        _isExecutingShell.value = false
        emitMessage("Stop signal sent to shell process")
    }

    fun clearShellLogs() {
        viewModelScope.launch { repository.clearScriptLogs() }
    }

    // Gaming Session
    fun togglePinnedGame(pkg: String) {
        viewModelScope.launch { repository.settingsStore.togglePinnedGame(pkg) }
    }

    fun startGamingSession(profile: PerformanceProfile) {
        refreshTelemetry()
        val t = _telemetry.value
        _gamingSession.value = GamingSessionState(
            isActive = true,
            startedAtMs = System.currentTimeMillis(),
            elapsedSeconds = 0L,
            startRamUsedMb = t.ramUsedBytes / (1024 * 1024),
            startBatteryPercent = t.batteryPercent,
            startTempC = t.batteryTempC,
            activeProfile = profile
        )
        applyPerformanceProfile(profile, applySystemAnim = shizukuStatus.value == ShizukuStatus.ACTIVE)
        sessionTimerJob?.cancel()
        sessionTimerJob = viewModelScope.launch {
            while (isActive && _gamingSession.value.isActive) {
                delay(1000L)
                val current = _gamingSession.value
                val elapsed = (System.currentTimeMillis() - current.startedAtMs) / 1000L
                _gamingSession.value = current.copy(elapsedSeconds = elapsed)
                if (elapsed % 10L == 0L) {
                    refreshTelemetry()
                }
            }
        }
    }

    fun stopGamingSessionAndRestore() {
        sessionTimerJob?.cancel()
        _gamingSession.value = GamingSessionState(isActive = false)
        applyPerformanceProfile(settings.value.defaultProfile, applySystemAnim = shizukuStatus.value == ShizukuStatus.ACTIVE)
        emitMessage("Gaming session ended & previous profile restored")
    }

    fun markLaunchedApp(label: String) {
        _gamingSession.value = _gamingSession.value.copy(lastLaunchedApp = label)
    }

    // Automation Engine
    fun saveAutomationProfile(profile: AutomationProfileEntity) {
        viewModelScope.launch {
            repository.saveAutomationProfile(profile)
            emitMessage("Profile '${profile.name}' saved")
        }
    }

    fun deleteAutomationProfile(profile: AutomationProfileEntity) {
        viewModelScope.launch {
            repository.deleteAutomationProfile(profile)
            emitMessage("Profile '${profile.name}' removed")
        }
    }

    fun activateAutomationProfile(profile: AutomationProfileEntity) {
        viewModelScope.launch {
            val perf = PerformanceProfile.entries.find { it.id == profile.performanceProfileId }
                ?: PerformanceProfile.BALANCED
            repository.settingsStore.setActiveProfile(perf)
            repository.settingsStore.setTouchConfig(
                profile.pointerSpeed,
                settings.value.xSensitivity,
                settings.value.ySensitivity
            )
            val resultSummary = if (shizukuStatus.value == ShizukuStatus.ACTIVE) {
                val r1 = shizukuManager.applyAnimationScale(profile.animationScale)
                val r2 = shizukuManager.applyPointerSpeed(profile.pointerSpeed)
                val r3 = profile.targetDpi?.let { shizukuManager.applyDisplayDensity(it) }
                val ok = r1.exitCode == 0 && r2.exitCode == 0 && (r3 == null || r3.exitCode == 0)
                if (ok) "Applied via Shizuku" else "Partial apply (check Shizuku logs)"
            } else {
                "Activated locally (Shizuku offline)"
            }
            repository.setActiveAutomationProfile(profile.id, profile.name, resultSummary)
            refreshTelemetry()
            emitMessage("${profile.name}: $resultSummary")
        }
    }

    fun deactivateAutomationProfile(profile: AutomationProfileEntity) {
        viewModelScope.launch {
            val defaultPerf = settings.value.defaultProfile
            repository.settingsStore.setActiveProfile(defaultPerf)
            val summary = if (shizukuStatus.value == ShizukuStatus.ACTIVE) {
                shizukuManager.applyAnimationScale(1.0f)
                shizukuManager.applyPointerSpeed(0)
                "Restored defaults via Shizuku"
            } else {
                "Deactivated locally"
            }
            repository.setActiveAutomationProfile(null, profile.name, summary)
            refreshTelemetry()
            emitMessage("${profile.name} deactivated")
        }
    }

    suspend fun exportAutomationJson(): String = repository.exportAutomationProfilesJson(automationProfiles.value)

    fun importAutomationJson(json: String) {
        viewModelScope.launch {
            val count = repository.importAutomationProfilesJson(json)
            emitMessage(if (count > 0) "Imported $count automation profile(s)" else "No valid profiles found")
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AppViewModel(
                    repository = container.repository,
                    telemetryProvider = container.telemetryProvider,
                    shizukuManager = container.shizukuManager,
                    storageScanner = container.storageScanner
                ) as T
            }
        }
    }
}
