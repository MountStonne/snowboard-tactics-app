package com.snowboardtactics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snowboardtactics.app.data.backup.BackupFileInfo
import com.snowboardtactics.app.data.repository.CacheStats
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExportDialog(
    defaultFilename: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    var name by remember { mutableStateOf(defaultFilename) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.exportDialogTitle.get(language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiStrings.exportDialogLabel.get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = UiStrings.exportDialogHelper.get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.ifBlank { defaultFilename }) },
                enabled = name.isNotBlank(),
            ) { Text(UiStrings.exportButton.get(language)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.cancel.get(language)) }
        },
    )
}

@Composable
fun ImportPickerDialog(
    files: List<BackupFileInfo>,
    onPick: (BackupFileInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.importDialogTitle.get(language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = UiStrings.importDialogWarning.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                if (files.isEmpty()) {
                    Text(
                        text = UiStrings.noBackupsYet.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(files, key = { it.file.absolutePath }) { info ->
                            BackupRowCard(info = info, onClick = { onPick(info) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.close.get(language)) }
        },
    )
}

@Composable
fun FileListDialog(
    files: List<BackupFileInfo>,
    dirPath: String,
    onDelete: (BackupFileInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${UiStrings.fileListDialogTitle.get(language)} (${files.size})")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${UiStrings.backupsLocation.get(language)}:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = dirPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                if (files.isEmpty()) {
                    Text(
                        text = UiStrings.noBackupsYet.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(files, key = { it.file.absolutePath }) { info ->
                            BackupRowCard(
                                info = info,
                                onClick = null,
                                trailing = {
                                    IconButton(onClick = { onDelete(info) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = UiStrings.deleteFile.get(language),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.close.get(language)) }
        },
    )
}

@Composable
fun ClearVideoCacheDialog(
    stats: CacheStats,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    val isEmpty = stats.count == 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.clearCacheDialogTitle.get(language)) },
        text = {
            Text(
                if (isEmpty) {
                    UiStrings.clearCacheDialogEmpty.get(language)
                } else {
                    String.format(
                        UiStrings.clearCacheDialogBody.get(language),
                        stats.count,
                        formatSize(stats.totalBytes),
                    )
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isEmpty,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(UiStrings.clearCacheConfirmButton.get(language)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.cancel.get(language)) }
        },
    )
}

@Composable
fun DownloadAllConfirmDialog(
    estimate: SettingsViewModel.DownloadEstimate,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.offlineDownloadConfirmTitle.get(language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = String.format(
                        UiStrings.offlineDownloadConfirmBody.get(language),
                        estimate.count,
                        formatSize(estimate.bytes),
                    ),
                )
                Text(
                    text = if (estimate.basedOnCache) {
                        UiStrings.offlineDownloadConfirmBodyEstimate.get(language)
                    } else {
                        String.format(
                            UiStrings.offlineDownloadConfirmBodyFallback.get(language),
                            formatSize(estimate.perFileBytes),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(UiStrings.offlineDownloadConfirmButton.get(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.cancel.get(language)) }
        },
    )
}

@Composable
fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val language = LocalLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiStrings.resetDialogTitle.get(language)) },
        text = { Text(UiStrings.resetDialogBody.get(language)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(UiStrings.resetConfirmButton.get(language)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiStrings.cancel.get(language)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupRowCard(
    info: BackupFileInfo,
    onClick: (() -> Unit)?,
    trailing: @Composable (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.InsertDriveFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.padding(start = 12.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = info.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${formatTimestamp(info.modifiedAt)} · ${formatSize(info.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

internal fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024L * 1024L -> "${bytes / (1024 * 1024)} MB"
    else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
