package com.example.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.PerformanceProfile
import com.example.core.model.RgbMode
import com.example.core.model.UserSettingsState
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMutedText
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: UserSettingsState,
    onBack: (() -> Unit)? = null,
    onThemeChange: (AppThemeMode) -> Unit,
    onRgbChange: (RgbMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onDefaultProfileChange: (PerformanceProfile) -> Unit,
    onExportSettings: suspend () -> String,
    onImportSettings: (String) -> Unit,
    onResetSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportSettings()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onImportSettings)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.settings_title),
            subtitle = "LOCALIZATION, RGB & PRIVACY",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsCard {
                    XtsSectionHeader(title = stringResource(R.string.settings_theme))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.label.substringBefore(" ")) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    XtsSectionHeader(title = stringResource(R.string.settings_rgb))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RgbMode.entries.forEach { rgb ->
                            FilterChip(
                                selected = settings.rgbMode == rgb,
                                onClick = { onRgbChange(rgb) },
                                label = { Text(rgb.label) }
                            )
                        }
                    }
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = stringResource(R.string.settings_language))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = stringResource(R.string.settings_default_profile))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            PerformanceProfile.BALANCED to "Balanced",
                            PerformanceProfile.PERFORMANCE to "Performance",
                            PerformanceProfile.BATTERY_SAVER to "Battery"
                        ).forEach { (prof, label) ->
                            FilterChip(
                                selected = settings.defaultProfile == prof,
                                onClick = { onDefaultProfileChange(prof) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_notifications), style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onNotificationsChange
                        )
                    }
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "Backup & Restore")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = "Export",
                            icon = Icons.Outlined.FileDownload,
                            onClick = { exportLauncher.launch("capa_automatico_settings.json") },
                            modifier = Modifier.weight(1f)
                        )
                        XtsOutlinedButton(
                            text = "Import",
                            icon = Icons.Outlined.FileUpload,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    XtsOutlinedButton(
                        text = stringResource(R.string.settings_reset),
                        icon = Icons.Outlined.RestartAlt,
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth().testTag("settings_reset_button")
                    )
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "Privacy & Security")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(stringResource(R.string.settings_privacy_note), style = MaterialTheme.typography.bodySmall, color = XtsGreen)
                    Spacer(modifier = Modifier.height(10.dp))
                    XtsOutlinedButton(
                        text = stringResource(R.string.about_title),
                        icon = Icons.Outlined.Info,
                        onClick = onOpenAbout,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset)) },
            text = { Text("Restore theme, RGB effects, language, and saved touch profiles to defaults?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetSettings()
                    }
                ) { Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
