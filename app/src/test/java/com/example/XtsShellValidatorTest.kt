package com.example

import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.CommandRiskLevel
import com.example.core.model.DeviceTelemetry
import com.example.core.model.DisplayBackup
import com.example.core.shizuku.ShizukuManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XtsShellValidatorTest {

    @Test
    fun safeReadOnlyCommandsAreMarkedSafe() {
        val res = ShizukuManager.validateCommand("getprop ro.product.model\nwm size\ndumpsys battery")
        assertEquals(CommandRiskLevel.SAFE, res.risk)
        assertTrue(res.reasons.isEmpty())
    }

    @Test
    fun systemModifyingCommandsRequireCaution() {
        val res = ShizukuManager.validateCommand("wm density 400")
        assertEquals(CommandRiskLevel.CAUTION, res.risk)
        assertTrue(res.reasons.isNotEmpty())
    }

    @Test
    fun settingsPutCommandRequiresCaution() {
        val res = ShizukuManager.validateCommand("settings put global window_animation_scale 0.5")
        assertEquals(CommandRiskLevel.CAUTION, res.risk)
    }

    @Test
    fun destructiveCommandsAreBlocked() {
        assertEquals(CommandRiskLevel.BLOCKED, ShizukuManager.validateCommand("rm -rf /").risk)
        assertEquals(CommandRiskLevel.BLOCKED, ShizukuManager.validateCommand("rm -rf /system").risk)
        assertEquals(CommandRiskLevel.BLOCKED, ShizukuManager.validateCommand("dd if=/dev/zero of=/dev/block/sda").risk)
        assertEquals(CommandRiskLevel.BLOCKED, ShizukuManager.validateCommand("reboot bootloader").risk)
        assertEquals(CommandRiskLevel.BLOCKED, ShizukuManager.validateCommand("su -c id").risk)
    }

    @Test
    fun byteFormatterProducesHumanReadableUnits() {
        assertEquals("0 B", DeviceTelemetryProvider.formatBytes(0))
        assertEquals("512 B", DeviceTelemetryProvider.formatBytes(512))
        assertEquals("1.0 KB", DeviceTelemetryProvider.formatBytes(1024))
        assertEquals("4.0 GB", DeviceTelemetryProvider.formatBytes(4L * 1024 * 1024 * 1024))
    }

    @Test
    fun telemetryAndDisplayBackupCalculationsAreSafeOnZero() {
        val t = DeviceTelemetry()
        assertEquals(0f, t.ramUsedFraction, 0.0001f)
        assertEquals(0f, t.storageUsedFraction, 0.0001f)
        assertFalse(DisplayBackup().isValid)
        assertTrue(DisplayBackup(720, 1604, 320, 1L).isValid)
    }
}
