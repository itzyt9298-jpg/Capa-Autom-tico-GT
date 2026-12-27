package com.example.feature.dashboard

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PermDeviceInformation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.DeviceTelemetry
import com.example.core.model.ShizukuStatus
import com.example.core.model.UserSettingsState
import com.example.core.shizuku.ShizukuManager
import com.example.core.ui.components.ShizukuStatusBadge
import com.example.core.ui.components.XtsActionTile
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsMetricCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsPrimaryButton
import com.example.core.ui.components.XtsRgbStrip
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.rgbAccentBrush
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMagenta
import com.example.ui.theme.XtsMutedText

@Composable
fun DashboardScreen(
    telemetry: DeviceTelemetry,
    settings: UserSettingsState,
    shizukuStatus: ShizukuStatus,
    shizukuDetail: String,
    activeAutomationCount: Int,
    gamingActive: Boolean,
    onRefresh: () -> Unit,
    onRequestShizuku: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_engine_banner) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_xts_developer_logo) else null
    val activeModulesCount = 1 + (if (shizukuStatus == ShizukuStatus.ACTIVE) 1 else 0) + activeAutomationCount + (if (gamingActive) 1 else 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Engine Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.2f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.2.dp, rgbAccentBrush(), RoundedCornerShape(20.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_engine_banner,
                    contentDescription = stringResource(R.string.engine_name),
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEE070709),
                                    Color(0xBB070709),
                                    Color(0x44070709)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = R.drawable.img_xts_developer_logo,
                                contentDescription = stringResource(R.string.developer_name),
                                placeholder = previewLogo,
                                error = previewLogo,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "CAPA AUTOMÁTICO",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "XTS AUTO ENGINE V3.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.dashboard_refresh),
                                tint = Color.White
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "${telemetry.manufacturer} ${telemetry.model}".trim().ifBlank { "Android Device" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            XtsStatusPill(
                                label = "Android ${telemetry.androidVersion.ifBlank { "?" }}",
                                color = XtsCyan
                            )
                            XtsStatusPill(
                                label = settings.activeProfile.title.replace(" MODE", ""),
                                color = MaterialTheme.colorScheme.primary
                            )
                            XtsStatusPill(
                                label = "$activeModulesCount ACTIVE",
                                color = XtsGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.slogan),
                            style = MaterialTheme.typography.labelSmall,
                            color = XtsMutedText
                        )
                    }
                }
            }
        }

        // Shizuku Live Connection Card
        item {
            XtsCard(glowAccent = shizukuStatus == ShizukuStatus.ACTIVE, padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.shizuku_title).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ShizukuStatusBadge(status = shizukuStatus)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = shizukuDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = XtsMutedText
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (shizukuStatus) {
                        ShizukuStatus.PERMISSION_REQUIRED -> {
                            XtsPrimaryButton(
                                text = stringResource(R.string.shizuku_request_permission),
                                onClick = onRequestShizuku,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shizuku_request_button")
                            )
                        }
                        ShizukuStatus.NOT_INSTALLED -> {
                            XtsPrimaryButton(
                                text = "Get Shizuku",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        else -> {
                            XtsOutlinedButton(
                                text = stringResource(R.string.shizuku_reconnect),
                                onClick = onRefresh,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shizuku_reconnect_button")
                            )
                        }
                    }
                    if (shizukuStatus != ShizukuStatus.NOT_INSTALLED) {
                        XtsOutlinedButton(
                            text = stringResource(R.string.shizuku_open_app),
                            onClick = {
                                val launch = context.packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE)
                                if (launch != null) {
                                    runCatching { context.startActivity(launch) }
                                } else {
                                    onRefresh()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Real-Time Telemetry Grid
        item {
            XtsSectionHeader(
                title = "Live Telemetry",
                trailing = "${telemetry.cpuCores} CORES • ${"%.0f".format(telemetry.refreshRateHz)} Hz"
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                XtsMetricCard(
                    label = stringResource(R.string.dashboard_ram),
                    value = "${(telemetry.ramUsedFraction * 100).toInt()}%",
                    detail = "${DeviceTelemetryProvider.formatBytes(telemetry.ramUsedBytes)} / ${DeviceTelemetryProvider.formatBytes(telemetry.ramTotalBytes)}",
                    icon = Icons.Outlined.Memory,
                    progress = telemetry.ramUsedFraction,
                    accent = if (telemetry.ramUsedFraction > 0.85f) XtsAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                XtsMetricCard(
                    label = stringResource(R.string.dashboard_storage),
                    value = DeviceTelemetryProvider.formatBytes(telemetry.storageAvailableBytes),
                    detail = "of ${DeviceTelemetryProvider.formatBytes(telemetry.storageTotalBytes)}",
                    icon = Icons.Outlined.Storage,
                    progress = telemetry.storageUsedFraction,
                    accent = XtsCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                XtsMetricCard(
                    label = stringResource(R.string.dashboard_battery),
                    value = "${telemetry.batteryPercent}%",
                    detail = "${"%.1f".format(telemetry.batteryTempC)}°C • ${if (telemetry.isCharging) "CHG" else telemetry.batteryHealthLabel}",
                    icon = Icons.Outlined.BatteryChargingFull,
                    progress = telemetry.batteryPercent / 100f,
                    accent = if (telemetry.batteryPercent <= 20) XtsAmber else XtsGreen,
                    modifier = Modifier.weight(1f)
                )
                XtsMetricCard(
                    label = stringResource(R.string.dashboard_display),
                    value = "${telemetry.densityDpi} DPI",
                    detail = telemetry.resolutionText,
                    icon = Icons.Outlined.DisplaySettings,
                    accent = XtsMagenta,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            XtsCard(padding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CPU / HARDWARE",
                            style = MaterialTheme.typography.labelSmall,
                            color = XtsMutedText
                        )
                        Text(
                            text = telemetry.cpuModel.ifBlank { telemetry.hardware },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    XtsStatusPill(
                        label = telemetry.cpuAbi.ifBlank { "ARM" },
                        color = XtsCyan
                    )
                }
            }
        }

        // 9 Core Dashboard Buttons + Automation & About
        item {
            Spacer(modifier = Modifier.height(2.dp))
            XtsSectionHeader(
                title = stringResource(R.string.dashboard_modules_title),
                trailing = "11 MODULES"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsActionTile(
                        title = stringResource(R.string.mod_gaming_mode),
                        subtitle = stringResource(R.string.mod_gaming_sub),
                        icon = Icons.Outlined.SportsEsports,
                        accent = MaterialTheme.colorScheme.primary,
                        badge = if (gamingActive) "LIVE" else null,
                        testTag = "tile_gaming_mode",
                        onClick = { onNavigate("gaming") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsActionTile(
                        title = stringResource(R.string.mod_performance_mode),
                        subtitle = stringResource(R.string.mod_performance_sub),
                        icon = Icons.Outlined.Speed,
                        accent = XtsGreen,
                        testTag = "tile_performance_mode",
                        onClick = { onNavigate("performance") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsActionTile(
                        title = stringResource(R.string.mod_developer_mode),
                        subtitle = stringResource(R.string.mod_developer_sub),
                        icon = Icons.Outlined.Code,
                        accent = XtsAmber,
                        badge = if (telemetry.isAdbEnabled) "ADB" else null,
                        testTag = "tile_developer_mode",
                        onClick = { onNavigate("tools") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsActionTile(
                        title = stringResource(R.string.mod_touch_control),
                        subtitle = stringResource(R.string.mod_touch_sub),
                        icon = Icons.Outlined.TouchApp,
                        accent = XtsCyan,
                        testTag = "tile_touch_control",
                        onClick = { onNavigate("touch") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsActionTile(
                        title = stringResource(R.string.mod_display_control),
                        subtitle = stringResource(R.string.mod_display_sub),
                        icon = Icons.Outlined.DisplaySettings,
                        accent = XtsMagenta,
                        testTag = "tile_display_control",
                        onClick = { onNavigate("display") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsActionTile(
                        title = stringResource(R.string.mod_junk_cleaner),
                        subtitle = stringResource(R.string.mod_junk_sub),
                        icon = Icons.Outlined.CleaningServices,
                        accent = XtsGreen,
                        testTag = "tile_junk_cleaner",
                        onClick = { onNavigate("cleaner") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsActionTile(
                        title = stringResource(R.string.mod_device_info),
                        subtitle = stringResource(R.string.mod_device_sub),
                        icon = Icons.Outlined.PermDeviceInformation,
                        accent = XtsCyan,
                        testTag = "tile_device_info",
                        onClick = { onNavigate("device_info") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsActionTile(
                        title = stringResource(R.string.mod_shell_engine),
                        subtitle = stringResource(R.string.mod_shell_sub),
                        icon = Icons.Outlined.Terminal,
                        accent = MaterialTheme.colorScheme.primary,
                        testTag = "tile_shell_engine",
                        onClick = { onNavigate("shell") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsActionTile(
                        title = stringResource(R.string.mod_automation),
                        subtitle = stringResource(R.string.mod_automation_sub),
                        icon = Icons.Outlined.AutoMode,
                        accent = XtsAmber,
                        badge = if (activeAutomationCount > 0) "$activeAutomationCount" else null,
                        testTag = "tile_automation",
                        onClick = { onNavigate("automation") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsActionTile(
                        title = stringResource(R.string.mod_about_dev),
                        subtitle = stringResource(R.string.mod_about_sub),
                        icon = Icons.Outlined.Info,
                        accent = XtsMagenta,
                        testTag = "tile_about_dev",
                        onClick = { onNavigate("about") },
                        modifier = Modifier.weight(1f)
                    )
                }
                XtsActionTile(
                    title = stringResource(R.string.mod_settings),
                    subtitle = stringResource(R.string.mod_settings_sub),
                    icon = Icons.Outlined.Settings,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    testTag = "tile_settings",
                    onClick = { onNavigate("settings") }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            XtsRgbStrip(height = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "XTS AUTO ENGINE V3.0 • DEVELOPED BY XTS FxTatico",
                style = MaterialTheme.typography.labelSmall,
                color = XtsMutedText
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
