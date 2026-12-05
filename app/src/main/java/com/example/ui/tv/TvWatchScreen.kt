package com.example.ui.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.model.DEFAULT_STREAMING_SERVERS
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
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

private enum class TvAudioBoostMode(val gainMb: Int, val shortLabel: String) {
    BOOST(1200, "+12dB"),
    MAX(2000, "+20dB"),
    OFF(0, "0dB"),
    ;

    fun next(): TvAudioBoostMode = when (this) {
        BOOST -> MAX
        MAX -> OFF
        OFF -> BOOST
    }
}

private enum class TvServerAvailability {
    UNTESTED,
    CHECKING,
    READY,
    NOT_FOUND,
}

@Composable
fun TvWatchScreen(
    media: MediaItem,
    relatedMedia: List<MediaItem>,
    watchlistIds: Set<String>,
    onBack: () -> Unit,
    onSelectRelated: (MediaItem) -> Unit,
    onSeasonSelectedForEpisodes: (Int) -> Unit = {},
    onToggleWatchlist: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var selectedServerIndex by remember(media.id) { mutableIntStateOf(0) }
    var selectedSeason by remember(media.id) {
        mutableIntStateOf(media.seasons.firstOrNull()?.seasonNumber ?: 1)
    }
    var selectedEpisode by remember(media.id) { mutableIntStateOf(1) }
    var audioBoostMode by remember { mutableStateOf(TvAudioBoostMode.BOOST) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isPlayerLoading by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode) {
        mutableStateOf(true)
    }
    var playerErrorMessage by remember(media.id, selectedServerIndex, selectedSeason, selectedEpisode) {
        mutableStateOf<String?>(null)
    }
    var isFullscreen by remember { mutableStateOf(false) }
    var showEpisodeDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (showEpisodeDialog) {
            showEpisodeDialog = false
        } else if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Keep TV screen awake during playback
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val serverStatuses = remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateMapOf<Int, TvServerAvailability>()
    }
    var autoFailoverEnabled by remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateOf(true)
    }
    var serverNotice by remember(media.id, selectedSeason, selectedEpisode) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(media.id, selectedServerIndex, selectedSeason, selectedEpisode) {
        if (serverStatuses[selectedServerIndex] != TvServerAvailability.READY) {
            serverStatuses[selectedServerIndex] = TvServerAvailability.CHECKING
        }
    }

    val handleServerUnavailable: (String?) -> Unit = { reason ->
        val failedIndex = selectedServerIndex
        val failedLabel = DEFAULT_STREAMING_SERVERS[failedIndex].label
        serverStatuses[failedIndex] = TvServerAvailability.NOT_FOUND
        val nextAvailable = DEFAULT_STREAMING_SERVERS.indices
            .map { (failedIndex + 1 + it) % DEFAULT_STREAMING_SERVERS.size }
            .firstOrNull { idx -> serverStatuses[idx] != TvServerAvailability.NOT_FOUND }

        if (autoFailoverEnabled && nextAvailable != null && nextAvailable != failedIndex) {
            val nextLabel = DEFAULT_STREAMING_SERVERS[nextAvailable].label
            serverNotice = "$failedLabel unavailable • Trying $nextLabel…"
            selectedServerIndex = nextAvailable
            playerErrorMessage = null
            isPlayerLoading = true
        } else if (nextAvailable == null) {
            autoFailoverEnabled = false
            val count = DEFAULT_STREAMING_SERVERS.size
            serverNotice = "Not found on any of the $count servers"
            playerErrorMessage = reason ?: "Media not found on available servers"
        } else {
            serverNotice = "$failedLabel returned ${reason ?: "no stream"}"
            playerErrorMessage = reason ?: "Media not found on $failedLabel"
        }
    }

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
                .also { runCatching { audioManager.requestAudioFocus(it) } }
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

    val isInWatchlist = watchlistIds.contains(media.id)

    Scaffold(
        containerColor = PitchBlack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .padding(innerPadding)
                .then(if (isFullscreen) Modifier else Modifier.verticalScroll(rememberScrollState())),
        ) {
            if (!isFullscreen) {
                // Top TV Control Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        TvControlButton(
                            onClick = onBack,
                            testTag = "tv_watch_back",
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Back", style = MaterialTheme.typography.labelLarge)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${media.type.label} • ${media.releaseYear} • ${media.qualityBadge}",
                                style = MaterialTheme.typography.labelMedium,
                                color = YellowGold,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (media.type == MediaType.TV && media.seasons.isNotEmpty()) {
                            TvControlButton(
                                onClick = { showEpisodeDialog = true },
                                accentGold = true,
                                testTag = "tv_episodes_button",
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LiveTv,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "S$selectedSeason • Ep $selectedEpisode",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        TvControlButton(
                            onClick = {
                                autoFailoverEnabled = true
                                val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
                                selectedServerIndex = nextIdx
                                serverStatuses[nextIdx] = TvServerAvailability.CHECKING
                                playerErrorMessage = null
                                isPlayerLoading = true
                                serverNotice = "Switched to ${DEFAULT_STREAMING_SERVERS[nextIdx].label}"
                            },
                            accentGold = true,
                            testTag = "tv_next_server",
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = DEFAULT_STREAMING_SERVERS[selectedServerIndex].label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        TvControlButton(
                            onClick = { audioBoostMode = audioBoostMode.next() },
                            accentGold = audioBoostMode != TvAudioBoostMode.OFF,
                            testTag = "tv_audio_boost",
                        ) {
                            Icon(
                                imageVector = if (audioBoostMode == TvAudioBoostMode.OFF) {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(audioBoostMode.shortLabel, style = MaterialTheme.typography.labelLarge)
                        }

                        TvControlButton(
                            onClick = { onToggleWatchlist(media) },
                            accentGold = isInWatchlist,
                            testTag = "tv_watchlist_toggle",
                        ) {
                            Icon(
                                imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isInWatchlist) "Saved" else "Watchlist", style = MaterialTheme.typography.labelLarge)
                        }

                        TvControlButton(
                            onClick = { isFullscreen = true },
                            accentCrimson = true,
                            testTag = "tv_fullscreen_button",
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Fullscreen", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Single persistent WebView player (never destroyed or recreated when toggling Fullscreen!)
            key(selectedServerIndex, media.tmdbId, selectedSeason, selectedEpisode, reloadNonce) {
                val playerModifier = if (isFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .heightIn(max = 420.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, SubtleBorder, RoundedCornerShape(16.dp))
                }

                TvEmbedPlayerContainer(
                    embedUrl = embedUrl,
                    isLoading = isPlayerLoading,
                    errorMessage = playerErrorMessage,
                    isFullscreen = isFullscreen,
                    onLoadingChange = { isPlayerLoading = it },
                    onErrorChange = { err ->
                        if (err != null) handleServerUnavailable(err) else playerErrorMessage = null
                    },
                    onServerStatusDetected = { status, reason ->
                        when (status) {
                            TvServerAvailability.READY -> {
                                serverStatuses[selectedServerIndex] = TvServerAvailability.READY
                                if (serverNotice?.contains("Trying") == true) {
                                    serverNotice = "Source ready on ${DEFAULT_STREAMING_SERVERS[selectedServerIndex].label}"
                                }
                            }
                            TvServerAvailability.NOT_FOUND -> handleServerUnavailable(reason)
                            else -> {}
                        }
                    },
                    onToggleFullscreen = { isFullscreen = !isFullscreen },
                    onNextServer = {
                        val nextIdx = (selectedServerIndex + 1) % DEFAULT_STREAMING_SERVERS.size
                        selectedServerIndex = nextIdx
                        playerErrorMessage = null
                    },
                    onRetry = {
                        serverStatuses[selectedServerIndex] = TvServerAvailability.CHECKING
                        playerErrorMessage = null
                        reloadNonce++
                    },
                    modifier = playerModifier,
                )
            }

            if (!isFullscreen) {
                Spacer(Modifier.height(12.dp))

                // Compact Status & Server Quick-Switch Strip
                val activeServer = DEFAULT_STREAMING_SERVERS[selectedServerIndex]
                val activeAvailability = serverStatuses[selectedServerIndex] ?: TvServerAvailability.UNTESTED
                val dotColor = when (activeAvailability) {
                    TvServerAvailability.READY -> PlayerReadyGreen
                    TvServerAvailability.CHECKING -> YellowGold
                    TvServerAvailability.NOT_FOUND -> CrimsonRed
                    TvServerAvailability.UNTESTED -> MutedSilver.copy(alpha = 0.55f)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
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
                                .size(8.dp)
                                .background(dotColor, CircleShape),
                        )
                        Text(
                            text = serverNotice ?: "${activeServer.label} • ${activeServer.qualityBadge} • Single-Renderer TV Safe Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (serverNotice != null) YellowGold else MutedSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DEFAULT_STREAMING_SERVERS.forEachIndexed { idx, srv ->
                            val selected = idx == selectedServerIndex
                            TvControlButton(
                                onClick = {
                                    autoFailoverEnabled = true
                                    selectedServerIndex = idx
                                    serverStatuses[idx] = TvServerAvailability.CHECKING
                                    playerErrorMessage = null
                                    isPlayerLoading = true
                                    serverNotice = "Switched to ${srv.label}"
                                },
                                accentCrimson = selected,
                                testTag = "tv_server_chip_${idx + 1}",
                            ) {
                                Text("${srv.label} (${srv.qualityBadge})", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        TvControlButton(
                            onClick = {
                                serverStatuses[selectedServerIndex] = TvServerAvailability.CHECKING
                                playerErrorMessage = null
                                reloadNonce++
                            },
                            testTag = "tv_reload_player",
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload player",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Synopsis Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                    fontWeight = FontWeight.Bold,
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite.copy(alpha = 0.9f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                TvMediaCarousel(
                    title = "More Like This",
                    items = relatedMedia,
                    onMediaClick = onSelectRelated,
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showEpisodeDialog && media.type == MediaType.TV && media.seasons.isNotEmpty()) {
        TvSeasonEpisodeDialog(
            seasons = media.seasons,
            selectedSeason = selectedSeason,
            selectedEpisode = selectedEpisode,
            onSelectSeason = { newSeason ->
                selectedSeason = newSeason
                selectedEpisode = 1
                playerErrorMessage = null
                isPlayerLoading = true
                onSeasonSelectedForEpisodes(newSeason)
            },
            onSelectEpisode = { ep ->
                selectedEpisode = ep
                playerErrorMessage = null
                isPlayerLoading = true
                showEpisodeDialog = false
            },
            onDismiss = { showEpisodeDialog = false },
        )
    }
}

@Composable
private fun TvControlButton(
    onClick: () -> Unit,
    testTag: String,
    accentGold: Boolean = false,
    accentCrimson: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val bg = when {
        focused -> CrimsonRed
        accentCrimson -> CrimsonRed
        else -> DeepCharcoal
    }
    val fg = when {
        focused || accentCrimson -> PureWhite
        accentGold -> YellowGold
        else -> PureWhite
    }
    val borderColor = when {
        focused -> YellowGold
        accentGold -> YellowGold.copy(alpha = 0.7f)
        accentCrimson -> CrimsonRed
        else -> SubtleBorder
    }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        contentColor = fg,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .height(44.dp)
            .scale(if (focused) 1.05f else 1f)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

@Composable
private fun TvSeasonEpisodeDialog(
    seasons: List<SeasonInfo>,
    selectedSeason: Int,
    selectedEpisode: Int,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeSeason = seasons.firstOrNull { it.seasonNumber == selectedSeason } ?: seasons.first()
    val episodeCount = activeSeason.episodeCount.coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DeepCharcoal,
            border = BorderStroke(1.5.dp, YellowGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .heightIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Select Season & Episode",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    TvControlButton(onClick = onDismiss, testTag = "tv_close_episodes") {
                        Text("Close", style = MaterialTheme.typography.labelLarge)
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(seasons, key = { it.seasonNumber }) { season ->
                        TvControlButton(
                            onClick = { onSelectSeason(season.seasonNumber) },
                            accentCrimson = season.seasonNumber == selectedSeason,
                            testTag = "tv_season_${season.seasonNumber}",
                        ) {
                            Text("Season ${season.seasonNumber}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(episodeCount, key = { it + 1 }) { index ->
                        val ep = index + 1
                        val isCurrent = ep == selectedEpisode
                        val title = activeSeason.episodeTitles.getOrNull(index)?.takeIf { it.isNotBlank() }
                        val interaction = remember { MutableInteractionSource() }
                        val focused by interaction.collectIsFocusedAsState()

                        Surface(
                            onClick = { onSelectEpisode(ep) },
                            interactionSource = interaction,
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                focused -> CrimsonRed
                                isCurrent -> ElevatedCharcoal
                                else -> PitchBlack
                            },
                            border = BorderStroke(
                                width = if (focused) 2.dp else 1.dp,
                                color = when {
                                    focused -> YellowGold
                                    isCurrent -> YellowGold
                                    else -> SubtleBorder
                                },
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Ep $ep",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (focused || isCurrent) YellowGold else PureWhite,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (title != null) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TvEmbedPlayerContainer(
    embedUrl: String,
    isLoading: Boolean,
    errorMessage: String?,
    isFullscreen: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    onServerStatusDetected: (TvServerAvailability, String?) -> Unit,
    onToggleFullscreen: () -> Unit,
    onNextServer: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val allowedHost = remember(embedUrl) { Uri.parse(embedUrl).host?.lowercase().orEmpty() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageFinished by remember(embedUrl) { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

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
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(embedUrl, pageFinished) {
        if (!pageFinished) return@LaunchedEffect
        val probeDelays = listOf(2400L, 3200L, 3800L)
        for (waitMs in probeDelays) {
            delay(waitMs)
            val view = webViewRef ?: break
            if (!view.isAttachedToWindow) break
            var decided = false
            runCatching {
                view.evaluateJavascript(TV_SOURCE_PROBE_JS) { raw ->
                    val result = raw?.trim('"').orEmpty()
                    when {
                        result == "READY" -> {
                            onServerStatusDetected(TvServerAvailability.READY, null)
                            decided = true
                        }
                        result.startsWith("NOT_FOUND:") -> {
                            onServerStatusDetected(TvServerAvailability.NOT_FOUND, result.removePrefix("NOT_FOUND:"))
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
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .background(PitchBlack)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY) {
                        webViewRef?.evaluateJavascript(
                            "(function(){var v=document.querySelector('video');if(v){if(v.paused)v.play();else v.pause();}})();",
                            null,
                        )
                        return@onPreviewKeyEvent true
                    }
                }
                false
            },
    ) {
        if (customFullscreenView != null) {
            AndroidView(
                factory = { ctx ->
                    android.widget.FrameLayout(ctx).apply {
                        customFullscreenView?.let { videoView ->
                            (videoView.parent as? ViewGroup)?.removeView(videoView)
                            addView(
                                videoView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    }
                },
                onRelease = { holder -> holder.removeAllViews() },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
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
                        isFocusable = true
                        isFocusableInTouchMode = true

                        val webView = this
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webView, true)
                        }
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                            runCatching {
                                WebViewCompat.addDocumentStartJavaScript(
                                    webView,
                                    TV_DRM_SHIM_JS,
                                    setOf("*"),
                                )
                            }
                        }

                        // Memory-frugal settings tailored for 2 GB RAM Android TVs
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = false
                            mediaPlaybackRequiresUserGesture = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            allowContentAccess = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            setGeolocationEnabled(false)
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            userAgentString = userAgentString?.replace("; wv", "") ?: userAgentString
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                if (view == null) {
                                    callback?.onCustomViewHidden()
                                    return
                                }
                                customFullscreenCallback = callback
                                customFullscreenView = view
                            }

                            override fun onHideCustomView() {
                                runCatching { customFullscreenCallback?.onCustomViewHidden() }
                                customFullscreenView = null
                                customFullscreenCallback = null
                            }

                            override fun onPermissionRequest(request: PermissionRequest?) {
                                request?.deny()
                            }

                            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.cancel()
                                return true
                            }

                            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.cancel()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                pageFinished = false
                                onLoadingChange(true)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                pageFinished = true
                                onLoadingChange(false)
                            }

                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): WebResourceResponse? {
                                val host = request?.url?.host?.lowercase().orEmpty()
                                if (host.endsWith(".local") || isBlockedTvAdHost(host)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        204,
                                        "No Content",
                                        emptyMap(),
                                        ByteArrayInputStream(ByteArray(0)),
                                    )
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
                                if (targetHost.isEmpty() || isBlockedTvAdHost(targetHost) || targetHost.endsWith(".local")) {
                                    return true
                                }
                                if (request.isForMainFrame && request.hasGesture()) {
                                    if (!isAllowedTvHost(allowedHost, targetHost)) {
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
                                if (request?.isForMainFrame == true && error?.errorCode != ERROR_UNSUPPORTED_SCHEME) {
                                    onLoadingChange(false)
                                    onErrorChange(
                                        error?.description?.toString()?.takeIf { it.isNotBlank() }
                                            ?: "Stream server unavailable",
                                    )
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
                                Log.w("TvEmbedPlayer", "Renderer gone (didCrash=${detail?.didCrash()})")
                                if (webViewRef === view) {
                                    webViewRef = null
                                }
                                safelyDestroyTvWebView(view)
                                pageFinished = false
                                onLoadingChange(false)
                                onErrorChange("Player recovered from low-memory reset")
                                return true
                            }
                        }

                        loadUrl(embedUrl)
                        webViewRef = this
                    }
                },
                onRelease = { released ->
                    if (webViewRef === released) {
                        webViewRef = null
                    }
                    safelyDestroyTvWebView(released)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isFullscreen) {
            val fsInteraction = remember { MutableInteractionSource() }
            val fsFocused by fsInteraction.collectIsFocusedAsState()
            Surface(
                onClick = onToggleFullscreen,
                interactionSource = fsInteraction,
                shape = CircleShape,
                color = if (fsFocused) CrimsonRed else PitchBlack.copy(alpha = 0.72f),
                border = BorderStroke(
                    width = if (fsFocused) 2.dp else 1.dp,
                    color = if (fsFocused) YellowGold else SubtleBorder,
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = "Exit fullscreen",
                        tint = PureWhite,
                    )
                }
            }
        }

        if (isLoading && errorMessage == null) {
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
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Embed Server Unreachable ($errorMessage)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onNextServer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Try Next Server", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            border = BorderStroke(1.dp, YellowGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = YellowGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private fun safelyDestroyTvWebView(webView: WebView?) {
    if (webView == null) return
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.clearHistory()
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    }
}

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

private val TV_AD_HOST_MARKERS = listOf(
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
    "vidsrc.me",
    "multiembed.mov",
    "streamingnow.mov",
    "cloudflare.com",
)

private fun isBlockedTvAdHost(host: String): Boolean =
    host.isNotBlank() && TV_AD_HOST_MARKERS.any { m -> host == m || host.endsWith(".$m") }

private fun isAllowedTvHost(allowedHost: String, targetHost: String): Boolean {
    val cleanAllowed = allowedHost.removePrefix("www.")
    val cleanTarget = targetHost.removePrefix("www.")
    val sameFamily = cleanAllowed.isNotBlank() && (
        cleanTarget == cleanAllowed ||
            cleanTarget.endsWith(".$cleanAllowed") ||
            cleanAllowed.endsWith(".$cleanTarget")
        )
    return sameFamily || TV_TRUSTED_HOSTS.any { t -> cleanTarget == t || cleanTarget.endsWith(".$t") }
}

private val TV_SOURCE_PROBE_JS = """
    (function() {
      try {
        var videos = document.querySelectorAll('video');
        for (var i = 0; i < videos.length; i++) {
          if (videos[i].readyState >= 1 || (videos[i].currentSrc && videos[i].currentSrc.length > 0) || (videos[i].src && videos[i].src.length > 0)) {
            return 'READY';
          }
        }
        var text = (document.body ? document.body.innerText : '').toLowerCase();
        var notFoundPhrases = [
          'media not found', 'video not found', 'movie not found', 'show not found',
          'episode not found', 'file not found', 'no sources found', 'no source found',
          'content is unavailable', 'this video is unavailable', '404 not found'
        ];
        for (var j = 0; j < notFoundPhrases.length; j++) {
          if (text.indexOf(notFoundPhrases[j]) !== -1) return 'NOT_FOUND:' + notFoundPhrases[j];
        }
        var iframes = document.querySelectorAll('iframe');
        if (iframes.length > 0 && text.length < 150) return 'READY';
        return 'PENDING';
      } catch (e) {
        return 'PENDING';
      }
    })();
""".trimIndent()
