package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Log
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.ByteArrayInputStream
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.GlobalFlixApplication
import com.example.ads.AdsterraBannerFormat
import com.example.ads.SponsoredBannerSlot
import com.example.model.DEFAULT_STREAMING_SERVERS
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.example.ui.components.MediaCarousel
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PlayerReadyGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import com.example.util.DeviceProfileDetector
import kotlinx.coroutines.delay
import java.util.Locale

private enum class AudioBoostMode(val gainMb: Int, val shortLabel: String) {
    BOOST(1200, "+12dB"),
    MAX(2000, "+20dB"),
    OFF(0, "0dB"),
    ;

    fun next(): AudioBoostMode = when (this) {
        BOOST -> MAX
        MAX -> OFF
        OFF -> BOOST
    }
}

private enum class ServerAvailability {
    UNTESTED,
    CHECKING,
    READY,
    NOT_FOUND,
}

private data class ResolvedPhoneStream(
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
fun WatchScreen(
    media: MediaItem,
    relatedMedia: List<MediaItem>,
    watchlistIds: Set<String>,
    initialSeason: Int = 1,
    initialEpisode: Int = 1,
    initialPositionMs: Long = 0L,
    onProgressUpdate: (positionMs: Long, durationMs: Long, season: Int, episode: Int) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit,
    onSelectRelated: (MediaItem) -> Unit,
    onSeasonSelectedForEpisodes: (Int) -> Unit = {},
    onToggleWatchlist: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val isLowRam = remember(context) { DeviceProfileDetector.detect(context).isLowRam }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    // Release home-screen poster bitmaps immediately on playback entry so decoders have maximum headroom
    LaunchedEffect(media.id) {
        GlobalFlixApplication.clearImageMemoryForPlayback(context)
    }

    var selectedServerIndex by remember(media.id) { mutableIntStateOf(0) }
    var selectedSeason by remember(media.id) {
        mutableIntStateOf(initialSeason.coerceAtLeast(media.seasons.firstOrNull()?.seasonNumber ?: 1))
    }
    var selectedEpisode by remember(media.id) {
        mutableIntStateOf(initialEpisode.coerceAtLeast(1))
    }
    var audioBoostMode by remember { mutableStateOf(AudioBoostMode.BOOST) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var resolvedStream by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode, reloadNonce) {
        mutableStateOf<ResolvedPhoneStream?>(null)
    }
    var disableNativeForCurrentAttempt by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode, reloadNonce) {
        mutableStateOf(false)
    }
    var isPlayerLoading by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode, reloadNonce) {
        mutableStateOf(true)
    }
    var playerErrorMessage by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode, reloadNonce) {
        mutableStateOf<String?>(null)
    }

    var isFullscreenRequested by remember { mutableStateOf(false) }
    var isHtmlCustomFullscreen by remember { mutableStateOf(false) }
    var exitHtmlCustomSignal by remember { mutableIntStateOf(0) }
    var suppressAutoLandscape by remember { mutableStateOf(false) }

    val isPhysicalLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(isPhysicalLandscape) {
        if (!isPhysicalLandscape) {
            suppressAutoLandscape = false
        }
    }

    LaunchedEffect(suppressAutoLandscape) {
        if (suppressAutoLandscape) {
            delay(2200L)
            if (!isFullscreenRequested && !isHtmlCustomFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val activeFullscreen = isFullscreenRequested ||
        isHtmlCustomFullscreen ||
        (isPhysicalLandscape && !suppressAutoLandscape)

    val exitFullscreen: () -> Unit = {
        isFullscreenRequested = false
        if (isHtmlCustomFullscreen) {
            exitHtmlCustomSignal++
        }
        if (isPhysicalLandscape) {
            suppressAutoLandscape = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val enterFullscreen: () -> Unit = {
        suppressAutoLandscape = false
        isFullscreenRequested = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    BackHandler {
        if (activeFullscreen) {
            exitFullscreen()
        } else {
            onBack()
        }
    }

    LaunchedEffect(isFullscreenRequested, isHtmlCustomFullscreen) {
        if (isFullscreenRequested || isHtmlCustomFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // Apply immersive edge-to-edge bars & display cutout fill during wide landscape fullscreen
    DisposableEffect(activeFullscreen, activity, view) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (activeFullscreen) {
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { }
    }

    // Always restore portrait/unspecified orientation and system bars when exiting WatchScreen
    DisposableEffect(activity, view) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            val window = activity?.window
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val serverStatuses = remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateMapOf<Int, ServerAvailability>()
    }
    var autoFailoverEnabled by remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateOf(true)
    }
    var serverNotice by remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(media.id, selectedServerIndex, selectedSeason, selectedEpisode) {
        if (serverStatuses[selectedServerIndex] != ServerAvailability.READY) {
            serverStatuses[selectedServerIndex] = ServerAvailability.CHECKING
        }
    }

    val handleServerUnavailable: (String?) -> Unit = { reason ->
        val failedIndex = selectedServerIndex
        val failedLabel = DEFAULT_STREAMING_SERVERS[failedIndex].label
        serverStatuses[failedIndex] = ServerAvailability.NOT_FOUND
        val nextAvailable = DEFAULT_STREAMING_SERVERS.indices
            .map { (failedIndex + 1 + it) % DEFAULT_STREAMING_SERVERS.size }
            .firstOrNull { idx -> serverStatuses[idx] != ServerAvailability.NOT_FOUND }

        if (autoFailoverEnabled && nextAvailable != null && nextAvailable != failedIndex) {
            val nextLabel = DEFAULT_STREAMING_SERVERS[nextAvailable].label
            serverNotice = "$failedLabel unavailable • Trying $nextLabel…"
            selectedServerIndex = nextAvailable
            playerErrorMessage = null
            isPlayerLoading = true
        } else if (nextAvailable == null) {
            autoFailoverEnabled = false
            val serverCount = DEFAULT_STREAMING_SERVERS.size
            serverNotice = "Not found on any of the $serverCount servers for this title"
            playerErrorMessage = reason ?: "Media not found on all $serverCount servers"
        } else {
            serverNotice = "$failedLabel returned ${reason ?: "no stream"}"
            playerErrorMessage = reason ?: "Media not found on $failedLabel"
        }
    }

    // Hold full media audio focus so Android never ducks WebView stream output
    DisposableEffect(audioManager) {
        val focusChangeListener = AudioManager.OnAudioFocusChangeListener { }
        val focusRequest = if (audioManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { request ->
                    runCatching { audioManager.requestAudioFocus(request) }
                }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                audioManager?.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                )
            }
            null
        }
        onDispose {
            if (audioManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                    runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
                } else {
                    @Suppress("DEPRECATION")
                    runCatching { audioManager.abandonAudioFocus(focusChangeListener) }
                }
            }
        }
    }

    // Apply LoudnessEnhancer on the output mix so quiet movie streams stay clear and loud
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

    val embedUrl = remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode) {
        media.buildEmbedUrl(
            serverIndex = selectedServerIndex,
            season = selectedSeason,
            episode = selectedEpisode,
        )
    }

    LaunchedEffect(embedUrl, disableNativeForCurrentAttempt) {
        if (!disableNativeForCurrentAttempt && isDirectStreamUrl(embedUrl)) {
            resolvedStream = ResolvedPhoneStream(
                url = embedUrl,
                referer = embedUrl,
                userAgent = PHONE_STREAM_USER_AGENT,
            )
            playerErrorMessage = null
        }
    }

    val isInWatchlist = watchlistIds.contains(media.id)
    val usingNativeExo = resolvedStream != null && !disableNativeForCurrentAttempt
    val shouldApplyResumeSeek = remember(media.id, selectedSeason, selectedEpisode) {
        selectedSeason == initialSeason && selectedEpisode == initialEpisode && initialPositionMs > 5_000L
    }

    val playerSlot = remember(media.tmdbId, selectedServerIndex, selectedSeason, selectedEpisode, reloadNonce) {
        movableContentOf<Modifier> { slotModifier ->
            if (usingNativeExo && resolvedStream != null) {
                PhoneExoPlayerWithHud(
                    stream = resolvedStream!!,
                    mediaTitle = media.title,
                    serverLabel = DEFAULT_STREAMING_SERVERS[selectedServerIndex].label,
                    isLowRam = isLowRam,
                    isFullscreen = activeFullscreen,
                    isLoading = isPlayerLoading,
                    errorMessage = playerErrorMessage,
                    initialPositionMs = if (shouldApplyResumeSeek) initialPositionMs else 0L,
                    onProgressChanged = { posMs, durMs ->
                        onProgressUpdate(posMs, durMs, selectedSeason, selectedEpisode)
                    },
                    onReady = {
                        isPlayerLoading = false
                        playerErrorMessage = null
                        serverStatuses[selectedServerIndex] = ServerAvailability.READY
                        if (serverNotice?.contains("Trying") == true) {
                            serverNotice = "Native HD active on ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].label}"
                        }
                    },
                    onBuffering = { buffering ->
                        isPlayerLoading = buffering
                    },
                    onFallbackToEmbed = { reason ->
                        Log.w("WatchScreen", "Native ExoPlayer fallback to embed: $reason")
                        disableNativeForCurrentAttempt = true
                        resolvedStream = null
                        isPlayerLoading = true
                        playerErrorMessage = null
                    },
                    onToggleFullscreen = {
                        if (activeFullscreen) exitFullscreen() else enterFullscreen()
                    },
                    onNextServer = {
                        val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
                        selectedServerIndex = nextIdx
                        playerErrorMessage = null
                    },
                    onRetry = {
                        serverStatuses[selectedServerIndex] = ServerAvailability.CHECKING
                        playerErrorMessage = null
                        reloadNonce++
                    },
                    modifier = slotModifier,
                )
            } else {
                EmbedPlayerContainer(
                    embedUrl = embedUrl,
                    isLowRam = isLowRam,
                    captureDirectStream = !disableNativeForCurrentAttempt,
                    isLoading = isPlayerLoading,
                    errorMessage = playerErrorMessage,
                    isFullscreen = activeFullscreen,
                    exitCustomFullscreenSignal = exitHtmlCustomSignal,
                    onStreamCaptured = { captured ->
                        if (!disableNativeForCurrentAttempt && resolvedStream == null) {
                            Log.i("WatchScreen", "Switching phone player to Native ExoPlayer: ${captured.url}")
                            resolvedStream = captured
                            isPlayerLoading = true
                            playerErrorMessage = null
                        }
                    },
                    onLoadingChange = { isPlayerLoading = it },
                    onErrorChange = { err ->
                        if (err != null) handleServerUnavailable(err) else playerErrorMessage = null
                    },
                    onServerStatusDetected = { status, reason ->
                        when (status) {
                            ServerAvailability.READY -> {
                                serverStatuses[selectedServerIndex] = ServerAvailability.READY
                                if (serverNotice?.contains("Trying") == true) {
                                    serverNotice = "Source ready on ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].label}"
                                }
                            }
                            ServerAvailability.NOT_FOUND -> handleServerUnavailable(reason)
                            else -> {}
                        }
                    },
                    onHtmlCustomFullscreenChanged = { active ->
                        isHtmlCustomFullscreen = active
                        if (active) {
                            suppressAutoLandscape = false
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else if (!isFullscreenRequested) {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    },
                    onToggleFullscreen = {
                        if (activeFullscreen) exitFullscreen() else enterFullscreen()
                    },
                    onNextServer = {
                        val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
                        selectedServerIndex = nextIdx
                        playerErrorMessage = null
                    },
                    onRetry = {
                        serverStatuses[selectedServerIndex] = ServerAvailability.CHECKING
                        playerErrorMessage = null
                        reloadNonce++
                    },
                    modifier = slotModifier,
                )
            }
        }
    }

    if (activeFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack),
        ) {
            playerSlot(Modifier.fillMaxSize())
        }
    } else {
        Scaffold(
            containerColor = PitchBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PitchBlack)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("watch_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to catalog",
                            tint = PureWhite,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${media.type.label} • TMDB #${media.tmdbId} • ${media.qualityBadge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = YellowGold,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { audioBoostMode = audioBoostMode.next() },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = when (audioBoostMode) {
                                AudioBoostMode.BOOST -> YellowGold
                                AudioBoostMode.MAX -> CrimsonRed
                                AudioBoostMode.OFF -> SubtleBorder
                            },
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = DeepCharcoal,
                            contentColor = when (audioBoostMode) {
                                AudioBoostMode.BOOST -> YellowGold
                                AudioBoostMode.MAX -> CrimsonRed
                                AudioBoostMode.OFF -> MutedSilver
                            },
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("audio_boost_button"),
                    ) {
                        Icon(
                            imageVector = if (audioBoostMode == AudioBoostMode.OFF) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = "Audio boost ${audioBoostMode.shortLabel}",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = audioBoostMode.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = { onToggleWatchlist(media) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isInWatchlist) YellowGold else SubtleBorder,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = DeepCharcoal,
                            contentColor = if (isInWatchlist) YellowGold else PureWhite,
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("watch_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isInWatchlist) "Saved" else "Watchlist",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Responsive 16:9 Multi-Server Video Player
            playerSlot(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp)),
            )

            Spacer(Modifier.height(10.dp))

            // Compact Next-Server Bar outside the player (defaulting to Server 1)
            val activeServer = DEFAULT_STREAMING_SERVERS[selectedServerIndex]
            val activeAvailability = serverStatuses[selectedServerIndex] ?: ServerAvailability.UNTESTED
            val activeDotColor = when (activeAvailability) {
                ServerAvailability.READY -> PlayerReadyGreen
                ServerAvailability.CHECKING -> YellowGold
                ServerAvailability.NOT_FOUND -> CrimsonRed
                ServerAvailability.UNTESTED -> MutedSilver.copy(alpha = 0.55f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(activeDotColor, CircleShape),
                    )
                    Text(
                        text = if (!serverNotice.isNullOrBlank()) {
                            serverNotice.orEmpty()
                        } else {
                            "${activeServer.label} • ${activeServer.qualityBadge}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!serverNotice.isNullOrBlank()) YellowGold else MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                OutlinedButton(
                    onClick = {
                        autoFailoverEnabled = true
                        val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
                        selectedServerIndex = nextIdx
                        serverStatuses[nextIdx] = ServerAvailability.CHECKING
                        playerErrorMessage = null
                        isPlayerLoading = true
                        serverNotice = "Switched to ${DEFAULT_STREAMING_SERVERS[nextIdx].label}"
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, SubtleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeepCharcoal,
                        contentColor = YellowGold,
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("next_server_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Next Server",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // TV Show Season & Episode Selector Dropdowns
            if (media.type == MediaType.TV && media.seasons.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SeasonEpisodeSelector(
                    seasons = media.seasons,
                    selectedSeason = selectedSeason,
                    selectedEpisode = selectedEpisode,
                    onSeasonSelected = { newSeason ->
                        selectedSeason = newSeason
                        selectedEpisode = 1
                        playerErrorMessage = null
                        isPlayerLoading = true
                        onSeasonSelectedForEpisodes(newSeason)
                    },
                    onEpisodeSelected = { newEpisode ->
                        selectedEpisode = newEpisode
                        playerErrorMessage = null
                        isPlayerLoading = true
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Synopsis & Metadata Card
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DeepCharcoal,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(YellowGold, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = PitchBlack,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = String.format("%.1f", media.rating),
                                style = MaterialTheme.typography.labelMedium,
                                color = PitchBlack,
                            )
                        }
                        Text(
                            text = "${media.releaseYear} • ${media.genre}",
                            style = MaterialTheme.typography.labelLarge,
                            color = YellowGold,
                        )
                    }

                    Text(
                        text = media.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite.copy(alpha = 0.9f),
                    )

                    Text(
                        text = "Active source: ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].label} • ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].qualityBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isLowRam) {
                SponsoredBannerSlot(
                    format = AdsterraBannerFormat.MREC_300X250,
                    testTag = "watch_synopsis_mrec_slot",
                )
            }

            Spacer(Modifier.height(10.dp))

            MediaCarousel(
                title = "More Like This",
                items = relatedMedia,
                watchlistIds = watchlistIds,
                onMediaClick = onSelectRelated,
                onToggleWatchlist = onToggleWatchlist,
            )

            Spacer(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(24.dp),
            )
        }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PhoneExoPlayerWithHud(
    stream: ResolvedPhoneStream,
    mediaTitle: String,
    serverLabel: String,
    isLowRam: Boolean,
    isFullscreen: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    initialPositionMs: Long = 0L,
    onProgressChanged: (Long, Long) -> Unit = { _, _ -> },
    onReady: () -> Unit,
    onBuffering: (Boolean) -> Unit,
    onFallbackToEmbed: (String) -> Unit,
    onToggleFullscreen: () -> Unit,
    onNextServer: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var fillScreenAspect by remember { mutableStateOf(false) }
    var didSeekInitial by remember(stream.url, initialPositionMs) { mutableStateOf(false) }

    val exoPlayer = remember(stream.url, isLowRam) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (isLowRam) 10_000 else 15_000,
                if (isLowRam) 25_000 else 35_000,
                2_000,
                4_000,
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
            .setUserAgent(stream.userAgent.ifBlank { PHONE_STREAM_USER_AGENT })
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
        var tickCount = 0
        while (true) {
            isPlaying = exoPlayer.isPlaying
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            positionMs = pos
            durationMs = dur
            if (!isScrubbing && dur > 0L) {
                scrubFraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            tickCount++
            if (exoPlayer.isPlaying && pos > 0L && tickCount % 25 == 0) {
                onProgressChanged(pos, dur)
            }
            delay(400L)
        }
    }

    LaunchedEffect(showControls, interactionNonce, isPlaying, isLoading) {
        if (showControls && isPlaying && !isLoading && !isScrubbing) {
            delay(4500L)
            showControls = false
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> onBuffering(true)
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
                        showControls = true
                        onProgressChanged(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
                    }
                    else -> {}
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onFallbackToEmbed(error.errorCodeName)
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    if (pos > 0L) onProgressChanged(pos, dur)
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> if (exoPlayer.playWhenReady) exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0L) onProgressChanged(pos, dur)
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .background(PitchBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                showControls = !showControls
                interactionNonce++
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    keepScreenOn = true
                    resizeMode = if (fillScreenAspect) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                val targetResize = if (fillScreenAspect) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                if (view.resizeMode != targetResize) {
                    view.resizeMode = targetResize
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isLoading && errorMessage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchBlack.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(color = CrimsonRed)
                    Text(
                        text = "Buffering hardware HD stream…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(PitchBlack.copy(alpha = 0.88f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(PlayerReadyGreen, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "NATIVE HD",
                                style = MaterialTheme.typography.labelSmall,
                                color = PitchBlack,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (isFullscreen) {
                            Text(
                                text = mediaTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = serverLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            onClick = { onFallbackToEmbed("User switched to embed player") },
                            shape = RoundedCornerShape(8.dp),
                            color = DeepCharcoal.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SubtleBorder),
                        ) {
                            Text(
                                text = "Embed Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = YellowGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }

                        if (isFullscreen) {
                            IconButton(
                                onClick = {
                                    fillScreenAspect = !fillScreenAspect
                                    interactionNonce++
                                },
                                modifier = Modifier
                                    .background(PitchBlack.copy(alpha = 0.65f), CircleShape)
                                    .size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AspectRatio,
                                    contentDescription = if (fillScreenAspect) "Fit video" else "Fill wide screen",
                                    tint = if (fillScreenAspect) YellowGold else PureWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                onToggleFullscreen()
                                interactionNonce++
                            },
                            modifier = Modifier
                                .background(PitchBlack.copy(alpha = 0.7f), CircleShape)
                                .minimumInteractiveComponentSize()
                                .testTag("player_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                tint = PureWhite,
                            )
                        }
                    }
                }

                // Center playback controls (-15s / Play-Pause / +15s)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 15_000L).coerceAtLeast(0L))
                            interactionNonce++
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(PitchBlack.copy(alpha = 0.72f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind 15 seconds",
                            tint = PureWhite,
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            interactionNonce++
                        },
                        modifier = Modifier
                            .size(60.dp)
                            .background(CrimsonRed.copy(alpha = 0.92f), CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = PureWhite,
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition + 15_000L).coerceAtLeast(0L))
                            interactionNonce++
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(PitchBlack.copy(alpha = 0.72f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward 15 seconds",
                            tint = PureWhite,
                        )
                    }
                }

                // Bottom seek scrubber & duration bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, PitchBlack.copy(alpha = 0.92f)),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Slider(
                        value = scrubFraction.coerceIn(0f, 1f),
                        onValueChange = { fraction ->
                            isScrubbing = true
                            scrubFraction = fraction
                            interactionNonce++
                        },
                        onValueChangeFinished = {
                            if (durationMs > 0L) {
                                exoPlayer.seekTo((scrubFraction * durationMs).toLong().coerceIn(0L, durationMs))
                            }
                            isScrubbing = false
                            interactionNonce++
                        },
                        enabled = durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = CrimsonRed,
                            activeTrackColor = CrimsonRed,
                            inactiveTrackColor = PureWhite.copy(alpha = 0.3f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val displayPos = if (isScrubbing && durationMs > 0L) {
                            (scrubFraction * durationMs).toLong()
                        } else {
                            positionMs
                        }
                        Text(
                            text = "${formatPhoneTimeMs(displayPos)} / ${formatPhoneTimeMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                        )
                        Text(
                            text = if (isFullscreen) "Auto-Landscape Active" else "Rotate for Wide Fullscreen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver,
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchBlack.copy(alpha = 0.92f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = "Stream Unreachable ($errorMessage)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNextServer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text("Try Next Server", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbedPlayerContainer(
    embedUrl: String,
    isLowRam: Boolean,
    captureDirectStream: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    isFullscreen: Boolean,
    exitCustomFullscreenSignal: Int,
    onStreamCaptured: (ResolvedPhoneStream) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    onServerStatusDetected: (ServerAvailability, String?) -> Unit,
    onHtmlCustomFullscreenChanged: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onNextServer: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val allowedHost = remember(embedUrl) {
        Uri.parse(embedUrl).host?.lowercase().orEmpty()
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageFinished by remember(embedUrl) { mutableStateOf(false) }
    var hasRevealedPlayer by remember(embedUrl) { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    LaunchedEffect(embedUrl, isLoading) {
        if (isLoading && !hasRevealedPlayer) {
            delay(4500L)
            hasRevealedPlayer = true
            onLoadingChange(false)
        }
    }

    LaunchedEffect(exitCustomFullscreenSignal) {
        if (exitCustomFullscreenSignal > 0 && customFullscreenView != null) {
            runCatching { customFullscreenCallback?.onCustomViewHidden() }
            customFullscreenView = null
            customFullscreenCallback = null
            onHtmlCustomFullscreenChanged(false)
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

    LaunchedEffect(embedUrl, pageFinished) {
        if (!pageFinished) return@LaunchedEffect
        val probeDelays = listOf(2200L, 3000L, 3500L)
        for (waitMs in probeDelays) {
            delay(waitMs)
            val view = webViewRef ?: break
            if (!view.isAttachedToWindow) break
            var decided = false
            runCatching {
                view.evaluateJavascript(SOURCE_AVAILABILITY_PROBE_JS) { rawResult ->
                    val result = rawResult?.trim('"').orEmpty()
                    when {
                        result == "READY" -> {
                            onServerStatusDetected(ServerAvailability.READY, null)
                            decided = true
                        }
                        result.startsWith("NOT_FOUND:") -> {
                            val detail = result.removePrefix("NOT_FOUND:")
                            onServerStatusDetected(ServerAvailability.NOT_FOUND, detail)
                            decided = true
                        }
                    }
                }
            }
            delay(350L)
            if (decided) break
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { customFullscreenCallback?.onCustomViewHidden() }
            customFullscreenView = null
            customFullscreenCallback = null
            onHtmlCustomFullscreenChanged(false)
            webViewRef = null
        }
    }

    Box(
        modifier = modifier.background(PitchBlack),
    ) {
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
                            WebViewCompat.addDocumentStartJavaScript(
                                webView,
                                PLAYER_DRM_SHIM_JS,
                                setOf("*"),
                            )
                        }
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = false
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = if (isLowRam) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowContentAccess = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = userAgentString?.replace("; wv", "") ?: PHONE_STREAM_USER_AGENT
                        setSupportMultipleWindows(true)
                        javaScriptCanOpenWindowsAutomatically = false
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?,
                        ): Boolean {
                            return false
                        }

                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (newProgress >= 65 && !hasRevealedPlayer) {
                                hasRevealedPlayer = true
                                onLoadingChange(false)
                            }
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (view == null) {
                                callback?.onCustomViewHidden()
                                return
                            }
                            hasRevealedPlayer = true
                            onLoadingChange(false)
                            customFullscreenCallback = callback
                            customFullscreenView = view
                            onHtmlCustomFullscreenChanged(true)
                        }

                        override fun onHideCustomView() {
                            runCatching { customFullscreenCallback?.onCustomViewHidden() }
                            customFullscreenView = null
                            customFullscreenCallback = null
                            onHtmlCustomFullscreenChanged(false)
                        }

                        override fun onPermissionRequest(request: PermissionRequest?) {
                            request?.deny()
                        }

                        override fun onJsAlert(
                            view: WebView?,
                            url: String?,
                            message: String?,
                            result: JsResult?,
                        ): Boolean {
                            result?.cancel()
                            return true
                        }

                        override fun onJsConfirm(
                            view: WebView?,
                            url: String?,
                            message: String?,
                            result: JsResult?,
                        ): Boolean {
                            result?.cancel()
                            return true
                        }

                        override fun onJsPrompt(
                            view: WebView?,
                            url: String?,
                            message: String?,
                            defaultValue: String?,
                            result: android.webkit.JsPromptResult?,
                        ): Boolean {
                            result?.cancel()
                            return true
                        }

                        override fun onJsBeforeUnload(
                            view: WebView?,
                            url: String?,
                            message: String?,
                            result: JsResult?,
                        ): Boolean {
                            result?.cancel()
                            return true
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            pageFinished = false
                            if (!hasRevealedPlayer) {
                                onLoadingChange(true)
                            }
                        }

                        override fun onPageCommitVisible(view: WebView?, url: String?) {
                            hasRevealedPlayer = true
                            onLoadingChange(false)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageFinished = true
                            hasRevealedPlayer = true
                            onLoadingChange(false)
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): WebResourceResponse? {
                            val url = request?.url?.toString().orEmpty()
                            val host = request?.url?.host?.lowercase().orEmpty()
                            if (host.endsWith(".local") || isKnownAdHost(host)) {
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
                                val ua = request?.requestHeaders?.get("User-Agent") ?: PHONE_STREAM_USER_AGENT
                                view?.post {
                                    onStreamCaptured(
                                        ResolvedPhoneStream(
                                            url = url,
                                            referer = ref,
                                            userAgent = ua,
                                        ),
                                    )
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
                            if (scheme != "http" && scheme != "https") {
                                return true
                            }
                            val targetHost = uri.host?.lowercase().orEmpty()
                            if (targetHost.isEmpty() || isKnownAdHost(targetHost) || targetHost.endsWith(".local")) {
                                return true
                            }
                            if (request.isForMainFrame && request.hasGesture()) {
                                val sameOrSecurity = isSameHostFamily(allowedHost, targetHost) ||
                                    isTrustedEmbedHost(targetHost)
                                if (!sameOrSecurity) {
                                    return true
                                }
                            }
                            return false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                val code = error?.errorCode ?: 0
                                if (code != ERROR_UNSUPPORTED_SCHEME) {
                                    onLoadingChange(false)
                                    onErrorChange(
                                        error?.description?.toString()?.takeIf { it.isNotBlank() }
                                            ?: "Stream server unavailable",
                                    )
                                }
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?,
                        ) {
                            val status = errorResponse?.statusCode ?: 200
                            if (request?.isForMainFrame == true && (status == 404 || status >= 500)) {
                                onLoadingChange(false)
                                onErrorChange("Server returned HTTP $status")
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?,
                        ): Boolean {
                            Log.w(
                                "EmbedPlayer",
                                "WebView renderer gone (didCrash=${detail?.didCrash()})",
                            )
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                            safelyDestroyPlayerWebView(view)
                            pageFinished = false
                            onLoadingChange(false)
                            onErrorChange("Stream player renderer restarted")
                            return true
                        }
                    }

                    loadUrl(embedUrl)
                    webViewRef = this
                }
            },
            onRelease = { releasedView ->
                if (webViewRef === releasedView) {
                    webViewRef = null
                }
                safelyDestroyPlayerWebView(releasedView, clearCache = isLowRam)
            },
            modifier = Modifier.fillMaxSize(),
        )

        val videoCustomView = customFullscreenView
        if (videoCustomView != null) {
            key(videoCustomView) {
                AndroidView(
                    factory = { ctx ->
                        android.widget.FrameLayout(ctx).apply {
                            (videoCustomView.parent as? ViewGroup)?.removeView(videoCustomView)
                            addView(
                                videoCustomView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    onRelease = { holder ->
                        holder.removeAllViews()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PitchBlack),
                )
            }
        }

        // Fullscreen Toggle Button (top-right)
        IconButton(
            onClick = onToggleFullscreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(PitchBlack.copy(alpha = 0.7f), CircleShape)
                .minimumInteractiveComponentSize()
                .testTag("player_fullscreen_button"),
        ) {
            Icon(
                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                tint = PureWhite,
            )
        }

        if (isLoading && !hasRevealedPlayer && errorMessage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchBlack.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(color = CrimsonRed)
                    Text(
                        text = "Connecting to stream server…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                    )
                }
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchBlack.copy(alpha = 0.92f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = "Embed Server Unreachable ($errorMessage)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNextServer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text("Try Next Server", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private fun safelyDestroyPlayerWebView(webView: WebView?, clearCache: Boolean = false) {
    if (webView == null) return
    runCatching {
        webView.stopLoading()
        webView.onPause()
        if (clearCache) {
            webView.clearCache(true)
        }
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

private fun formatPhoneTimeMs(ms: Long): String {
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

private const val PHONE_STREAM_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private val PLAYER_DRM_SHIM_JS = """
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeasonEpisodeSelector(
    seasons: List<SeasonInfo>,
    selectedSeason: Int,
    selectedEpisode: Int,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeSeasonInfo = seasons.firstOrNull { it.seasonNumber == selectedSeason } ?: seasons.first()
    val episodeCount = activeSeasonInfo.episodeCount.coerceAtLeast(1)
    var seasonDropdownExpanded by remember { mutableStateOf(false) }
    var episodeDropdownExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Season & Episode",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = seasonDropdownExpanded,
                    onExpandedChange = { seasonDropdownExpanded = it },
                    modifier = Modifier.weight(0.44f),
                ) {
                    OutlinedTextField(
                        value = "Season $selectedSeason",
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = seasonDropdownExpanded)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ElevatedCharcoal,
                            unfocusedContainerColor = ElevatedCharcoal,
                            focusedBorderColor = CrimsonRed,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedTrailingIconColor = YellowGold,
                            unfocusedTrailingIconColor = MutedSilver,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("season_selector"),
                    )

                    ExposedDropdownMenu(
                        expanded = seasonDropdownExpanded,
                        onDismissRequest = { seasonDropdownExpanded = false },
                        modifier = Modifier.background(ElevatedCharcoal),
                    ) {
                        seasons.forEach { season ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Season ${season.seasonNumber} (${season.episodeCount} eps)",
                                        color = if (season.seasonNumber == selectedSeason) YellowGold else PureWhite,
                                    )
                                },
                                onClick = {
                                    seasonDropdownExpanded = false
                                    onSeasonSelected(season.seasonNumber)
                                },
                            )
                        }
                    }
                }

                val activeEpisodeTitle = activeSeasonInfo.episodeTitles
                    .getOrNull(selectedEpisode - 1)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "Ep $selectedEpisode: $it" }
                    ?: "Episode $selectedEpisode"

                ExposedDropdownMenuBox(
                    expanded = episodeDropdownExpanded,
                    onExpandedChange = { episodeDropdownExpanded = it },
                    modifier = Modifier.weight(0.56f),
                ) {
                    OutlinedTextField(
                        value = activeEpisodeTitle,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = episodeDropdownExpanded)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ElevatedCharcoal,
                            unfocusedContainerColor = ElevatedCharcoal,
                            focusedBorderColor = CrimsonRed,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedTrailingIconColor = YellowGold,
                            unfocusedTrailingIconColor = MutedSilver,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("episode_selector"),
                    )

                    ExposedDropdownMenu(
                        expanded = episodeDropdownExpanded,
                        onDismissRequest = { episodeDropdownExpanded = false },
                        modifier = Modifier.background(ElevatedCharcoal),
                    ) {
                        for (ep in 1..episodeCount) {
                            val title = activeSeasonInfo.episodeTitles.getOrNull(ep - 1)?.takeIf { it.isNotBlank() }
                            val label = if (title != null) "Ep $ep: $title" else "Episode $ep"
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (ep == selectedEpisode) YellowGold else PureWhite,
                                    )
                                },
                                onClick = {
                                    episodeDropdownExpanded = false
                                    onEpisodeSelected(ep)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val AD_HOST_MARKERS = listOf(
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

private val TRUSTED_EMBED_HOSTS = listOf(
    "vidlink.pro",
    "vidsrc.sh",
    "vidsrc.xyz",
    "vidsrc.in",
    "vidsrc.pm",
    "vidsrc.net",
    "vidsrc.me",
    "multiembed.mov",
    "streamingnow.mov",
    "cloudflare.com",
)

private fun isKnownAdHost(host: String): Boolean {
    if (host.isBlank()) return false
    return AD_HOST_MARKERS.any { marker ->
        host == marker || host.endsWith(".$marker")
    }
}

private fun isSameHostFamily(allowedHost: String, targetHost: String): Boolean {
    if (allowedHost.isBlank() || targetHost.isBlank()) return false
    val cleanAllowed = allowedHost.removePrefix("www.")
    val cleanTarget = targetHost.removePrefix("www.")
    return cleanTarget == cleanAllowed ||
        cleanTarget.endsWith(".$cleanAllowed") ||
        cleanAllowed.endsWith(".$cleanTarget")
}

private fun isTrustedEmbedHost(host: String): Boolean {
    if (host.isBlank()) return false
    val clean = host.removePrefix("www.")
    return TRUSTED_EMBED_HOSTS.any { trusted ->
        clean == trusted || clean.endsWith(".$trusted")
    }
}

private val SOURCE_AVAILABILITY_PROBE_JS = """
    (function() {
      try {
        var videos = document.querySelectorAll('video');
        for (var i = 0; i < videos.length; i++) {
          if (videos[i].readyState >= 1 || (videos[i].currentSrc && videos[i].currentSrc.length > 0) || (videos[i].src && videos[i].src.length > 0)) {
            return 'READY';
          }
        }
        var text = (document.body ? document.body.innerText : '').toLowerCase();
        if (text.indexOf('verify you are human') !== -1 || text.indexOf('checking your browser') !== -1 || text.indexOf('security check') !== -1) {
          return 'VERIFYING';
        }
        var notFoundPhrases = [
          'media not found',
          'video not found',
          'movie not found',
          'show not found',
          'episode not found',
          'file not found',
          'no sources found',
          'no source found',
          'sorry, we couldn\'t find',
          'content is unavailable',
          'this media is unavailable',
          'this video is unavailable',
          '404 not found'
        ];
        for (var j = 0; j < notFoundPhrases.length; j++) {
          if (text.indexOf(notFoundPhrases[j]) !== -1) {
            return 'NOT_FOUND:' + notFoundPhrases[j];
          }
        }
        var iframes = document.querySelectorAll('iframe');
        if (iframes.length > 0 && text.length < 150) {
          return 'READY';
        }
        return 'PENDING';
      } catch (e) {
        return 'PENDING';
      }
    })();
""".trimIndent()
