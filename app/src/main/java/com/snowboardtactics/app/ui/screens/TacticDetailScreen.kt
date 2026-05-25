package com.snowboardtactics.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.snowboardtactics.app.data.repository.CacheStatus
import com.snowboardtactics.app.data.repository.VideoRepository
import com.snowboardtactics.app.ui.components.DifficultyDialog
import com.snowboardtactics.app.ui.components.NotesField
import com.snowboardtactics.app.ui.components.VideoPlayer
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.TacticDetailViewModel

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticDetailScreen(
    tacticId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Manual fullscreen toggle (portrait only). Auto-fullscreen is driven by orientation.
    var manualFullscreen by rememberSaveable { mutableStateOf(false) }
    val isFullscreen = manualFullscreen || isLandscape
    val showFullscreenToggle = !isLandscape

    val viewModel: TacticDetailViewModel = viewModel(
        factory = TacticDetailViewModel.Factory.fromContext(context, tacticId),
    )
    val language = LocalLanguage.current
    val userData by viewModel.userData.collectAsStateWithLifecycle()
    val isFavorite = userData?.isFavorite == true
    val rating = userData?.rating
    val note = userData?.note.orEmpty()

    val videoRepository = remember { VideoRepository.get(context) }
    val videoUri = remember(tacticId) { videoRepository.playbackUri(tacticId) }
    val statuses by videoRepository.statuses.collectAsStateWithLifecycle()
    val cacheStatus = statuses[tacticId] ?: CacheStatus.NotDownloaded

    var showDifficultyDialog by remember { mutableStateOf(false) }

    // Allow rotation on this screen only; restore portrait + system bars on leaving.
    DisposableEffect(activity) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, win.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Hide status / nav bar when fullscreen; restore when not.
    LaunchedEffect(isFullscreen, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (isFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Swipe-down handler: explicitly EXITS fullscreen (does not toggle). Clears any
    // manual override first; if currently in landscape auto-fullscreen, also force
    // the activity back to portrait — otherwise the screen would stay landscape and
    // re-enter fullscreen immediately. We re-allow rotation after 2s so users can
    // still rotate back to landscape later if they want.
    val exitFullscreen: () -> Unit = {
        manualFullscreen = false
        if (isLandscape && activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            scope.launch {
                delay(2000)
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
            }
        }
    }

    // Hoist the VideoPlayer subtree so its ExoPlayer + PlayerView survive the layout
    // swap between fullscreen Box and embedded Column. Without this, the player would
    // be re-created (re-buffering, lost position) on every fullscreen toggle.
    val videoPlayerContent = remember(videoUri) {
        movableContentOf<Boolean, Boolean, Modifier> { fs, showToggle, mod ->
            VideoPlayer(
                tacticId = tacticId,
                videoUri = videoUri,
                fullscreen = fs,
                showFullscreenToggle = showToggle,
                onToggleFullscreen = { manualFullscreen = !manualFullscreen },
                onExitFullscreen = exitFullscreen,
                modifier = mod,
            )
        }
    }

    if (isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            videoPlayerContent(true, showFullscreenToggle, Modifier.fillMaxSize())
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(viewModel.tactic.name.get(language), maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = UiStrings.back.get(language),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = UiStrings.toggleFavorite.get(language),
                                tint = if (isFavorite)
                                    MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.toggleLanguage() }) {
                            Icon(Icons.Filled.Translate, contentDescription = UiStrings.toggleLanguage.get(language))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = viewModel.tactic.name.get(language),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 16.dp),
                ) {
                    items(
                        items = listOf(viewModel.tactic.mainFocus) + viewModel.tactic.altFocus,
                        key = { it.name },
                    ) { focus ->
                        val isMain = focus == viewModel.tactic.mainFocus
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = { Text(focus.label(language)) },
                            colors = AssistChipDefaults.assistChipColors(
                                disabledContainerColor = if (isMain)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                disabledLabelColor = if (isMain)
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }

                videoPlayerContent(false, showFullscreenToggle, Modifier.fillMaxWidth())

                DownloadRow(
                    status = cacheStatus,
                    onDownload = { videoRepository.download(tacticId) },
                    onCancel = { videoRepository.cancelDownload(tacticId) },
                    onDelete = { videoRepository.delete(tacticId) },
                )

                FilledTonalButton(
                    onClick = { showDifficultyDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null)
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = if (rating != null) "${UiStrings.rateDifficulty.get(language)}: $rating / 10"
                        else UiStrings.rateDifficulty.get(language),
                    )
                }

                HorizontalDivider()

                SectionBlock(
                    header = UiStrings.labelWhat.get(language),
                    body = viewModel.tactic.what.get(language),
                )
                SectionBlock(
                    header = UiStrings.labelWhy.get(language),
                    body = viewModel.tactic.why.get(language),
                )
                SectionBlock(
                    header = UiStrings.labelHow.get(language),
                    body = viewModel.tactic.how.get(language),
                )

                HorizontalDivider()

                Text(
                    text = UiStrings.notesHeader.get(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                NotesField(
                    tacticId = tacticId,
                    initialNote = note,
                    placeholder = UiStrings.notesPlaceholder.get(language),
                    onCommit = { viewModel.setNote(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showDifficultyDialog) {
        DifficultyDialog(
            current = rating,
            onPick = { viewModel.setRating(it) },
            onDismiss = { showDifficultyDialog = false },
        )
    }
}

@Composable
private fun DownloadRow(
    status: CacheStatus,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val language = LocalLanguage.current
    when (status) {
        CacheStatus.NotDownloaded -> {
            OutlinedButton(
                onClick = onDownload,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null)
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    text = UiStrings.downloadForOffline.get(language),
                )
            }
        }
        is CacheStatus.Downloading -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${UiStrings.downloading.get(language)} ${status.percent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (status.bytesTotal > 0) {
                        Text(
                            text = "${formatBytes(status.bytesDone)} / ${formatBytes(status.bytesTotal)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onCancel) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = UiStrings.cancel.get(language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { status.percent.coerceIn(0, 100) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        CacheStatus.Downloaded -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                    text = UiStrings.availableOffline.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = UiStrings.removeCache.get(language),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        is CacheStatus.Error -> {
            OutlinedButton(
                onClick = onDownload,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    text = UiStrings.downloadFailed.get(language),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
private fun SectionBlock(header: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
