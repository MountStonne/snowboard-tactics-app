package com.snowboardtactics.app.ui.components

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.snowboardtactics.app.R
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

private val PLAYBACK_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private const val DEFAULT_FPS = 30f
private const val CONTROLS_AUTO_HIDE_MS = 2000L
// Frames advanced per tap on ⏮ / ⏭. Shared across all VideoPlayer instances so
// the user's chosen step size persists when navigating between tactics. Resets
// to 10 only on app restart.
private val SHARED_FRAMES_PER_STEP = mutableIntStateOf(10)

// Media3 marks several APIs we rely on (DefaultLoadControl.setBackBuffer,
// SeekParameters.EXACT, DefaultMediaSourceFactory, PlayerView's surface_type
// XML attr, etc.) with @UnstableApi, which is an Android `@RequiresOptIn`
// annotation — distinct from Kotlin's @RequiresOptIn. Kotlin's @OptIn doesn't
// satisfy it; we need androidx.annotation.OptIn instead. The Material3 Slider
// experimental API still goes through Kotlin's @OptIn.
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayer(
    tacticId: String,
    videoUri: String,
    fullscreen: Boolean,
    showFullscreenToggle: Boolean,
    onToggleFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val language = LocalLanguage.current

    var savedPosition by rememberSaveable(tacticId) { mutableLongStateOf(0L) }
    var savedSpeed by rememberSaveable(tacticId) { mutableFloatStateOf(1.0f) }
    var frameRate by remember(tacticId) { mutableFloatStateOf(DEFAULT_FPS) }
    var currentSpeed by rememberSaveable(tacticId) { mutableFloatStateOf(savedSpeed) }
    var isPlaying by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(false) }
    var isFastForwarding by remember { mutableStateOf(false) }
    var framesPerStep by SHARED_FRAMES_PER_STEP

    // Seek-bar state. Position is polled while the bar is visible (the loop in
    // the LaunchedEffect below); during a drag, we hold the user's scrub value
    // in scrubPositionMs and don't push it to the player until release.
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(fullscreen) { showControls = false }
    // Auto-hide controls 1s after they appear, but only while playing AND not
    // mid-scrub. If the user is dragging the seek bar, keep controls visible.
    LaunchedEffect(showControls, isPlaying, isUserScrubbing) {
        if (showControls && isPlaying && !isUserScrubbing) {
            delay(CONTROLS_AUTO_HIDE_MS)
            showControls = false
        }
    }

    val exoPlayer = remember(videoUri) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("SnowboardTactics/1.0 (Android)")
            .setConnectTimeoutMs(30_000)
            .setReadTimeoutMs(30_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)

        // Keep 60 seconds of decoded data BEHIND the current position. ExoPlayer's
        // default back buffer is 0, which means every backward seek has to re-read
        // from the source — visibly slower than forward seeking. Tactic clips are
        // all under a minute, so this effectively pins the whole video in memory
        // and makes backward frame-step feel identical to forward.
        val loadControl = DefaultLoadControl.Builder()
            .setBackBuffer(60_000, true)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(videoUri))
                setSeekParameters(SeekParameters.EXACT)
                prepare()
                playWhenReady = false
                playbackParameters = PlaybackParameters(savedSpeed)
                if (savedPosition > 0) seekTo(savedPosition)
            }
    }

    // Poll the player's current position every 200ms while the bar is visible.
    // No need to update otherwise — the bar isn't drawn so nothing reads these.
    LaunchedEffect(showControls, exoPlayer) {
        while (showControls) {
            if (!isUserScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(200)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                tracks.groups.forEach { group ->
                    if (group.type == C.TRACK_TYPE_VIDEO) {
                        for (i in 0 until group.length) {
                            val fr = group.getTrackFormat(i).frameRate
                            if (fr > 0f) frameRate = fr
                        }
                    }
                }
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            savedPosition = exoPlayer.currentPosition
            savedSpeed = exoPlayer.playbackParameters.speed
            exoPlayer.removeListener(listener)
            // exoPlayer.release() tears down hardware video/audio decoders and
            // can block the main thread for 500-800ms on Samsung devices.
            // If we call it synchronously here, the user's next tap (e.g. the
            // hamburger right after pressing back) lands during that block —
            // touch events get queued but Compose can't dispatch them, and
            // the whole UI freezes until the block ends. By deferring release
            // to the next message-queue cycle, we let the navigation animation
            // and recomposition finish first, and the next tap is processed
            // against the freshly-restored list screen normally.
            val player = exoPlayer
            player.stop()
            Handler(Looper.getMainLooper()).post { player.release() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) exoPlayer.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val applySpeed: (Float) -> Unit = { speed ->
        currentSpeed = speed
        exoPlayer.playbackParameters = PlaybackParameters(speed)
    }

    val togglePlayPause: () -> Unit = {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    // Frame stepping: pure synchronous pause + seek.
    //
    // Because we re-encoded all videos with GOP=1 (every frame is its own keyframe),
    // ExoPlayer's seekTo on a paused player paints the target frame immediately —
    // no decoder catch-up is needed, no play/pause cycle to "wake the renderer",
    // no VideoFrameMetadataListener to wait on. Just seek and we're done.
    //
    // Rapid clicks are handled by the player itself: each seekTo supersedes the
    // previous one. No coroutines, no cancellation, no race conditions.
    val stepFrame: (Boolean) -> Unit = { forward ->
        val fps = if (frameRate > 0f) frameRate else DEFAULT_FPS
        val stepDurMs = (1000f * framesPerStep / fps).toLong().coerceAtLeast(1L)
        val delta = if (forward) stepDurMs else -stepDurMs
        val duration = exoPlayer.duration.coerceAtLeast(0L)
        val target = (exoPlayer.currentPosition + delta).coerceIn(0L, duration)
        exoPlayer.pause()
        exoPlayer.seekTo(target)
    }

    Column(modifier) {
        Box(
            modifier = (if (fullscreen) {
                Modifier.fillMaxSize().background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black, RoundedCornerShape(12.dp))
            }).pointerInput(Unit) {
                detectVideoGestures(
                    onSingleTap = { showControls = !showControls },
                    onDoubleTap = togglePlayPause,
                    onLongPressStart = {
                        exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                        isFastForwarding = true
                    },
                    onLongPressEnd = {
                        exoPlayer.playbackParameters = PlaybackParameters(currentSpeed)
                        isFastForwarding = false
                    },
                )
            }.pointerInput(fullscreen) {
                // Swipe-down to exit fullscreen. Only active while fullscreen so
                // it doesn't interfere with normal viewing. Tap gestures still work
                // (they don't cross touchSlop, so this detector never fires).
                if (fullscreen) {
                    val thresholdPx = 80.dp.toPx()
                    var totalDownDy = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDownDy = 0f },
                        onDragEnd = {
                            if (totalDownDy > thresholdPx) onExitFullscreen()
                            totalDownDy = 0f
                        },
                        onDragCancel = { totalDownDy = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0f) totalDownDy += dragAmount
                            change.consume()
                        },
                    )
                }
            },
        ) {
            AndroidView(
                // Inflated from layout/video_player_surface.xml so we get
                // surface_type="texture_view" — Compose's exit fade animates the
                // video layer together with the rest of the screen instead of
                // leaving a visible SurfaceView square behind for half a second.
                factory = { ctx ->
                    (LayoutInflater.from(ctx)
                        .inflate(R.layout.video_player_surface, null) as PlayerView)
                        .apply { player = exoPlayer }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (showControls) {
                IconButton(
                    onClick = togglePlayPause,
                    modifier = Modifier.align(Alignment.Center).size(80.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying)
                            UiStrings.pause.get(language)
                        else UiStrings.play.get(language),
                        modifier = Modifier.size(64.dp),
                        tint = Color.White.copy(alpha = 0.92f),
                    )
                }
            }

            // Speed badge: shown whenever the effective playback speed is non-default
            // (either a chip selection like 0.5x/1.5x, or the hold-to-2x override).
            val effectiveSpeed = if (isFastForwarding) 2.0f else currentSpeed
            if (effectiveSpeed != 1.0f) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${formatSpeed(effectiveSpeed)}x",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // Bottom controls bar: time | seek slider | duration | fullscreen.
            // The fullscreen icon is small enough (16dp) to fit within the bar's
            // background — sits at the bottom-right of the video without poking
            // above the dark strip.
            if (showControls) {
                val displayedPosMs = if (isUserScrubbing) scrubPositionMs else currentPositionMs
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatVideoTime(displayedPosMs),
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                    )
                    Slider(
                        value = displayedPosMs.toFloat(),
                        onValueChange = { v ->
                            isUserScrubbing = true
                            scrubPositionMs = v.toLong()
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(scrubPositionMs)
                            isUserScrubbing = false
                        },
                        valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(Color.White, CircleShape),
                            )
                        },
                        track = { sliderState ->
                            // Custom track (two stacked Boxes) so the active/inactive
                            // halves sit exactly at the vertical center of the Slider
                            // bounds — perfect alignment with the thumb. The default
                            // SliderDefaults.Track applies extra insets that throw the
                            // thumb off-center at small sizes.
                            val range = sliderState.valueRange.endInclusive -
                                sliderState.valueRange.start
                            val fraction = if (range > 0f) {
                                ((sliderState.value - sliderState.valueRange.start) / range)
                                    .coerceIn(0f, 1f)
                            } else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(
                                        Color.White.copy(alpha = 0.4f),
                                        CircleShape,
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(3.dp)
                                        .background(Color.White, CircleShape),
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .requiredHeight(20.dp),
                    )
                    Text(
                        text = formatVideoTime(durationMs),
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                    )
                    if (showFullscreenToggle) {
                        Icon(
                            imageVector = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = if (fullscreen)
                                UiStrings.exitFullscreen.get(language)
                            else UiStrings.enterFullscreen.get(language),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(16.dp)
                                .clickable { onToggleFullscreen() },
                        )
                    }
                }
            }
        }

        if (!fullscreen) {
            Spacer(Modifier.height(8.dp))
            FrameStepRow(
                framesPerStep = framesPerStep,
                onFramesPerStepChange = { framesPerStep = it },
                onPrev = { stepFrame(false) },
                onNext = { stepFrame(true) },
            )
            SpeedChipRow(currentSpeed = currentSpeed, onSelect = applySpeed)
        }
    }
}

/**
 * Custom gesture detector that distinguishes single tap / double tap / long press
 * start / long press end. The built-in `detectTapGestures` doesn't expose long-press
 * release, which we need to revert from "2x while held" back to the user's speed.
 */
private suspend fun PointerInputScope.detectVideoGestures(
    onSingleTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPressStart: () -> Unit,
    onLongPressEnd: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        down.consume()
        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
        val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis

        var firstUp: PointerInputChange? = null
        try {
            firstUp = withTimeout(longPressTimeout) {
                waitForUpOrCancellation()
            }
        } catch (_: PointerEventTimeoutCancellationException) {
            onLongPressStart()
            try {
                waitForUpOrCancellation()
            } finally {
                onLongPressEnd()
            }
            return@awaitEachGesture
        }

        if (firstUp == null) return@awaitEachGesture
        firstUp.consume()

        val secondDown = withTimeoutOrNull(doubleTapTimeout) {
            awaitFirstDown(requireUnconsumed = true)
        }
        if (secondDown == null) {
            onSingleTap()
        } else {
            secondDown.consume()
            waitForUpOrCancellation()?.consume()
            onDoubleTap()
        }
    }
}

@Composable
private fun FrameStepRow(
    framesPerStep: Int,
    onFramesPerStepChange: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val language = LocalLanguage.current
    val focusManager = LocalFocusManager.current
    // Mirror the int as a string so the user can type freely (incl. transient
    // invalid states like ""). We push the parsed int upstream only when valid.
    // Re-keying on framesPerStep keeps us in sync if the value changes externally.
    var text by remember(framesPerStep) { mutableStateOf(framesPerStep.toString()) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = {
            focusManager.clearFocus()
            onPrev()
        }) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = UiStrings.previousFrame.get(language))
        }

        // "逐帧" / "Frame" label between the back button and the number input.
        Text(
            text = UiStrings.frameStepLabel.get(language),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        )

        // Compact number input. We use BasicTextField inside a bordered Box because
        // Material's OutlinedTextField has a 56dp min height that can't be overridden
        // cleanly, making it look disproportionately large next to the icon buttons.
        // Target dimensions: 56dp wide × 40dp tall (≈40% × 70% of the previous size).
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .width(28.dp)
                .height(40.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(8.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() }.take(4)
                    text = cleaned
                    cleaned.toIntOrNull()?.let { n ->
                        if (n in 1..1000) onFramesPerStepChange(n)
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            )
        }

        FilledTonalIconButton(onClick = {
            focusManager.clearFocus()
            onNext()
        }) {
            Icon(Icons.Filled.ChevronRight, contentDescription = UiStrings.nextFrame.get(language))
        }
    }
}

@Composable
private fun SpeedChipRow(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
) {
    val language = LocalLanguage.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${UiStrings.playbackSpeed.get(language)}:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp),
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(PLAYBACK_SPEEDS) { speed ->
                FilterChip(
                    selected = currentSpeed == speed,
                    onClick = { onSelect(speed) },
                    label = { Text("${formatSpeed(speed)}x") },
                )
            }
        }
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()

/** "1:23" style time, clamped to non-negative. UNSET duration shows as "0:00". */
private fun formatVideoTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
