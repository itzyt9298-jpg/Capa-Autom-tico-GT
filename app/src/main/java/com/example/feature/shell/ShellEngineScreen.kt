package com.example.feature.shell

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.CommandRiskLevel
import com.example.core.model.ScriptCategory
import com.example.core.model.ScriptLogEntity
import com.example.core.model.ShellExecutionResult
import com.example.core.model.ShellScriptEntity
import com.example.core.model.ShizukuStatus
import com.example.core.shizuku.ShizukuManager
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
import com.example.ui.theme.XtsRed

@Composable
fun ShellEngineScreen(
    scripts: List<ShellScriptEntity>,
    logs: List<ScriptLogEntity>,
    shizukuStatus: ShizukuStatus,
    isExecuting: Boolean,
    lastResult: ShellExecutionResult?,
    onBack: (() -> Unit)? = null,
    onRunScript: (title: String, command: String) -> Unit,
    onStop: () -> Unit,
    onSaveScript: (ShellScriptEntity) -> Unit,
    onDeleteScript: (ShellScriptEntity) -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editorTitle by remember { mutableStateOf("Quick Check") }
    var editorContent by remember { mutableStateOf("getprop ro.product.model\nwm size\nwm density") }
    var editorCategory by remember { mutableStateOf(ScriptCategory.DEVICE_INFO.id) }
    var editingScriptId by remember { mutableStateOf(0L) }
    var confirmCautionRun by remember { mutableStateOf<Pair<String, String>?>(null) }

    val validation = remember(editorContent) { ShizukuManager.validateCommand(editorContent) }
    val riskColor = when (validation.risk) {
        CommandRiskLevel.SAFE -> XtsGreen
        CommandRiskLevel.CAUTION -> XtsAmber
        CommandRiskLevel.BLOCKED -> XtsRed
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                editorContent = text.take(8000)
                editorTitle = "Imported Script"
                editingScriptId = 0L
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-shellscript")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(editorContent) }
            }
        }
    }

    val filteredScripts = remember(scripts, selectedCategory) {
        if (selectedCategory == null) scripts else scripts.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.shell_title),
            subtitle = "SAFETY-VALIDATED SHIZUKU CONSOLE",
            onBack = onBack,
            actions = {
                ShizukuStatusBadge(status = shizukuStatus, modifier = Modifier.padding(end = 8.dp))
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editor card
            item {
                XtsCard(glowAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SCRIPT EDITOR", style = MaterialTheme.typography.titleSmall)
                        XtsStatusPill(validation.risk.name, riskColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editorTitle,
                        onValueChange = { editorTitle = it.take(48) },
                        label = { Text("Script Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editorContent,
                        onValueChange = { editorContent = it },
                        label = { Text("Shell Commands (never auto-executed)") },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("shell_editor_input")
                    )
                    if (validation.reasons.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = validation.reasons.joinToString("\n"),
                            style = MaterialTheme.typography.labelSmall,
                            color = riskColor
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isExecuting) {
                            XtsPrimaryButton(
                                text = stringResource(R.string.shell_stop),
                                icon = Icons.Outlined.Stop,
                                onClick = onStop,
                                modifier = Modifier.weight(1f).testTag("shell_stop_button")
                            )
                        } else {
                            XtsPrimaryButton(
                                text = stringResource(R.string.shell_run),
                                icon = Icons.Outlined.PlayArrow,
                                enabled = validation.risk != CommandRiskLevel.BLOCKED && editorContent.isNotBlank(),
                                onClick = {
                                    if (validation.risk == CommandRiskLevel.CAUTION) {
                                        confirmCautionRun = editorTitle to editorContent
                                    } else {
                                        onRunScript(editorTitle, editorContent)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("shell_run_button")
                            )
                        }
                        XtsOutlinedButton(
                            text = stringResource(R.string.shell_save),
                            icon = Icons.Outlined.Save,
                            onClick = {
                                if (editorTitle.isNotBlank() && editorContent.isNotBlank()) {
                                    onSaveScript(
                                        ShellScriptEntity(
                                            id = editingScriptId,
                                            title = editorTitle.trim(),
                                            category = editorCategory,
                                            description = "Custom XTS script",
                                            content = editorContent
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = stringResource(R.string.shell_import),
                            icon = Icons.Outlined.FileUpload,
                            onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                            modifier = Modifier.weight(1f)
                        )
                        XtsOutlinedButton(
                            text = stringResource(R.string.shell_export),
                            icon = Icons.Outlined.FileDownload,
                            onClick = {
                                val safeName = editorTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                exportLauncher.launch("${safeName.ifBlank { "xts_script" }}.sh")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                editingScriptId = 0L
                                editorTitle = "New Script"
                                editorContent = ""
                            }
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.shell_new))
                        }
                    }
                }
            }

            // Live Console Output
            lastResult?.let { res ->
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF06070A))
                            .border(1.dp, if (res.exitCode == 0) XtsGreen.copy(alpha = 0.6f) else XtsRed.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("EXIT CODE: ${res.exitCode}", style = MaterialTheme.typography.labelMedium, color = if (res.exitCode == 0) XtsGreen else XtsRed)
                            Text("${res.durationMs} ms", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                        }
                        if (res.stdout.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(res.stdout, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = Color(0xFFD8E4FF))
                        }
                        if (res.stderr.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(res.stderr, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = XtsAmber)
                        }
                    }
                }
            }

            // Category Filter & Script Library
            item {
                XtsSectionHeader(title = "Script Library", trailing = "${filteredScripts.size} SCRIPTS")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All") }
                        )
                    }
                    items(ScriptCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.id,
                            onClick = {
                                selectedCategory = cat.id
                                editorCategory = cat.id
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            items(filteredScripts, key = { it.id }) { script ->
                XtsCard(
                    padding = 12.dp,
                    onClick = {
                        editingScriptId = if (script.isBuiltIn) 0L else script.id
                        editorTitle = script.title
                        editorCategory = script.category
                        editorContent = script.content
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(script.title, style = MaterialTheme.typography.titleMedium)
                            Text(script.description, style = MaterialTheme.typography.bodySmall, color = XtsMutedText)
                        }
                        if (!script.isBuiltIn) {
                            IconButton(onClick = { onDeleteScript(script) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = XtsRed)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    XtsStatusPill(script.category, if (script.isBuiltIn) XtsCyan else MaterialTheme.colorScheme.primary)
                }
            }

            if (logs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        XtsSectionHeader(title = stringResource(R.string.shell_history), modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearLogs) { Text("Clear") }
                    }
                }
                items(logs.take(10), key = { it.id }) { log ->
                    XtsCard(padding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.scriptTitle, style = MaterialTheme.typography.bodyMedium)
                            Text("EXIT ${log.exitCode} • ${log.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = if (log.exitCode == 0) XtsGreen else XtsRed)
                        }
                    }
                }
            }
        }
    }

    confirmCautionRun?.let { (title, cmd) ->
        AlertDialog(
            onDismissRequest = { confirmCautionRun = null },
            title = { Text("Confirm System-Level Script") },
            text = {
                Text(
                    "This script contains commands that modify Android system or package settings:\n\n$cmd",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmCautionRun = null
                        onRunScript(title, cmd)
                    }
                ) { Text("Run Now", color = XtsAmber) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCautionRun = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
