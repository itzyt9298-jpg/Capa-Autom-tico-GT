package com.example.core.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.InputDevice
import android.view.WindowManager
import com.example.core.model.DeviceTelemetry
import com.example.core.model.InputDeviceSummary
import com.example.core.model.LaunchableAppInfo
import java.io.File

class DeviceTelemetryProvider(private val context: Context) {

    fun captureTelemetry(): DeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val storageStats = readStorageStats()
        val displayStats = readDisplayStats()
        val batteryStats = readBatteryStats()
        val cpuStats = readCpuStats()
        val networkStatus = readNetworkStatus()
        val appsCount = readInstalledAppsCount()

        val devEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val winAnim = readGlobalSetting("window_animation_scale", "1.0")
        val transAnim = readGlobalSetting("transition_animation_scale", "1.0")
        val animDur = readGlobalSetting("animator_duration_scale", "1.0")
        val pointerSpeed = runCatching {
            Settings.System.getInt(context.contentResolver, "pointer_speed", 0)
        }.getOrDefault(0)

        return DeviceTelemetry(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            model = Build.MODEL.orEmpty(),
            deviceCodename = Build.DEVICE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            buildNumber = Build.DISPLAY.orEmpty(),
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/A",
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuMaxFreqMhz = cpuStats.maxFreqMhz,
            cpuCurFreqMhz = cpuStats.curFreqMhz,
            cpuModel = cpuStats.hardwareLabel,
            gpuInfo = detectGpuLabel(),
            ramTotalBytes = memInfo.totalMem,
            ramAvailableBytes = memInfo.availMem,
            storageTotalBytes = storageStats.first,
            storageAvailableBytes = storageStats.second,
            screenWidthPx = displayStats.width,
            screenHeightPx = displayStats.height,
            densityDpi = displayStats.densityDpi,
            refreshRateHz = displayStats.refreshRate,
            supportedRefreshRates = displayStats.supportedRates,
            batteryPercent = batteryStats.percent,
            batteryTempC = batteryStats.tempC,
            batteryVoltageMv = batteryStats.voltageMv,
            batteryHealthLabel = batteryStats.healthLabel,
            batteryTechnology = batteryStats.technology,
            isCharging = batteryStats.isCharging,
            networkStatus = networkStatus,
            installedAppsCount = appsCount,
            isLowRamDevice = am?.isLowRamDevice ?: false,
            isDeveloperOptionsEnabled = devEnabled,
            isAdbEnabled = adbEnabled,
            windowAnimScale = winAnim,
            transitionAnimScale = transAnim,
            animatorDurationScale = animDur,
            pointerSpeed = pointerSpeed,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun getInputDevices(): List<InputDeviceSummary> {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
        return inputManager.inputDeviceIds.toList().mapNotNull { id ->
            val device = inputManager.getInputDevice(id) ?: return@mapNotNull null
            val sources = device.sources
            val sourceLabels = buildList {
                if ((sources and InputDevice.SOURCE_TOUCHSCREEN) == InputDevice.SOURCE_TOUCHSCREEN) add("Touchscreen")
                if ((sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) add("Mouse")
                if ((sources and InputDevice.SOURCE_TOUCHPAD) == InputDevice.SOURCE_TOUCHPAD) add("Touchpad")
                if ((sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD) add("Keyboard")
                if ((sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) add("Gamepad")
                if ((sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) add("Joystick")
                if ((sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS) add("Stylus")
            }
            if (sourceLabels.isEmpty()) return@mapNotNull null
            val isExternal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) device.isExternal else false
            InputDeviceSummary(
                id = id,
                name = device.name ?: "Input Device #$id",
                sources = sourceLabels.joinToString(", "),
                isExternal = isExternal,
                isKeyboard = (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD,
                hasTouchscreen = (sources and InputDevice.SOURCE_TOUCHSCREEN) == InputDevice.SOURCE_TOUCHSCREEN,
                hasMouseOrPointer = (sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
                    (sources and InputDevice.SOURCE_TOUCHPAD) == InputDevice.SOURCE_TOUCHPAD
            )
        }
    }

    fun getLaunchableApps(): List<LaunchableAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        val gameKeywords = listOf("game", "free fire", "freefire", "pubg", "cod", "mobile", "arena", "clash", "roblox", "minecraft", "brawl", "genshin", "efootball")

        return resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val appInfo = info.activityInfo.applicationInfo
                val isCategoryGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appInfo.category == ApplicationInfo.CATEGORY_GAME
                } else false
                val matchesName = gameKeywords.any { label.lowercase().contains(it) || pkg.lowercase().contains(it) }
                LaunchableAppInfo(
                    packageName = pkg,
                    label = label,
                    isLikelyGame = isCategoryGame || matchesName
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<LaunchableAppInfo> { it.isLikelyGame }.thenBy { it.label.lowercase() })
    }

    fun formatTelemetryReport(t: DeviceTelemetry): String = buildString {
        appendLine("CAPA AUTOMÁTICO V3.0 — DEVICE REPORT")
        appendLine("Engine: XTS AUTO ENGINE | Dev: XTS FxTatico")
        appendLine("----------------------------------------")
        appendLine("Device: ${t.manufacturer} ${t.model} (${t.deviceCodename})")
        appendLine("Board / Hardware: ${t.board} / ${t.hardware}")
        appendLine("Android: ${t.androidVersion} (SDK ${t.sdkInt})")
        appendLine("Build: ${t.buildNumber}")
        appendLine("Security Patch: ${t.securityPatch}")
        appendLine("CPU: ${t.cpuModel} | ${t.cpuCores} cores | ${t.cpuAbi}")
        appendLine("RAM: ${formatBytes(t.ramUsedBytes)} / ${formatBytes(t.ramTotalBytes)}")
        appendLine("Storage: ${formatBytes(t.storageAvailableBytes)} free / ${formatBytes(t.storageTotalBytes)}")
        appendLine("Display: ${t.resolutionText} @ ${t.densityDpi} DPI (${"%.0f".format(t.refreshRateHz)} Hz)")
        appendLine("Battery: ${t.batteryPercent}% | ${"%.1f".format(t.batteryTempC)}°C | ${t.batteryHealthLabel}")
        appendLine("Network: ${t.networkStatus}")
        appendLine("Animations: win=${t.windowAnimScale}, trans=${t.transitionAnimScale}, anim=${t.animatorDurationScale}")
    }

    private fun readStorageStats(): Pair<Long, Long> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.blockCountLong * stat.blockSizeLong
            val available = stat.availableBlocksLong * stat.blockSizeLong
            total to available
        }.getOrDefault(0L to 0L)
    }

    private data class DisplayInfoRaw(
        val width: Int,
        val height: Int,
        val densityDpi: Int,
        val refreshRate: Float,
        val supportedRates: List<Float>
    )

    private fun readDisplayStats(): DisplayInfoRaw {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = context.resources.displayMetrics
        val width: Int
        val height: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val bounds = wm?.maximumWindowMetrics?.bounds
            width = bounds?.width() ?: metrics.widthPixels
            height = bounds?.height() ?: metrics.heightPixels
        } else {
            val realMetrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            display?.getRealMetrics(realMetrics)
            width = if (realMetrics.widthPixels > 0) realMetrics.widthPixels else metrics.widthPixels
            height = if (realMetrics.heightPixels > 0) realMetrics.heightPixels else metrics.heightPixels
        }
        val currentRate = display?.refreshRate ?: 60f
        val supportedRates = display?.supportedModes
            ?.map { it.refreshRate }
            ?.distinct()
            ?.sorted()
            ?: listOf(currentRate)

        return DisplayInfoRaw(
            width = width,
            height = height,
            densityDpi = metrics.densityDpi,
            refreshRate = currentRate,
            supportedRates = supportedRates
        )
    }

    private data class BatteryInfoRaw(
        val percent: Int,
        val tempC: Float,
        val voltageMv: Int,
        val healthLabel: String,
        val technology: String,
        val isCharging: Boolean
    )

    private fun readBatteryStats(): BatteryInfoRaw {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        return BatteryInfoRaw(
            percent = percent.coerceIn(0, 100),
            tempC = tempTenths / 10f,
            voltageMv = voltage,
            healthLabel = healthLabel,
            technology = tech.ifBlank { "Li-ion" },
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        )
    }

    private data class CpuInfoRaw(
        val hardwareLabel: String,
        val maxFreqMhz: Int,
        val curFreqMhz: Int
    )

    private fun readCpuStats(): CpuInfoRaw {
        val maxKhz = readSysInt("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
        val curKhz = readSysInt("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
        val socLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val socModel = Build.SOC_MODEL
            val socMfg = Build.SOC_MANUFACTURER
            listOf(socMfg, socModel).filter { it.isNotBlank() && it != "unknown" }.joinToString(" ")
        } else ""
        val fallbackLabel = socLabel.ifBlank {
            runCatching {
                File("/proc/cpuinfo").useLines { lines ->
                    lines.firstOrNull { it.startsWith("Hardware", ignoreCase = true) || it.startsWith("model name", ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.trim()
                }
            }.getOrNull().orEmpty()
        }.ifBlank { Build.HARDWARE.orEmpty().uppercase().ifBlank { "ARM64 Processor" } }

        return CpuInfoRaw(
            hardwareLabel = fallbackLabel,
            maxFreqMhz = maxKhz / 1000,
            curFreqMhz = curKhz / 1000
        )
    }

    private fun readSysInt(path: String): Int {
        return runCatching {
            val file = File(path)
            if (file.canRead()) file.readText().trim().toIntOrNull() ?: 0 else 0
        }.getOrDefault(0)
    }

    private fun detectGpuLabel(): String {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else ""
        return when {
            soc.contains("MT", true) || Build.HARDWARE.contains("mt", true) -> "MediaTek / Mali-class GPU (OEM)"
            soc.contains("SM", true) || Build.HARDWARE.contains("qcom", true) -> "Qualcomm Adreno-class GPU (OEM)"
            Build.HARDWARE.contains("exynos", true) -> "Samsung Exynos / Xclipse-Mali GPU"
            else -> "${Build.HARDWARE.uppercase()} Graphics (no OC)"
        }
    }

    private fun readNetworkStatus(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "Unknown"
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Active"
            else -> "Connected"
        }
    }

    private fun readInstalledAppsCount(): Int {
        return runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0)).size
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0).size
            }
        }.getOrDefault(0)
    }

    private fun readGlobalSetting(key: String, default: String): String {
        return runCatching {
            Settings.Global.getString(context.contentResolver, key) ?: default
        }.getOrDefault(default)
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var value = bytes.toDouble()
            var unitIndex = 0
            while (value >= 1024.0 && unitIndex < units.lastIndex) {
                value /= 1024.0
                unitIndex++
            }
            return if (unitIndex == 0) "${value.toLong()} B" else "${"%.1f".format(value)} ${units[unitIndex]}"
        }
    }
}
