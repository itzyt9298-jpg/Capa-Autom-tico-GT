package com.example.core.shizuku

import android.content.Context
import android.content.pm.PackageManager
import com.example.core.model.CommandRiskLevel
import com.example.core.model.CommandValidationResult
import com.example.core.model.ShellExecutionResult
import com.example.core.model.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method

class ShizukuManager(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_PERMISSION = 3001

        private val BLOCKED_PATTERNS = listOf(
            Regex("""\brm\s+-[rfRF]*\s+/(\s|$|\*)"""),
            Regex("""\brm\s+-[rfRF]*\s+/system"""),
            Regex("""\brm\s+-[rfRF]*\s+/data"""),
            Regex("""\brm\s+-[rfRF]*\s+/vendor"""),
            Regex("""\bmkfs\b"""),
            Regex("""\bdd\s+if="""),
            Regex("""\bformat\b"""),
            Regex("""\breboot\s+(bootloader|recovery|edl|fastboot)\b"""),
            Regex("""\bfastboot\b"""),
            Regex("""\bflash\b"""),
            Regex("""\bmount\s+-o\s+remount,rw\b"""),
            Regex("""\bsu\b""")
        )

        private val CAUTION_PATTERNS = listOf(
            Regex("""\bwm[ \t]+(size|density)[ \t]+\S+"""),
            Regex("""\bsettings\s+(put|delete)\b"""),
            Regex("""\bpm\s+(uninstall|disable|clear|grant|revoke)\b"""),
            Regex("""\bcmd\s+"""),
            Regex("""\bam\s+force-stop\b"""),
            Regex("""\bsetprop\b"""),
            Regex("""\brm\s+""")
        )

        fun validateCommand(script: String): CommandValidationResult {
            val trimmed = script.trim()
            if (trimmed.isEmpty()) {
                return CommandValidationResult(CommandRiskLevel.SAFE, emptyList())
            }
            val blocked = mutableListOf<String>()
            BLOCKED_PATTERNS.forEach { regex ->
                if (regex.containsMatchIn(trimmed)) {
                    blocked.add("Matches blocked pattern: ${regex.pattern}")
                }
            }
            if (blocked.isNotEmpty()) {
                return CommandValidationResult(CommandRiskLevel.BLOCKED, blocked)
            }
            val cautions = mutableListOf<String>()
            CAUTION_PATTERNS.forEach { regex ->
                if (regex.containsMatchIn(trimmed)) {
                    cautions.add("Modifies system or package state (${regex.pattern.replace("\\b", "").replace("\\s+", " ")})")
                }
            }
            return if (cautions.isNotEmpty()) {
                CommandValidationResult(CommandRiskLevel.CAUTION, cautions.distinct())
            } else {
                CommandValidationResult(CommandRiskLevel.SAFE)
            }
        }
    }

    private val _status = MutableStateFlow(ShizukuStatus.NOT_INSTALLED)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _statusDetail = MutableStateFlow("Checking Shizuku installation…")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    private val _apiVersion = MutableStateFlow<Int?>(null)
    val apiVersion: StateFlow<Int?> = _apiVersion.asStateFlow()

    private var listenersRegistered = false
    @Volatile
    private var activeProcess: Process? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _status.value = ShizukuStatus.INACTIVE
        _statusDetail.value = "Shizuku binder disconnected. Start Shizuku service to reconnect."
        _apiVersion.value = null
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_PERMISSION) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                refreshStatus()
            } else {
                _status.value = ShizukuStatus.PERMISSION_REQUIRED
                _statusDetail.value = "Shizuku permission denied or revoked. Grant access to execute privileged shell commands."
            }
        }
    }

    fun registerListeners() {
        if (listenersRegistered) return
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
            listenersRegistered = true
        }
        refreshStatus()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        }
        listenersRegistered = false
    }

    fun isShizukuInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun refreshStatus(): ShizukuStatus {
        val installed = isShizukuInstalled()
        if (!installed) {
            _status.value = ShizukuStatus.NOT_INSTALLED
            _statusDetail.value = "Shizuku app ($SHIZUKU_PACKAGE) is not installed on this device."
            _apiVersion.value = null
            return _status.value
        }

        return try {
            val binderAlive = Shizuku.pingBinder()
            if (!binderAlive) {
                _status.value = ShizukuStatus.INACTIVE
                _statusDetail.value = "Shizuku is installed, but the service is not running. Start it via Wireless Debugging or ADB."
                _apiVersion.value = null
                ShizukuStatus.INACTIVE
            } else {
                val version = runCatching { Shizuku.getVersion() }.getOrNull()
                _apiVersion.value = version
                val isPreV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(false)
                if (isPreV11) {
                    _status.value = ShizukuStatus.CONNECTION_ERROR
                    _statusDetail.value = "Shizuku API is outdated (pre-v11). Please update Shizuku."
                    ShizukuStatus.CONNECTION_ERROR
                } else {
                    val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        _status.value = ShizukuStatus.ACTIVE
                        _statusDetail.value = "Connected via Shizuku API v${version ?: "?"} — shell execution ready."
                        ShizukuStatus.ACTIVE
                    } else {
                        _status.value = ShizukuStatus.PERMISSION_REQUIRED
                        _statusDetail.value = "Shizuku service is running. Tap Request Permission to authorize Capa Automático."
                        ShizukuStatus.PERMISSION_REQUIRED
                    }
                }
            }
        } catch (t: Throwable) {
            _status.value = ShizukuStatus.CONNECTION_ERROR
            _statusDetail.value = "Shizuku error: ${t.message ?: t.javaClass.simpleName}"
            ShizukuStatus.CONNECTION_ERROR
        }
    }

    fun requestPermission(): Boolean {
        return runCatching {
            if (!Shizuku.pingBinder()) {
                refreshStatus()
                return false
            }
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                _statusDetail.value = "Permission was previously denied. Enable Capa Automático inside Shizuku app."
            }
            Shizuku.requestPermission(REQUEST_CODE_PERMISSION)
            true
        }.getOrElse {
            refreshStatus()
            false
        }
    }

    fun stopActiveProcess() {
        runCatching {
            activeProcess?.destroy()
            activeProcess = null
        }
    }

    suspend fun executeCommand(
        script: String,
        allowCaution: Boolean = true
    ): ShellExecutionResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val validation = validateCommand(script)
        if (validation.risk == CommandRiskLevel.BLOCKED) {
            return@withContext ShellExecutionResult(
                command = script,
                stdout = "",
                stderr = "Blocked by XTS safety validator:\n" + validation.reasons.joinToString("\n"),
                exitCode = -2,
                durationMs = System.currentTimeMillis() - start,
                wasBlocked = true
            )
        }
        if (validation.risk == CommandRiskLevel.CAUTION && !allowCaution) {
            return@withContext ShellExecutionResult(
                command = script,
                stdout = "",
                stderr = "Confirmation required for system-level command.",
                exitCode = -3,
                durationMs = System.currentTimeMillis() - start,
                wasBlocked = true
            )
        }

        val currentStatus = refreshStatus()
        if (currentStatus != ShizukuStatus.ACTIVE) {
            return@withContext ShellExecutionResult(
                command = script,
                stdout = "",
                stderr = "Shizuku is ${currentStatus.label}. ${_statusDetail.value}",
                exitCode = -1,
                durationMs = System.currentTimeMillis() - start
            )
        }

        runCatching {
            val process = createShizukuShellProcess(arrayOf("sh", "-c", script))
            activeProcess = process
            val outBuilder = StringBuilder()
            val errBuilder = StringBuilder()

            val outThread = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        if (outBuilder.length < 24_000) outBuilder.appendLine(line)
                    }
                }
            }
            val errThread = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        if (errBuilder.length < 16_000) errBuilder.appendLine(line)
                    }
                }
            }
            outThread.start()
            errThread.start()
            val exitCode = process.waitFor()
            outThread.join(1500)
            errThread.join(1500)
            activeProcess = null

            ShellExecutionResult(
                command = script,
                stdout = outBuilder.toString().trim(),
                stderr = errBuilder.toString().trim(),
                exitCode = exitCode,
                durationMs = System.currentTimeMillis() - start
            )
        }.getOrElse { error ->
            activeProcess = null
            ShellExecutionResult(
                command = script,
                stdout = "",
                stderr = "Execution failed: ${error.message ?: error.javaClass.simpleName}",
                exitCode = -1,
                durationMs = System.currentTimeMillis() - start
            )
        }
    }

    /**
     * Invokes Shizuku's remote shell process (`newProcess(String[], String[], String)`), which is
     * exposed on rikka.shizuku.Shizuku as a hidden/private static helper across Shizuku 12/13.
     */
    private fun createShizukuShellProcess(cmd: Array<String>): Process {
        val method: Method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        val result = method.invoke(null, cmd, null, null)
        return result as? Process ?: error("Shizuku did not return a remote process.")
    }

    suspend fun applyDisplayResolution(width: Int, height: Int): ShellExecutionResult {
        return executeCommand("wm size ${width}x${height}", allowCaution = true)
    }

    suspend fun applyDisplayDensity(dpi: Int): ShellExecutionResult {
        return executeCommand("wm density $dpi", allowCaution = true)
    }

    suspend fun resetDisplay(): ShellExecutionResult {
        return executeCommand("wm size reset && wm density reset", allowCaution = true)
    }

    suspend fun applyAnimationScale(scale: Float): ShellExecutionResult {
        val safeScale = scale.coerceIn(0f, 1.5f)
        val formatted = "%.2f".format(safeScale).replace(',', '.')
        return executeCommand(
            "settings put global window_animation_scale $formatted && " +
                "settings put global transition_animation_scale $formatted && " +
                "settings put global animator_duration_scale $formatted",
            allowCaution = true
        )
    }

    suspend fun applyPointerSpeed(speed: Int): ShellExecutionResult {
        val safe = speed.coerceIn(-7, 7)
        return executeCommand("settings put system pointer_speed $safe", allowCaution = true)
    }
}
