package com.example.feature.display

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.DeviceTelemetry
import com.example.core.model.DisplayBackup
import com.example.core.model.DisplayPreset
import com.example.core.model.ShizukuStatus
import com.example.core.ui.components.ShizukuStatusBadge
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
fun DisplayControlScreen(
    telemetry: DeviceTelemetry,
    backup: DisplayBackup,
    presets: List<DisplayPreset>,
    shizukuStatus: ShizukuStatus,
    onBack: () -> Unit,
    onBackupOriginal: () -> Unit,
    onApplyConfig: (width: Int?, height: Int?, dpi: Int?) -> Unit,
    onRestoreOriginal: () -> Unit
) {
    val context = LocalContext.current
    var customDpiText by remember(telemetry.densityDpi) { mutableStateOf(telemetry.densityDpi.toString()) }
    var pendingChange by remember { mutableStateOf<Triple<Int?, Int?, Int?>?>(null) }
    var pendingLabel by remember { mutableStateOf("") }
    val customDpiParsed = customDpiText.toIntOrNull()
    val customDpiValid = customDpiParsed != null && customDpiParsed in 240..640

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.display_title),
            subtitle = "${telemetry.resolutionText} • ${telemetry.densityDpi} DPI",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                XtsCard(glowAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CURRENT DISPLAY", style = MaterialTheme.typography.titleSmall)
                        ShizukuStatusBadge(status = shizukuStatus)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("RESOLUTION", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                            Text(telemetry.resolutionText, style = MaterialTheme.typography.headlineMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("DENSITY / REFRESH", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                            Text("${telemetry.densityDpi} DPI • ${"%.0f".format(telemetry.refreshRateHz)} Hz", style = MaterialTheme.typography.titleLarge, color = XtsCyan)
                        }
                    }
                    if (telemetry.supportedRefreshRates.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Supported rates: ${telemetry.supportedRefreshRates.joinToString(" / ") { "${"%.0f".format(it)} Hz" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = XtsMutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = "Backup",
                            icon = Icons.Outlined.Backup,
                            onClick = onBackupOriginal,
                            modifier = Modifier.weight(1f).testTag("display_backup_button")
                        )
                        XtsOutlinedButton(
                            text = stringResource(R.string.display_restore),
                            icon = Icons.Outlined.Restore,
                            onClick = onRestoreOriginal,
                            modifier = Modifier.weight(1f).testTag("display_restore_button")
                        )
                    }
                    if (backup.isValid) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Saved backup: ${backup.widthPx}×${backup.heightPx} @ ${backup.densityDpi} DPI",
                            style = MaterialTheme.typography.labelSmall,
                            color = XtsGreen
                        )
                    }
                }
            }

            // Custom DPI input
            item {
                XtsCard {
                    XtsSectionHeader(title = "Custom DPI Engine")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customDpiText,
                        onValueChange = { if (it.length <= 4) customDpiText = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.display_custom_dpi)) },
                        isError = customDpiText.isNotEmpty() && !customDpiValid,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_dpi_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (customDpiValid) "Safe range verified (240–640 DPI)." else "Enter a safe DPI between 240 and 640 to avoid unusable UI scale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (customDpiValid) XtsGreen else XtsAmber
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    XtsPrimaryButton(
                        text = stringResource(R.string.display_apply),
                        enabled = customDpiValid,
                        onClick = {
                            pendingChange = Triple(null, null, customDpiParsed)
                            pendingLabel = "Set custom density to $customDpiParsed DPI"
                        },
                        modifier = Modifier.fillMaxWidth().testTag("display_apply_dpi_button")
                    )
                }
            }

            item {
                XtsSectionHeader(title = "Safe Resolution & DPI Presets")
            }

            items(presets, key = { it.id }) { preset ->
                XtsCard(
                    onClick = {
                        pendingChange = Triple(preset.width, preset.height, preset.dpi)
                        pendingLabel = "${preset.label}: ${preset.width}×${preset.height} @ ${preset.dpi} DPI"
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.label, style = MaterialTheme.typography.titleMedium)
                            Text(preset.note, style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                        }
                        XtsStatusPill(label = "${preset.dpi} DPI", color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${preset.width} × ${preset.height}",
                        style = MaterialTheme.typography.labelMedium,
                        color = XtsCyan,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }

            // Rollback & Recovery Instructions
            item {
                XtsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Warning, contentDescription = null, tint = XtsAmber)
                        Spacer(modifier = Modifier.height(0.dp))
                        Text("  RECOVERY INSTRUCTIONS", style = MaterialTheme.typography.titleSmall, color = XtsAmber)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.display_recovery_cmd),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    XtsOutlinedButton(
                        text = "Copy ADB Recovery",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(
                                ClipData.newPlainText("ADB Recovery", "adb shell wm size reset && adb shell wm density reset")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    pendingChange?.let { (w, h, d) ->
        AlertDialog(
            onDismissRequest = { pendingChange = null },
            title = { Text(stringResource(R.string.display_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pendingLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.display_confirm_msg), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.display_recovery_cmd), style = MaterialTheme.typography.labelSmall, color = XtsAmber)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingChange = null
                        onApplyConfig(w, h, d)
                    }
                ) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingChange = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
