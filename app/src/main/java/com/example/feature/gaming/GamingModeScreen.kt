package com.example.feature.gaming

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.DeviceTelemetry
import com.example.core.model.GamingSessionState
import com.example.core.model.LaunchableAppInfo
import com.example.core.model.PerformanceProfile
import com.example.core.model.UserSettingsState
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsPrimaryButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMutedText

@Composable
fun GamingModeScreen(
    telemetry: DeviceTelemetry,
    settings: UserSettingsState,
    session: GamingSessionState,
    launchableApps: List<LaunchableAppInfo>,
    onBack: (() -> Unit)? = null,
    onStartSession: (PerformanceProfile) -> Unit,
    onStopSession: () -> Unit,
    onTogglePin: (String) -> Unit,
    onLaunchedApp: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedProfile by remember(settings.activeProfile) {
        mutableStateOf(
            when (settings.activeProfile) {
                PerformanceProfile.PERFORMANCE -> PerformanceProfile.PERFORMANCE
                PerformanceProfile.CUSTOM -> PerformanceProfile.CUSTOM
                else -> PerformanceProfile.BALANCED
            }
        )
    }

    val sortedApps = remember(launchableApps, settings.pinnedGamePackages) {
        launchableApps.sortedWith(
            compareByDescending<LaunchableAppInfo> { it.packageName in settings.pinnedGamePackages }
                .thenByDescending { it.isLikelyGame }
                .thenBy { it.label.lowercase() }
        )
    }

    val mins = session.elapsedSeconds / 60
    val secs = session.elapsedSeconds % 60
    val ramDeltaMb = (telemetry.ramUsedBytes / (1024 * 1024)) - session.startRamUsedMb
    val tempDelta = telemetry.batteryTempC - session.startTempC

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.gaming_title),
            subtitle = "FAIR-PLAY SESSION & LAUNCHER",
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefreshApps) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Apps")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsCard(glowAccent = session.isActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GAMING PROFILE", style = MaterialTheme.typography.titleSmall)
                        XtsStatusPill(
                            label = if (session.isActive) "SESSION LIVE" else "STANDBY",
                            color = if (session.isActive) XtsGreen else XtsMutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            PerformanceProfile.BALANCED to "BALANCED",
                            PerformanceProfile.PERFORMANCE to "PERFORMANCE",
                            PerformanceProfile.CUSTOM to "CUSTOM"
                        ).forEach { (prof, label) ->
                            FilterChip(
                                selected = selectedProfile == prof,
                                onClick = { selectedProfile = prof },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (session.isActive) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("DURATION", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                                Text("%02d:%02d".format(mins, secs), style = MaterialTheme.typography.headlineMedium, fontFamily = JetBrainsMonoFontFamily, color = XtsGreen)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("THERMAL / RAM DELTA", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                                Text("${"%+.1f".format(tempDelta)}°C • ${"%+d".format(ramDeltaMb)} MB", style = MaterialTheme.typography.titleMedium, color = XtsCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        XtsPrimaryButton(
                            text = stringResource(R.string.gaming_stop_session),
                            icon = Icons.Outlined.Stop,
                            onClick = onStopSession,
                            modifier = Modifier.fillMaxWidth().testTag("gaming_stop_button")
                        )
                    } else {
                        XtsPrimaryButton(
                            text = stringResource(R.string.gaming_start_session),
                            icon = Icons.Outlined.PlayArrow,
                            onClick = { onStartSession(selectedProfile) },
                            modifier = Modifier.fillMaxWidth().testTag("gaming_start_button")
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XtsOutlinedButton(
                        text = "Touch Test",
                        icon = Icons.Outlined.TouchApp,
                        onClick = { onNavigate("touch") },
                        modifier = Modifier.weight(1f)
                    )
                    XtsOutlinedButton(
                        text = "Display DPI",
                        icon = Icons.Outlined.DisplaySettings,
                        onClick = { onNavigate("display") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                XtsCard(padding = 12.dp) {
                    Text(
                        text = "Live Status: ${DeviceTelemetryProvider.formatBytes(telemetry.ramAvailableBytes)} RAM free • ${telemetry.batteryPercent}% • ${"%.1f".format(telemetry.batteryTempC)}°C • Pointer ${settings.pointerSpeedLocal}",
                        style = MaterialTheme.typography.labelSmall,
                        color = XtsCyan
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.gaming_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = XtsAmber
                    )
                }
            }

            item {
                XtsSectionHeader(title = stringResource(R.string.gaming_shortcuts), trailing = "${sortedApps.size} APPS")
            }

            items(sortedApps.take(40), key = { it.packageName }) { app ->
                val pinned = app.packageName in settings.pinnedGamePackages
                XtsCard(
                    padding = 12.dp,
                    onClick = {
                        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                        if (intent != null) {
                            onLaunchedApp(app.label)
                            runCatching { context.startActivity(intent) }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = XtsMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (app.isLikelyGame) {
                            XtsStatusPill("GAME", MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onTogglePin(app.packageName) }) {
                            Icon(
                                imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (pinned) "Unpin" else "Pin",
                                tint = if (pinned) XtsAmber else XtsMutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
