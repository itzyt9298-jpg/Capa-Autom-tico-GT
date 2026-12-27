package com.example.feature.performance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.DeviceTelemetry
import com.example.core.model.PerformanceProfile
import com.example.core.model.ShizukuStatus
import com.example.core.model.UserSettingsState
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsMetricCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMutedText

@Composable
fun PerformanceScreen(
    telemetry: DeviceTelemetry,
    settings: UserSettingsState,
    shizukuStatus: ShizukuStatus,
    onBack: () -> Unit,
    onSelectProfile: (PerformanceProfile, Boolean) -> Unit,
    onApplyAnimScale: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.mod_performance_mode),
            subtitle = "XTS PERFORMANCE ENGINE",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                XtsSectionHeader(title = "Select Performance Profile")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileOptionCard(
                        profile = PerformanceProfile.BALANCED,
                        description = stringResource(R.string.profile_balanced_desc),
                        selected = settings.activeProfile == PerformanceProfile.BALANCED,
                        onClick = { onSelectProfile(PerformanceProfile.BALANCED, shizukuStatus == ShizukuStatus.ACTIVE) }
                    )
                    ProfileOptionCard(
                        profile = PerformanceProfile.PERFORMANCE,
                        description = stringResource(R.string.profile_performance_desc),
                        selected = settings.activeProfile == PerformanceProfile.PERFORMANCE,
                        onClick = { onSelectProfile(PerformanceProfile.PERFORMANCE, shizukuStatus == ShizukuStatus.ACTIVE) }
                    )
                    ProfileOptionCard(
                        profile = PerformanceProfile.BATTERY_SAVER,
                        description = stringResource(R.string.profile_battery_desc),
                        selected = settings.activeProfile == PerformanceProfile.BATTERY_SAVER,
                        onClick = { onSelectProfile(PerformanceProfile.BATTERY_SAVER, shizukuStatus == ShizukuStatus.ACTIVE) }
                    )
                }
            }

            item {
                XtsSectionHeader(title = "Resource Diagnostics")
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsMetricCard(
                        label = "RAM",
                        value = "${(telemetry.ramUsedFraction * 100).toInt()}%",
                        detail = "${DeviceTelemetryProvider.formatBytes(telemetry.ramAvailableBytes)} free",
                        icon = Icons.Outlined.Memory,
                        progress = telemetry.ramUsedFraction,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    XtsMetricCard(
                        label = "STORAGE",
                        value = "${(telemetry.storageUsedFraction * 100).toInt()}%",
                        detail = "${DeviceTelemetryProvider.formatBytes(telemetry.storageAvailableBytes)} free",
                        icon = Icons.Outlined.Storage,
                        progress = telemetry.storageUsedFraction,
                        accent = XtsCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsMetricCard(
                        label = "THERMAL / BAT",
                        value = "${"%.1f".format(telemetry.batteryTempC)}°C",
                        detail = "${telemetry.batteryPercent}% • ${telemetry.batteryHealthLabel}",
                        icon = Icons.Outlined.BatteryChargingFull,
                        progress = telemetry.batteryPercent / 100f,
                        accent = if (telemetry.batteryTempC >= 40f) XtsAmber else XtsGreen,
                        modifier = Modifier.weight(1f)
                    )
                    XtsMetricCard(
                        label = "REFRESH RATE",
                        value = "${"%.0f".format(telemetry.refreshRateHz)} Hz",
                        detail = "${telemetry.cpuCores} CPU cores",
                        icon = Icons.Outlined.Speed,
                        accent = XtsCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "CPU & GPU Subsystem")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("CPU: ${telemetry.cpuModel.ifBlank { telemetry.hardware }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Arch / Cores: ${telemetry.cpuAbi} • ${telemetry.cpuCores} cores", style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                    if (telemetry.cpuMaxFreqMhz > 0) {
                        Text("Clock (sysfs): ${telemetry.cpuCurFreqMhz} / ${telemetry.cpuMaxFreqMhz} MHz", style = MaterialTheme.typography.bodySmall, color = XtsCyan)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("GPU: ${telemetry.gpuInfo}", style = MaterialTheme.typography.bodyMedium)
                    if (telemetry.isLowRamDevice) {
                        Spacer(modifier = Modifier.height(4.dp))
                        XtsStatusPill("LOW-RAM OPTIMIZED DEVICE", XtsAmber)
                    }
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(
                        title = "System Animation Scales",
                        trailing = "WIN ${telemetry.windowAnimScale}x"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Current: window=${telemetry.windowAnimScale}x, transition=${telemetry.transitionAnimScale}x, animator=${telemetry.animatorDurationScale}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = XtsMutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0f to "OFF", 0.5f to "0.5x", 1.0f to "1.0x").forEach { (scale, label) ->
                            XtsOutlinedButton(
                                text = label,
                                onClick = { onApplyAnimScale(scale) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                XtsCard {
                    Text(
                        text = stringResource(R.string.perf_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = XtsAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileOptionCard(
    profile: PerformanceProfile,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface)
            .border(1.2.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("profile_card_${profile.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(profile.title, style = MaterialTheme.typography.titleSmall)
            XtsStatusPill(
                label = if (selected) "ACTIVE" else "ANIM ${profile.animScale}x",
                color = if (selected) XtsGreen else XtsMutedText
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
    }
}
