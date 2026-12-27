package com.example.feature.device

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.DeviceTelemetry
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsMutedText

@Composable
fun DeviceInfoScreen(
    telemetry: DeviceTelemetry,
    reportText: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.device_info_title),
            subtitle = "${telemetry.manufacturer} ${telemetry.model}".trim(),
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.dashboard_refresh))
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsOutlinedButton(
                    text = "Copy Full Hardware Report",
                    icon = Icons.Outlined.ContentCopy,
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Device Report", reportText))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                InfoSectionCard(
                    title = "Identity & Operating System",
                    rows = listOf(
                        "Manufacturer" to telemetry.manufacturer,
                        "Model" to telemetry.model,
                        "Codename" to telemetry.deviceCodename,
                        "Board / Hardware" to "${telemetry.board} / ${telemetry.hardware}",
                        "Android Version" to telemetry.androidVersion,
                        "SDK Level" to "API ${telemetry.sdkInt}",
                        "Build Number" to telemetry.buildNumber,
                        "Security Patch" to telemetry.securityPatch
                    )
                )
            }

            item {
                InfoSectionCard(
                    title = "CPU, GPU & Memory",
                    rows = listOf(
                        "CPU / SoC" to telemetry.cpuModel,
                        "Architecture" to telemetry.cpuAbi,
                        "CPU Cores" to "${telemetry.cpuCores}",
                        "CPU Clock" to if (telemetry.cpuMaxFreqMhz > 0) "${telemetry.cpuCurFreqMhz} / ${telemetry.cpuMaxFreqMhz} MHz" else "Restricted by kernel",
                        "GPU" to telemetry.gpuInfo,
                        "Total RAM" to DeviceTelemetryProvider.formatBytes(telemetry.ramTotalBytes),
                        "Available RAM" to DeviceTelemetryProvider.formatBytes(telemetry.ramAvailableBytes),
                        "Low-RAM Flag" to if (telemetry.isLowRamDevice) "Yes" else "No"
                    )
                )
            }

            item {
                InfoSectionCard(
                    title = "Storage & Display",
                    rows = listOf(
                        "Total Storage" to DeviceTelemetryProvider.formatBytes(telemetry.storageTotalBytes),
                        "Available Storage" to DeviceTelemetryProvider.formatBytes(telemetry.storageAvailableBytes),
                        "Resolution" to telemetry.resolutionText,
                        "Density" to "${telemetry.densityDpi} DPI",
                        "Refresh Rate" to "${"%.1f".format(telemetry.refreshRateHz)} Hz",
                        "Supported Rates" to telemetry.supportedRefreshRates.joinToString(", ") { "${"%.0f".format(it)} Hz" }
                    )
                )
            }

            item {
                InfoSectionCard(
                    title = "Battery, Network & System",
                    rows = listOf(
                        "Battery Level" to "${telemetry.batteryPercent}%",
                        "Charging" to if (telemetry.isCharging) "Yes" else "No",
                        "Temperature" to "${"%.1f".format(telemetry.batteryTempC)} °C",
                        "Voltage" to "${telemetry.batteryVoltageMv} mV",
                        "Health / Tech" to "${telemetry.batteryHealthLabel} / ${telemetry.batteryTechnology}",
                        "Network" to telemetry.networkStatus,
                        "Launcher Apps" to "${telemetry.installedAppsCount}",
                        "Developer Options" to if (telemetry.isDeveloperOptionsEnabled) "Enabled" else "Disabled",
                        "USB Debugging" to if (telemetry.isAdbEnabled) "Enabled" else "Disabled"
                    )
                )
            }
        }
    }
}

@Composable
private fun InfoSectionCard(title: String, rows: List<Pair<String, String>>) {
    XtsCard {
        XtsSectionHeader(title = title)
        Spacer(modifier = Modifier.height(8.dp))
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                Text(
                    text = v.ifBlank { "N/A" },
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = XtsCyan
                )
            }
            if (idx < rows.lastIndex) Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
