package com.example.core.data

import com.example.core.model.AutomationHistoryEntity
import com.example.core.model.AutomationProfileEntity
import com.example.core.model.CleanupHistoryEntity
import com.example.core.model.PerformanceProfile
import com.example.core.model.ScriptCategory
import com.example.core.model.ScriptLogEntity
import com.example.core.model.ShellScriptEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class XtsRepository(
    private val db: AppDatabase,
    val settingsStore: SettingsDataStore
) {
    val scripts: Flow<List<ShellScriptEntity>> = db.shellScriptDao().observeAll()
    val scriptLogs: Flow<List<ScriptLogEntity>> = db.scriptLogDao().observeRecent()
    val cleanupHistory: Flow<List<CleanupHistoryEntity>> = db.cleanupHistoryDao().observeRecent()
    val automationProfiles: Flow<List<AutomationProfileEntity>> = db.automationProfileDao().observeAll()
    val automationHistory: Flow<List<AutomationHistoryEntity>> = db.automationHistoryDao().observeRecent()

    suspend fun seedDefaultsIfEmpty() {
        if (db.shellScriptDao().count() == 0) {
            db.shellScriptDao().insertAll(defaultBuiltInScripts())
        }
        if (db.automationProfileDao().count() == 0) {
            db.automationProfileDao().insert(
                AutomationProfileEntity(
                    name = "Esports Focus",
                    description = "0.5x animations, performance monitoring, pointer speed +2.",
                    performanceProfileId = PerformanceProfile.PERFORMANCE.id,
                    animationScale = 0.5f,
                    pointerSpeed = 2,
                    targetDpi = null,
                    isActive = false
                )
            )
            db.automationProfileDao().insert(
                AutomationProfileEntity(
                    name = "Daily Balanced",
                    description = "Default 1.0x animations and standard pointer speed.",
                    performanceProfileId = PerformanceProfile.BALANCED.id,
                    animationScale = 1.0f,
                    pointerSpeed = 0,
                    targetDpi = null,
                    isActive = false
                )
            )
        }
    }

    suspend fun saveScript(script: ShellScriptEntity): Long {
        return if (script.id == 0L) {
            db.shellScriptDao().insert(script.copy(updatedAtMs = System.currentTimeMillis()))
        } else {
            db.shellScriptDao().update(script.copy(updatedAtMs = System.currentTimeMillis()))
            script.id
        }
    }

    suspend fun deleteScript(script: ShellScriptEntity) = db.shellScriptDao().delete(script)

    suspend fun recordScriptLog(log: ScriptLogEntity) = db.scriptLogDao().insert(log)

    suspend fun clearScriptLogs() = db.scriptLogDao().clearAll()

    suspend fun recordCleanup(filesDeleted: Int, bytesReclaimed: Long, summary: String) {
        db.cleanupHistoryDao().insert(
            CleanupHistoryEntity(
                filesDeletedCount = filesDeleted,
                bytesReclaimed = bytesReclaimed,
                summary = summary
            )
        )
    }

    suspend fun saveAutomationProfile(profile: AutomationProfileEntity): Long {
        return if (profile.id == 0L) {
            db.automationProfileDao().insert(profile.copy(updatedAtMs = System.currentTimeMillis()))
        } else {
            db.automationProfileDao().update(profile.copy(updatedAtMs = System.currentTimeMillis()))
            profile.id
        }
    }

    suspend fun deleteAutomationProfile(profile: AutomationProfileEntity) {
        db.automationProfileDao().delete(profile)
    }

    suspend fun setActiveAutomationProfile(id: Long?, profileName: String, result: String) {
        if (id == null) {
            db.automationProfileDao().deactivateAll()
            db.automationHistoryDao().insert(
                AutomationHistoryEntity(profileName = profileName, action = "DEACTIVATE", result = result)
            )
        } else {
            db.automationProfileDao().setSingleActive(id)
            db.automationHistoryDao().insert(
                AutomationHistoryEntity(profileName = profileName, action = "ACTIVATE", result = result)
            )
        }
    }

    suspend fun exportAutomationProfilesJson(profiles: List<AutomationProfileEntity>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(JSONObject().apply {
                put("name", p.name)
                put("description", p.description)
                put("performanceProfileId", p.performanceProfileId)
                put("animationScale", p.animationScale.toDouble())
                put("pointerSpeed", p.pointerSpeed)
                put("targetDpi", p.targetDpi ?: JSONObject.NULL)
            })
        }
        return JSONObject().apply {
            put("engine", "XTS AUTO ENGINE V3.0")
            put("profiles", arr)
        }.toString(2)
    }

    suspend fun importAutomationProfilesJson(json: String): Int {
        return runCatching {
            val root = JSONObject(json)
            val arr = root.getJSONArray("profiles")
            var imported = 0
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val targetDpi = if (o.isNull("targetDpi")) null else o.optInt("targetDpi").takeIf { it in 240..640 }
                saveAutomationProfile(
                    AutomationProfileEntity(
                        name = o.optString("name", "Imported Profile").take(40),
                        description = o.optString("description", "").take(160),
                        performanceProfileId = o.optString("performanceProfileId", PerformanceProfile.BALANCED.id),
                        animationScale = o.optDouble("animationScale", 1.0).toFloat().coerceIn(0f, 1.5f),
                        pointerSpeed = o.optInt("pointerSpeed", 0).coerceIn(-7, 7),
                        targetDpi = targetDpi
                    )
                )
                imported++
            }
            imported
        }.getOrDefault(0)
    }

    private fun defaultBuiltInScripts(): List<ShellScriptEntity> = listOf(
        ShellScriptEntity(
            title = "Device Summary",
            category = ScriptCategory.DEVICE_INFO.id,
            description = "Prints model, Android release, SDK, and security patch.",
            content = "getprop ro.product.manufacturer\ngetprop ro.product.model\ngetprop ro.build.version.release\ngetprop ro.build.version.sdk\ngetprop ro.build.version.security_patch",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Inspect Display Config",
            category = ScriptCategory.DISPLAY.id,
            description = "Shows physical and override window size and density.",
            content = "wm size\nwm density",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Reset Display Overrides",
            category = ScriptCategory.DISPLAY.id,
            description = "Restores native resolution and DPI safely.",
            content = "wm size reset\nwm density reset",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Check Pointer Speed",
            category = ScriptCategory.INPUT.id,
            description = "Reads the Android pointer_speed system setting.",
            content = "settings get system pointer_speed",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Animation Scales Report",
            category = ScriptCategory.PERFORMANCE.id,
            description = "Reads current window, transition, and animator scales.",
            content = "settings get global window_animation_scale\nsettings get global transition_animation_scale\nsettings get global animator_duration_scale",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Memory Snapshot",
            category = ScriptCategory.PERFORMANCE.id,
            description = "Shows kernel MemInfo summary (read-only).",
            content = "cat /proc/meminfo | head -n 12",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Storage Partition Usage",
            category = ScriptCategory.STORAGE.id,
            description = "Displays mounted data storage availability.",
            content = "df -h /data /storage/emulated/0",
            isBuiltIn = true
        ),
        ShellScriptEntity(
            title = "Thermal & Battery Status",
            category = ScriptCategory.MAINTENANCE.id,
            description = "Reads dumpsys battery state safely.",
            content = "dumpsys battery",
            isBuiltIn = true
        )
    )
}
