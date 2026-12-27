package com.example.feature.cleaner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.model.CleanableFileItem
import com.example.core.model.CleanupHistoryEntity
import com.example.core.model.DeviceTelemetry
import com.example.core.model.StorageCategorySummary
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CleanerScreen(
    telemetry: DeviceTelemetry,
    files: List<CleanableFileItem>,
    summaries: List<StorageCategorySummary>,
    history: List<CleanupHistoryEntity>,
    isScanning: Boolean,
    onBack: () -> Unit,
    onScanSafe: () -> Unit,
    onScanSafUri: (android.net.Uri) -> Unit,
    onToggleFile: (String) -> Unit,
    onSelectAll: (category: String?, select: Boolean) -> Unit,
    onConfirmDelete: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onScanSafUri(uri)
    }

    val filtered = remember(files, selectedCategory) {
        if (selectedCategory == null) files else files.filter { it.category == selectedCategory }
    }
    val selectedItems = remember(files) { files.filter { it.selected } }
    val selectedBytes = remember(selectedItems) { selectedItems.sumOf { it.sizeBytes } }
    val categories = remember(files) { listOf("All") + files.map { it.category }.distinct() }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.cleaner_title),
            subtitle = "${DeviceTelemetryProvider.formatBytes(telemetry.storageAvailableBytes)} FREE",
            onBack = onBack
        )

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                XtsCard(glowAccent = true) {
                    XtsSectionHeader(title = "Safe Storage Analysis")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.cleaner_safe_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = XtsMutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsPrimaryButton(
                            text = "Scan Cache",
                            icon = Icons.Outlined.Search,
                            onClick = onScanSafe,
                            enabled = !isScanning,
                            modifier = Modifier.weight(1f).testTag("cleaner_scan_button")
                        )
                        XtsOutlinedButton(
                            text = "Pick Folder",
                            icon = Icons.Outlined.FolderOpen,
                            onClick = { folderPicker.launch(null) },
                            enabled = !isScanning,
                            modifier = Modifier.weight(1f).testTag("cleaner_saf_button")
                        )
                    }
                }
            }

            if (summaries.isNotEmpty()) {
                item {
                    XtsCard {
                        XtsSectionHeader(title = "Storage Report")
                        Spacer(modifier = Modifier.height(6.dp))
                        summaries.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${s.name} (${s.fileCount})", style = MaterialTheme.typography.bodySmall)
                                Text(DeviceTelemetryProvider.formatBytes(s.bytes), style = MaterialTheme.typography.labelMedium, color = XtsCyan)
                            }
                        }
                    }
                }
            }

            if (files.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            val isAll = cat == "All"
                            FilterChip(
                                selected = (isAll && selectedCategory == null) || selectedCategory == cat,
                                onClick = { selectedCategory = if (isAll) null else cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Selected: ${selectedItems.size} (${DeviceTelemetryProvider.formatBytes(selectedBytes)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = XtsAmber
                        )
                        Row {
                            TextButton(onClick = { onSelectAll(selectedCategory, true) }) { Text("Select All") }
                            TextButton(onClick = { onSelectAll(selectedCategory, false) }) { Text("Clear") }
                        }
                    }
                }

                item {
                    XtsPrimaryButton(
                        text = "${stringResource(R.string.cleaner_clean_selected)} (${DeviceTelemetryProvider.formatBytes(selectedBytes)})",
                        icon = Icons.Outlined.CleaningServices,
                        enabled = selectedItems.isNotEmpty(),
                        onClick = { showConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("cleaner_delete_button")
                    )
                }

                items(filtered, key = { it.id }) { file ->
                    XtsCard(
                        padding = 10.dp,
                        onClick = { onToggleFile(file.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = file.selected,
                                onCheckedChange = { onToggleFile(file.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    XtsStatusPill(file.category, if (file.category == "Duplicates") XtsAmber else XtsCyan)
                                    if (file.duplicateGroup != null) {
                                        Text("#${file.duplicateGroup}", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                                    }
                                }
                            }
                            Text(
                                text = DeviceTelemetryProvider.formatBytes(file.sizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else if (!isScanning) {
                item {
                    XtsCard {
                        Text(
                            text = "Tap Scan Cache to inspect safe app cache & temp files, or Pick Folder (SAF) to analyze large files and SHA-256 duplicates in any folder you choose.",
                            style = MaterialTheme.typography.bodySmall,
                            color = XtsMutedText
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    XtsSectionHeader(title = stringResource(R.string.cleaner_history))
                }
                items(history.take(10), key = { it.id }) { entry ->
                    XtsCard(padding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(DeviceTelemetryProvider.formatBytes(entry.bytesReclaimed), style = MaterialTheme.typography.labelMedium, color = XtsGreen)
                        }
                        Text(dateFmt.format(Date(entry.cleanedAtMs)), style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(stringResource(R.string.cleaner_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Delete ${selectedItems.size} file(s) totaling ${DeviceTelemetryProvider.formatBytes(selectedBytes)}?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    selectedItems.take(8).forEach {
                        Text("• ${it.name} (${DeviceTelemetryProvider.formatBytes(it.sizeBytes)})", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selectedItems.size > 8) {
                        Text("…and ${selectedItems.size - 8} more", style = MaterialTheme.typography.labelSmall, color = XtsMutedText)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onConfirmDelete()
                    }
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
