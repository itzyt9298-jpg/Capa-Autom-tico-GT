package com.example.feature.automation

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.model.AutomationHistoryEntity
import com.example.core.model.AutomationProfileEntity
import com.example.core.model.PerformanceProfile
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsPrimaryButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.ui.theme.XtsAmber
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMutedText
import com.example.ui.theme.XtsRed
import kotlinx.coroutines.launch

@Composable
fun AutomationScreen(
    profiles: List<AutomationProfileEntity>,
    history: List<AutomationHistoryEntity>,
    onBack: () -> Unit,
    onSaveProfile: (AutomationProfileEntity) -> Unit,
    onDeleteProfile: (AutomationProfileEntity) -> Unit,
    onActivate: (AutomationProfileEntity) -> Unit,
    onDeactivate: (AutomationProfileEntity) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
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
            }.getOrNull()?.let(onImportJson)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.automation_title),
            subtitle = "MANUAL PROFILE ENGINE",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsCard(glowAccent = true) {
                    Text(stringResource(R.string.automation_desc), style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsPrimaryButton(
                            text = stringResource(R.string.automation_new),
                            icon = Icons.Outlined.Add,
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f).testTag("automation_create_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = "Import JSON",
                            icon = Icons.Outlined.FileUpload,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        XtsOutlinedButton(
                            text = "Export JSON",
                            icon = Icons.Outlined.FileDownload,
                            onClick = { exportLauncher.launch("xts_automation_profiles.json") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            items(profiles, key = { it.id }) { profile ->
                XtsCard(glowAccent = profile.isActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(profile.description, style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                        }
                        XtsStatusPill(
                            label = if (profile.isActive) "ACTIVE" else "MANUAL",
                            color = if (profile.isActive) XtsGreen else XtsMutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Anim: ${profile.animationScale}x • Pointer: ${profile.pointerSpeed}" +
                            (profile.targetDpi?.let { " • DPI: $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = XtsCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (profile.isActive) {
                            XtsOutlinedButton(
                                text = stringResource(R.string.automation_deactivate),
                                onClick = { onDeactivate(profile) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            XtsPrimaryButton(
                                text = stringResource(R.string.automation_activate),
                                onClick = { onActivate(profile) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IconButton(onClick = { onDeleteProfile(profile) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = XtsRed)
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    XtsSectionHeader(title = "Automation History")
                }
                items(history.take(12), key = { it.id }) { entry ->
                    XtsCard(padding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${entry.action}: ${entry.profileName}", style = MaterialTheme.typography.bodyMedium)
                            Text(entry.result, style = MaterialTheme.typography.labelSmall, color = XtsAmber)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var animScale by remember { mutableFloatStateOf(0.5f) }
        var ptrSpeed by remember { mutableIntStateOf(0) }
        var dpiText by remember { mutableStateOf("") }
        var perf by remember { mutableStateOf(PerformanceProfile.PERFORMANCE) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Manual Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(36) }, label = { Text("Profile Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(120) }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PerformanceProfile.BALANCED to "Bal", PerformanceProfile.PERFORMANCE to "Perf", PerformanceProfile.BATTERY_SAVER to "Eco").forEach { (p, l) ->
                            FilterChip(selected = perf == p, onClick = { perf = p }, label = { Text(l) })
                        }
                    }
                    Text("Animation Scale: ${"%.1f".format(animScale)}x", style = MaterialTheme.typography.labelSmall)
                    Slider(value = animScale, onValueChange = { animScale = it }, valueRange = 0f..1.5f)
                    Text("Pointer Speed: $ptrSpeed", style = MaterialTheme.typography.labelSmall)
                    Slider(value = ptrSpeed.toFloat(), onValueChange = { ptrSpeed = it.toInt() }, valueRange = -7f..7f, steps = 13)
                    OutlinedTextField(
                        value = dpiText,
                        onValueChange = { dpiText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Optional DPI (240–640)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val dpi = dpiText.toIntOrNull()?.takeIf { it in 240..640 }
                        onSaveProfile(
                            AutomationProfileEntity(
                                name = name.trim(),
                                description = desc.trim().ifBlank { "Custom manual XTS profile" },
                                performanceProfileId = perf.id,
                                animationScale = animScale,
                                pointerSpeed = ptrSpeed,
                                targetDpi = dpi
                            )
                        )
                        showCreateDialog = false
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
