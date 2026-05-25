package com.snowboardtactics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory.fromContext(context),
    )
    val language = LocalLanguage.current
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val cacheStats by viewModel.cacheStats.collectAsStateWithLifecycle()
    val offlineStatus by viewModel.offlineStatus.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is SettingsViewModel.Event.ExportSuccess ->
                    "${UiStrings.snackbarExportedAs.get(language)} ${event.filename}"
                is SettingsViewModel.Event.ImportSuccess -> String.format(
                    UiStrings.snackbarImportedSummary.get(language),
                    event.favorites, event.ratings, event.notes,
                )
                SettingsViewModel.Event.ResetSuccess ->
                    UiStrings.snackbarResetDone.get(language)
                is SettingsViewModel.Event.VideoCacheCleared -> String.format(
                    UiStrings.snackbarVideoCacheCleared.get(language),
                    event.count,
                    formatSize(event.totalBytes),
                )
                is SettingsViewModel.Event.Failure ->
                    "${UiStrings.snackbarFailure.get(language)} ${event.message}"
            }
            snackbarHost.showSnackbar(message)
        }
    }

    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var showFileList by remember { mutableStateOf(false) }
    var showClearCache by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showDownloadConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(UiStrings.settings.get(language)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiStrings.back.get(language),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleLanguage() }) {
                        Icon(
                            Icons.Filled.Translate,
                            contentDescription = UiStrings.toggleLanguage.get(language),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Offline mode (bulk download) gets its own section at the top — it's
            // a "setup once" action distinct from the day-to-day data management below.
            Text(
                text = UiStrings.offlineMode.get(language),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OfflineModeCard(
                status = offlineStatus,
                onStart = { showDownloadConfirm = true },
                onCancel = { viewModel.cancelDownloadAll() },
            )

            Text(
                text = UiStrings.settingsSectionData.get(language),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )

            SettingsCard(
                icon = Icons.Outlined.FileDownload,
                title = UiStrings.exportData.get(language),
                description = UiStrings.exportDataDesc.get(language),
                onClick = { showExport = true },
            )
            SettingsCard(
                icon = Icons.Outlined.FileUpload,
                title = UiStrings.importData.get(language),
                description = UiStrings.importDataDesc.get(language),
                onClick = { showImport = true },
            )
            SettingsCard(
                icon = Icons.Outlined.FolderOpen,
                title = "${UiStrings.viewBackups.get(language)} (${backups.size})",
                description = UiStrings.viewBackupsDesc.get(language),
                onClick = { showFileList = true },
            )
            SettingsCard(
                icon = Icons.Outlined.VideoLibrary,
                title = if (cacheStats.count > 0)
                    "${UiStrings.clearVideoCache.get(language)} (${cacheStats.count} · ${formatSize(cacheStats.totalBytes)})"
                else UiStrings.clearVideoCache.get(language),
                description = UiStrings.clearVideoCacheDesc.get(language),
                onClick = { showClearCache = true },
                accent = MaterialTheme.colorScheme.error,
            )
            SettingsCard(
                icon = Icons.Outlined.DeleteForever,
                title = UiStrings.resetData.get(language),
                description = UiStrings.resetDataDesc.get(language),
                onClick = { showReset = true },
                accent = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showExport) {
        ExportDialog(
            defaultFilename = viewModel.defaultFilename(),
            onConfirm = { name ->
                viewModel.export(name)
                showExport = false
            },
            onDismiss = { showExport = false },
        )
    }
    if (showImport) {
        ImportPickerDialog(
            files = backups,
            onPick = { info ->
                viewModel.import(info.file)
                showImport = false
            },
            onDismiss = { showImport = false },
        )
    }
    if (showFileList) {
        FileListDialog(
            files = backups,
            dirPath = viewModel.backupsDirPath,
            onDelete = { info -> viewModel.deleteBackup(info.file) },
            onDismiss = { showFileList = false },
        )
    }
    if (showClearCache) {
        ClearVideoCacheDialog(
            stats = cacheStats,
            onConfirm = {
                viewModel.clearVideoCache()
                showClearCache = false
            },
            onDismiss = { showClearCache = false },
        )
    }
    if (showReset) {
        ResetConfirmDialog(
            onConfirm = {
                viewModel.resetAll()
                showReset = false
            },
            onDismiss = { showReset = false },
        )
    }
    if (showDownloadConfirm) {
        // Recompute each time the dialog opens so the estimate reflects whatever
        // is already cached at the moment the user taps "Download all".
        DownloadAllConfirmDialog(
            estimate = remember(offlineStatus) { viewModel.estimatedRemainingDownload() },
            onConfirm = {
                viewModel.downloadAllVideos()
                showDownloadConfirm = false
            },
            onDismiss = { showDownloadConfirm = false },
        )
    }
}

@Composable
private fun OfflineModeCard(
    status: SettingsViewModel.OfflineStatus,
    onStart: () -> Unit,
    onCancel: () -> Unit,
) {
    val language = LocalLanguage.current
    val isAllCached = status.isAllCached
    val isDownloading = status.isDownloading

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isAllCached) Icons.Filled.CheckCircle else Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Column(
                    modifier = Modifier.padding(start = 14.dp).weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isAllCached)
                            UiStrings.offlineAllReady.get(language)
                        else
                            UiStrings.offlineMode.get(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = when {
                            isAllCached ->
                                "${status.total} / ${status.total} · ${formatSize(status.cachedBytes)}"
                            isDownloading ->
                                "${UiStrings.offlineDownloading.get(language)} ${status.cached} / ${status.total}"
                            else ->
                                "${UiStrings.offlineModeDesc.get(language)}  (${status.cached} / ${status.total})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isDownloading) {
                LinearProgressIndicator(
                    progress = {
                        if (status.total == 0) 0f
                        else status.cached.toFloat() / status.total.toFloat()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            when {
                isAllCached -> { /* no button needed */ }
                isDownloading -> {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(UiStrings.offlineCancelAll.get(language))
                    }
                }
                else -> {
                    Button(
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                        Text(
                            modifier = Modifier.padding(start = 8.dp),
                            text = "${UiStrings.offlineDownloadAll.get(language)} (${status.total - status.cached})",
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            Column(
                modifier = Modifier.padding(start = 14.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
