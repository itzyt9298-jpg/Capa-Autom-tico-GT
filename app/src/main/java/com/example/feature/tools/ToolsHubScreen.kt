package com.example.feature.tools

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PermDeviceInformation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.DeviceTelemetry
import com.example.core.model.ShizukuStatus
import com.example.core.ui.components.ShizukuStatusBadge
import com.example.core.ui.components.XtsActionTile
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMagenta
import com.example.ui.theme.XtsMutedText

@Composable
fun ToolsHubScreen(
    telemetry: DeviceTelemetry,
    shizukuStatus: ShizukuStatus,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = "Tools & Developer Mode",
            subtitle = "SYSTEM DIAGNOSTICS & MODULES"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsCard(glowAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DEVELOPER & ADB STATUS", style = MaterialTheme.typography.titleSmall)
                        ShizukuStatusBadge(status = shizukuStatus)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsStatusPill(
                            label = if (telemetry.isDeveloperOptionsEnabled) "DEV ON" else "DEV OFF",
                            color = if (telemetry.isDeveloperOptionsEnabled) XtsGreen else XtsMutedText
                        )
                        XtsStatusPill(
                            label = if (telemetry.isAdbEnabled) "USB DBG ON" else "USB DBG OFF",
                            color = if (telemetry.isAdbEnabled) XtsCyan else XtsMutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = "Open Dev Options",
                            icon = Icons.Outlined.Settings,
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { XtsSectionHeader(title = "All Tool Modules") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        XtsActionTile(stringResource(R.string.mod_touch_control), stringResource(R.string.mod_touch_sub), Icons.Outlined.TouchApp, XtsCyan, null, "hub_touch", { onNavigate("touch") }, Modifier.weight(1f))
                        XtsActionTile(stringResource(R.string.mod_display_control), stringResource(R.string.mod_display_sub), Icons.Outlined.DisplaySettings, XtsMagenta, null, "hub_display", { onNavigate("display") }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        XtsActionTile(stringResource(R.string.mod_performance_mode), stringResource(R.string.mod_performance_sub), Icons.Outlined.Speed, XtsGreen, null, "hub_perf", { onNavigate("performance") }, Modifier.weight(1f))
                        XtsActionTile(stringResource(R.string.mod_junk_cleaner), stringResource(R.string.mod_junk_sub), Icons.Outlined.CleaningServices, XtsAmber, null, "hub_cleaner", { onNavigate("cleaner") }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        XtsActionTile(stringResource(R.string.mod_device_info), stringResource(R.string.mod_device_sub), Icons.Outlined.PermDeviceInformation, XtsCyan, null, "hub_device", { onNavigate("device_info") }, Modifier.weight(1f))
                        XtsActionTile(stringResource(R.string.mod_automation), stringResource(R.string.mod_automation_sub), Icons.Outlined.AutoMode, XtsAmber, null, "hub_auto", { onNavigate("automation") }, Modifier.weight(1f))
                    }
                    XtsActionTile(stringResource(R.string.mod_about_dev), stringResource(R.string.mod_about_sub), Icons.Outlined.Info, XtsMagenta, null, "hub_about", { onNavigate("about") })
                }
            }
        }
    }
}
