package com.example.tv.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.model.DEFAULT_STREAMING_SERVERS
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.tv.GlobalFlixTvApplication
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PlayerReadyGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream
import java.util.Locale

private enum class TvAudioBoostMode(val gainMb: Int, val label: String) {
    BOOST(1200, "Audio +12dB"),
    MAX(2000, "Audio +20dB"),
    OFF(0, "Audio Normal");

    fun next(): TvAudioBoostMode = when (this) {
        BOOST -> MAX
        MAX -> OFF
        OFF -> BOOST
    }
}

private data class ResolvedDirectStream(
    val url: String,
    val referer: String,
    val userAgent: String,
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun TvPlayerScreen(
    media: MediaItem,
    initialSeason: Int,
    initialEpisode: Int,
    initialPositionMs: Long = 0L,
    onProgressUpdate: (positionMs: Long, durationMs: Long, season: Int, episode: Int) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var selectedServerIndex by remember(media.id) { mutableIntStateOf(0) }
    var currentSeason by remember(media.id, initialSeason) { mutableIntStateOf(initialSeason.coerceAtLeast(1)) }
    var currentEpisode by remember(media.id, initialEpisode) { mutableIntStateOf(initialEpisode.coerceAtLeast(1)) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var audioBoostMode by remember { mutableStateOf(TvAudioBoostMode.BOOST) }

    var resolvedStream by remember(media.id, selectedServerIndex, currentSeason, currentEpisode, reloadNonce) {
        mutableStateOf<ResolvedDirectStream?>(null)
    }
    var disableNativeForCurrentAttempt by remember(media.id, selectedServerIndex, currentSeason, currentEpisode, reloadNonce) {
        mutableStateOf(false)
    }
    var playerLoading by remember(media.id, selectedServerIndex, currentSeason, currentEpisode, reloadNonce) {
        mutableStateOf(true)
    }
    var playerError by remember(media.id, selectedServerIndex, currentSeason, currentEpisode, reloadNonce) {
        mutableStateOf<String?>(null)
    }
    var showOverlay by remember { mutableStateOf(true) }
    var lastInteractionNonce by remember { mutableIntStateOf(0) }

    val failedServers = remember(media.id, currentSeason, currentEpisode) {
        mutableStateMapOf<Int, Boolean>()
    }

    // Flush home-screen poster memory caches immediately so video decoding has maximum free RAM (Netflix pattern)
    LaunchedEffect(media.id) {
        GlobalFlixTvApplication.clearImageMemoryForPlayback(context)
    }

    // Immersive full-bleed TV window + wake lock
    DisposableEffect(activity, view) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Media audio focus + optional LoudnessEnhancer
    DisposableEffect(audioManager) {
        val listener = AudioManager.OnAudioFocusChangeListener { }
        val focusReq = if (audioManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                .setOnAudioFocusChangeListener(listener)
                .build()
                .also { runCatching { audioManager.requestAudioFocus(it) } }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                audioManager?.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
            null
        }
        onDispose {
            if (audioManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusReq != null) {
                    runCatching { audioManager.abandonAudioFocusRequest(focusReq) }
                } else {
                    @Suppress("DEPRECATION")
                    runCatching { audioManager.abandonAudioFocus(listener) }
                }
            }
        }
    }

    DisposableEffect(audioBoostMode) {
        val enhancer = if (audioBoostMode.gainMb > 0) {
            runCatching {
                LoudnessEnhancer(0).apply {
                    setTargetGain(audioBoostMode.gainMb)
                    enabled = true
                }
            }.getOrNull()
        } else {
            null
        }
        onDispose {
            runCatching {
                enhancer?.enabled = false
                enhancer?.release()
            }
        }
    }

    // Auto-hide remote HUD after 5.5 seconds of inactivity during active playback
    LaunchedEffect(showOverlay, lastInteractionNonce, playerLoading, playerError) {
        if (showOverlay && !playerLoading && playerError == null) {
            delay(5500L)
            showOverlay = false
        }
    }

    val embedUrl = remember(media.id, selectedServerIndex, currentSeason, currentEpisode) {
        media.buildEmbedUrl(
            serverIndex = selectedServerIndex,
            season = currentSeason,
            episode = currentEpisode,
        )
    }

    // Check if the URL itself is already a direct HLS/MP4 media stream
    LaunchedEffect(embedUrl, disableNativeForCurrentAttempt) {
        if (!disableNativeForCurrentAttempt && isDirectStreamUrl(embedUrl)) {
            resolvedStream = ResolvedDirectStream(
                url = embedUrl,
                referer = embedUrl,
                userAgent = TV_DESKTOP_USER_AGENT,
            )
            playerError = null
        }
    }

    val switchToNextServer: () -> Unit = {
        failedServers[selectedServerIndex] = true
        val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
        selectedServerIndex = nextIdx
        resolvedStream = null
        disableNativeForCurrentAttempt = false
        playerError = null
        playerLoading = true
        showOverlay = true
        lastInteractionNonce++
    }

    val usingNativeExo = resolvedStream != null && !disableNativeForCurrentAttempt

    BackHandler {
        if (usingNativeExo && showOverlay && playerError == null) {
            showOverlay = false
        } else {
            onBack()
        }
    }

    val overlayFocusRequester = remember { FocusRequester() }
    LaunchedEffect(showOverlay, usingNativeExo) {
        if (showOverlay && usingNativeExo) {
            runCatching { overlayFocusRequester.requestFocus() }
        }
    }

    var exoPlayPauseAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var exoSeekByAction by remember { mutableStateOf<((Long) -> Unit)?>(null) }
    var exoIsPlaying by remember { mutableStateOf(false) }
    var exoPositionMs by remember { mutableLongStateOf(0L) }
    var exoDurationMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    val code = event.nativeKeyEvent.keyCode
                    if (code == KeyEvent.KEYCODE_MENU ||
                        code == KeyEvent.KEYCODE_INFO ||
                        code == KeyEvent.KEYCODE_DPAD_UP ||
                        code == KeyEvent.KEYCODE_DPAD_DOWN
                    ) {
                        showOverlay = true
                        lastInteractionNonce++
                    } else if (usingNativeExo && code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                        exoPlayPauseAction?.invoke()
                        showOverlay = true
                        lastInteractionNonce++
                        return@onPreviewKeyEvent true
                    } else if (usingNativeExo && !showOverlay &&
                        (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER)
                    ) {
                        exoPlayPauseAction?.invoke()
                        showOverlay = true
                        lastInteractionNonce++
                        return@onPreviewKeyEvent true
                    } else if (usingNativeExo && !showOverlay && code == KeyEvent.KEYCODE_DPAD_LEFT) {
                        exoSeekByAction?.invoke(-15_000L)
                        showOverlay = true
                        lastInteractionNonce++
                        return@onPreviewKeyEvent true
                    } else if (usingNativeExo && !showOverlay && code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        exoSeekByAction?.invoke(15_000L)
                        showOverlay = true
                        lastInteractionNonce++
                        return@onPreviewKeyEvent true
                    }
                }
                false
            },
    ) {
        val activeDirect = resolvedStream
        val shouldApplyResumeSeek = remember(media.id, currentSeason, currentEpisode) {
            currentSeason == initialSeason && currentEpisode == initialEpisode && initialPositionMs > 5_000L
        }
        if (usingNativeExo && activeDirect != null) {
            // Native Hardware ExoPlayer (reclaims ~150-250 MB Chromium WebView RAM on 2 GB RAM TVs)
            TvExoPlayerSurface(
                stream = activeDirect,
                initialPositionMs = if (shouldApplyResumeSeek) initialPositionMs else 0L,
                onProgressChanged = { posMs, durMs ->
                    onProgressUpdate(posMs, durMs, currentSeason, currentEpisode)
                },
                onReady = {
                    playerLoading = false
                    playerError = null
                },
                onBuffering = { buffering ->
                    playerLoading = buffering
                },
                onPlaybackStateUpdate = { playing, posMs, durMs ->
                    exoIsPlaying = playing
                    exoPositionMs = posMs
                    exoDurationMs = durMs
                },
                onBindControls = { playPause, seekBy ->
                    exoPlayPauseAction = playPause
                    exoSeekByAction = seekBy
                },
                onFallbackToWebView = { reason ->
                    Log.w("TvPlayer", "Native ExoPlayer fallback to WebView: $reason")
                    disableNativeForCurrentAttempt = true
                    resolvedStream = null
                    playerLoading = true
                    playerError = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Single lightweight WebView (doubles as stream sniffer & MSE fallback player)
            TvSingleWebViewPlayer(
                embedUrl = embedUrl,
                reloadNonce = reloadNonce,
                captureDirectStream = !disableNativeForCurrentAttempt,
                onStreamCaptured = { captured ->
                    if (!disableNativeForCurrentAttempt && resolvedStream == null) {
                        Log.i("TvPlayer", "Switching to Native ExoPlayer: ${captured.url}")
                        resolvedStream = captured
                        playerError = null
                    }
                },
                onLoadingChange = { playerLoading = it },
                onErrorChange = { err ->
                    if (err != null) {
                        val allTried = failedServers.size >= DEFAULT_STREAMING_SERVERS.size - 1
                        if (!allTried) {
                            switchToNextServer()
                        } else {
                            playerError = err
                            showOverlay = true
                        }
                    } else {
                        playerError = null
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (usingNativeExo && playerLoading && !exoIsPlaying && playerError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(DeepCharcoal.copy(alpha = 0.82f), RoundedCornerShape(14.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = CrimsonRed,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                    )
                    Text(
                        text = "Buffering hardware stream…",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                }
            }
        }

        if (playerError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchBlack.copy(alpha = 0.92f))
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "Unable to play stream ($playerError)",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionPillButton(
                            label = "Next Server",
                            icon = Icons.Default.SwapHoriz,
                            isPrimary = true,
                            onClick = switchToNextServer,
                        )
                        TvActionPillButton(
                            label = "Retry",
                            icon = Icons.Default.Refresh,
                            onClick = {
                                playerError = null
                                playerLoading = true
                                reloadNonce++
                            },
                        )
                        TvActionPillButton(
                            label = "Back",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onBack,
                        )
                    }
                }
            }
        }

        // TV Remote HUD Overlay (shown at start, on D-Pad UP/DOWN/MENU, and auto-hides)
        AnimatedVisibility(
            visible = showOverlay && playerError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top HUD bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(PitchBlack.copy(alpha = 0.92f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 28.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        TvActionPillButton(
                            label = "Back",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onBack,
                        )
                        Column {
                            Text(
                                text = if (media.type == MediaType.TV) {
                                    "${media.title} • S$currentSeason E$currentEpisode"
                                } else {
                                    media.title
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (usingNativeExo) PlayerReadyGreen else ElevatedCharcoal,
                                            RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (usingNativeExo) "NATIVE EXOPLAYER" else "EMBED MODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (usingNativeExo) PitchBlack else YellowGold,
                                    )
                                }
                                Text(
                                    text = "${DEFAULT_STREAMING_SERVERS[selectedServerIndex].label} • ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].qualityBadge}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSilver,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvActionPillButton(
                            label = audioBoostMode.label,
                            icon = if (audioBoostMode == TvAudioBoostMode.OFF) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            onClick = {
                                audioBoostMode = audioBoostMode.next()
                                lastInteractionNonce++
                            },
                        )
                        TvActionPillButton(
                            label = "Next Server",
                            icon = Icons.Default.SwapHoriz,
                            onClick = switchToNextServer,
                        )
                        if (media.type == MediaType.TV) {
                            TvActionPillButton(
                                label = "Next Ep",
                                icon = Icons.Default.SkipNext,
                                onClick = {
                                    val seasonCount = media.seasons.firstOrNull { it.seasonNumber == currentSeason }?.episodeCount ?: 20
                                    if (currentEpisode < seasonCount) {
                                        currentEpisode++
                                    } else {
                                        currentSeason++
                                        currentEpisode = 1
                                    }
                                    playerLoading = true
                                    lastInteractionNonce++
                                },
                            )
                        }
                    }
                }

                // Bottom Native ExoPlayer Transport Controls
                if (usingNativeExo) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, PitchBlack.copy(alpha = 0.94f)),
                                ),
                            )
                            .padding(horizontal = 28.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val progress = if (exoDurationMs > 0L) {
                            (exoPositionMs.toFloat() / exoDurationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = CrimsonRed,
                            trackColor = DeepCharcoal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TvActionPillButton(
                                    label = "-15s",
                                    icon = Icons.Default.FastRewind,
                                    onClick = {
                                        exoSeekByAction?.invoke(-15_000L)
                                        lastInteractionNonce++
                                    },
                                )
                                TvActionPillButton(
                                    label = if (exoIsPlaying) "Pause" else "Play",
                                    icon = if (exoIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    isPrimary = true,
                                    onClick = {
                                        exoPlayPauseAction?.invoke()
                                        lastInteractionNonce++
                                    },
                                    modifier = Modifier.focusRequester(overlayFocusRequester),
                                )
                                TvActionPillButton(
                                    label = "+15s",
                                    icon = Icons.Default.FastForward,
                                    onClick = {
                                        exoSeekByAction?.invoke(15_000L)
                                        lastInteractionNonce++
                                    },
                                )
                                TvActionPillButton(
                                    label = "Embed Fallback",
                                    icon = Icons.Default.Refresh,
                                    onClick = {
                                        disableNativeForCurrentAttempt = true
                                        resolvedStream = null
                                        playerLoading = true
                                    },
                                )
                            }

                            Text(
                                text = "${formatTimeMs(exoPositionMs)} / ${formatTimeMs(exoDurationMs)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun TvExoPlayerSurface(
    stream: ResolvedDirectStream,
    initialPositionMs: Long = 0L,
    onProgressChanged: (Long, Long) -> Unit = { _, _ -> },
    onReady: () -> Unit,
    onBuffering: (Boolean) -> Unit,
    onPlaybackStateUpdate: (Boolean, Long, Long) -> Unit,
    onBindControls: (playPause: () -> Unit, seekBy: (Long) -> Unit) -> Unit,
    onFallbackToWebView: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var didSeekInitial by remember(stream.url, initialPositionMs) { mutableStateOf(false) }

    val exoPlayer = remember(stream.url) {
        // Strict low-RAM LoadControl tuned for 2 GB RAM Smart TVs
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                10_000, // minBufferMs
                25_000, // maxBufferMs
                2_000,  // bufferForPlaybackMs
                4_000,  // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val headers = mutableMapOf<String, String>()
        if (stream.referer.isNotBlank()) {
            headers["Referer"] = stream.referer
            val refUri = Uri.parse(stream.referer)
            if (!refUri.scheme.isNullOrBlank() && !refUri.host.isNullOrBlank()) {
                headers["Origin"] = "${refUri.scheme}://${refUri.host}"
            }
        }

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(stream.userAgent.ifBlank { TV_DESKTOP_USER_AGENT })
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)
            .setDefaultRequestProperties(headers)

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                playWhenReady = true
                setMediaItem(ExoMediaItem.fromUri(stream.url))
                prepare()
            }
    }

    LaunchedEffect(exoPlayer) {
        onBindControls(
            {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            },
            { deltaMs ->
                val target = (exoPlayer.currentPosition + deltaMs).coerceAtLeast(0L)
                exoPlayer.seekTo(target)
            },
        )
        var tickCount = 0
        while (true) {
            val playing = exoPlayer.isPlaying
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            onPlaybackStateUpdate(playing, pos, dur)
            if (playing) {
                onReady()
            }
            tickCount++
            if (playing && pos > 0L && tickCount % 20 == 0) {
                onProgressChanged(pos, dur)
            }
            delay(500L)
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val playerListener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    onReady()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> if (!exoPlayer.isPlaying) onBuffering(true)
                    Player.STATE_READY -> {
                        if (!didSeekInitial && initialPositionMs > 5_000L) {
                            didSeekInitial = true
                            val dur = exoPlayer.duration.coerceAtLeast(0L)
                            if (dur == 0L || initialPositionMs < dur - 10_000L) {
                                exoPlayer.seekTo(initialPositionMs)
                            }
                        }
                        onReady()
                    }
                    Player.STATE_ENDED -> {
                        onBuffering(false)
                        onProgressChanged(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
                    }
                    else -> {}
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onFallbackToWebView(error.errorCodeName)
            }
        }
        exoPlayer.addListener(playerListener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    if (pos > 0L) onProgressChanged(pos, dur)
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0L) onProgressChanged(pos, dur)
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(playerListener)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                player = exoPlayer
                keepScreenOn = true
                setShutterBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        },
        modifier = modifier.focusable(false),
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TvSingleWebViewPlayer(
    embedUrl: String,
    reloadNonce: Int,
    captureDirectStream: Boolean,
    onStreamCaptured: (ResolvedDirectStream) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val allowedHost = remember(embedUrl) { Uri.parse(embedUrl).host?.lowercase().orEmpty() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var hasRevealedPlayer by remember(embedUrl, reloadNonce) { mutableStateOf(false) }

    LaunchedEffect(embedUrl, reloadNonce) {
        delay(1500L)
        if (!hasRevealedPlayer) {
            hasRevealedPlayer = true
            onLoadingChange(false)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val current = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { current.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { current.onResume() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val viewToDestroy = webViewRef
            webViewRef = null
            safelyDestroyPlayerWebView(viewToDestroy)
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(PitchBlack.toArgb())
                setLayerType(View.LAYER_TYPE_NONE, null)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                }
                val webView = this
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(webView, true)
                }
                if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                    runCatching {
                        WebViewCompat.addDocumentStartJavaScript(webView, TV_DRM_SHIM_JS, setOf("*"))
                    }
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = false
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString = TV_DESKTOP_USER_AGENT
                    setSupportMultipleWindows(true)
                    javaScriptCanOpenWindowsAutomatically = false
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        if (newProgress >= 35 && !hasRevealedPlayer) {
                            hasRevealedPlayer = true
                            onLoadingChange(false)
                        }
                    }

                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: Message?,
                    ): Boolean = false

                    override fun onPermissionRequest(request: PermissionRequest?) {
                        request?.deny()
                    }

                    override fun onJsAlert(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                        r?.cancel()
                        return true
                    }

                    override fun onJsConfirm(v: WebView?, u: String?, m: String?, r: JsResult?): Boolean {
                        r?.cancel()
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        if (!hasRevealedPlayer) {
                            onLoadingChange(true)
                        }
                    }

                    override fun onPageCommitVisible(view: WebView?, url: String?) {
                        hasRevealedPlayer = true
                        onLoadingChange(false)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        hasRevealedPlayer = true
                        onLoadingChange(false)
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        val url = request?.url?.toString().orEmpty()
                        val host = request?.url?.host?.lowercase().orEmpty()
                        if (host.endsWith(".local") || isKnownTvAdHost(host)) {
                            return WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                204,
                                "No Content",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0)),
                            )
                        }
                        val lowerUrl = url.lowercase(Locale.US)
                        if (lowerUrl.contains(".m3u8") || lowerUrl.contains(".mpd") || lowerUrl.contains(".mp4") || lowerUrl.endsWith(".ts") || lowerUrl.contains(".ts?")) {
                            view?.post {
                                hasRevealedPlayer = true
                                onLoadingChange(false)
                            }
                        }
                        if (captureDirectStream && isDirectStreamUrl(url)) {
                            val ref = request?.requestHeaders?.get("Referer") ?: embedUrl
                            val ua = request?.requestHeaders?.get("User-Agent") ?: TV_DESKTOP_USER_AGENT
                            view?.post {
                                onStreamCaptured(ResolvedDirectStream(url = url, referer = ref, userAgent = ua))
                            }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val scheme = uri.scheme?.lowercase().orEmpty()
                        if (scheme != "http" && scheme != "https") return true
                        val targetHost = uri.host?.lowercase().orEmpty()
                        if (targetHost.isEmpty() || isKnownTvAdHost(targetHost)) return true
                        if (request.isForMainFrame && request.hasGesture()) {
                            val trusted = targetHost.contains(allowedHost.removePrefix("www.")) ||
                                TV_TRUSTED_HOSTS.any { targetHost == it || targetHost.endsWith(".$it") }
                            if (!trusted) return true
                        }
                        return false
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true && error?.errorCode != ERROR_UNSUPPORTED_SCHEME) {
                            onLoadingChange(false)
                            onErrorChange(error?.description?.toString() ?: "Server error")
                        }
                    }

                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?,
                    ) {
                        val code = errorResponse?.statusCode ?: 200
                        if (request?.isForMainFrame == true && (code == 404 || code >= 500)) {
                            onLoadingChange(false)
                            onErrorChange("HTTP $code")
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?,
                    ): Boolean {
                        if (webViewRef === view) webViewRef = null
                        safelyDestroyPlayerWebView(view)
                        onLoadingChange(false)
                        onErrorChange("Player renderer restarted")
                        return true
                    }
                }
                loadUrl(embedUrl)
                tag = "$embedUrl#$reloadNonce"
                webViewRef = this
            }
        },
        update = { webView ->
            val targetTag = "$embedUrl#$reloadNonce"
            if (webView.tag != targetTag) {
                webView.tag = targetTag
                hasRevealedPlayer = false
                onLoadingChange(true)
                webView.loadUrl(embedUrl)
            }
        },
        onRelease = { released ->
            if (webViewRef === released) webViewRef = null
            safelyDestroyPlayerWebView(released)
        },
        modifier = modifier,
    )
}

private fun safelyDestroyPlayerWebView(webView: WebView?) {
    if (webView == null) return
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.clearCache(true)
        webView.clearHistory()
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    }
}

private fun isDirectStreamUrl(url: String): Boolean {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return false
    val lower = url.lowercase(Locale.US)
    if (lower.endsWith(".ts") || lower.contains(".ts?") || lower.contains(".vtt") || lower.contains(".srt")) {
        return false
    }
    return lower.contains(".m3u8") ||
        lower.contains(".mpd") ||
        lower.contains(".mp4")
}

private fun formatTimeMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private const val TV_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private val TV_DRM_SHIM_JS = """
    (function() {
      try {
        if (navigator && navigator.requestMediaKeySystemAccess) {
          navigator.requestMediaKeySystemAccess = function() {
            return Promise.reject(new DOMException('Key system not supported', 'NotSupportedError'));
          };
        }
      } catch (e) {}
    })();
""".trimIndent()

private val TV_AD_HOSTS = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "popads.net",
    "popcash.net",
    "propellerads.com",
    "propu.sh",
    "adsterra.com",
    "highperformanceformat.com",
    "topcreativeformat.com",
    "profitablegatecpm.com",
    "effectivegatecpm.com",
    "monetag.com",
    "exoclick.com",
    "juicyads.com",
    "histats.com",
    "acscdn.com",
    "onclickalgo.com",
    "onclickads.net",
    "tsyndicate.com",
    "trafficjunky.com",
    "realsrv.com",
    "adtng.com",
    "bnmla.com",
)

private val TV_TRUSTED_HOSTS = listOf(
    "vidlink.pro",
    "vidsrc.sh",
    "vidsrc.xyz",
    "vidsrc.in",
    "vidsrc.pm",
    "vidsrc.net",
    "multiembed.mov",
    "streamingnow.mov",
    "cloudflare.com",
)

private fun isKnownTvAdHost(host: String): Boolean {
    if (host.isBlank()) return false
    return TV_AD_HOSTS.any { marker -> host == marker || host.endsWith(".$marker") }
}
