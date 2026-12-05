@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.example.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.StreamingGenre
import com.example.tv.TvMediaSection
import com.example.tv.TvNavTab
import com.example.tv.TvUiState
import com.example.ui.components.MediaPosterImage
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold

@Composable
fun TvBrowseScreen(
    uiState: TvUiState,
    onSelectTab: (TvNavTab) -> Unit,
    onSelectGenre: (StreamingGenre) -> Unit,
    onOpenSearch: () -> Unit,
    onRetryCatalog: () -> Unit,
    onPlayNow: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onViewAllSection: (TvMediaSection) -> Unit,
    onLoadMoreSection: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack),
    ) {
        TvLeftNavRail(
            selectedTab = uiState.selectedTab,
            onSelectTab = onSelectTab,
            onOpenSearch = onOpenSearch,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 18.dp, end = 24.dp, top = 16.dp),
        ) {
            if (uiState.selectedTab == TvNavTab.MY_LIST) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "My List",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (uiState.myListItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Your TV watchlist is empty. Open any movie or series and select + My List.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedSilver,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
                            contentPadding = PaddingValues(bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(uiState.myListItems, key = { it.id }) { item ->
                                TvPosterCard(
                                    media = item,
                                    onClick = onOpenDetails,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (uiState.statusNotice != null) {
                        item(key = "tv_notice") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DeepCharcoal, RoundedCornerShape(10.dp))
                                    .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = uiState.statusNotice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YellowGold,
                                )
                                TvActionPillButton(
                                    label = if (uiState.isRefreshing) "Refreshing…" else "Retry",
                                    icon = Icons.Default.Refresh,
                                    onClick = onRetryCatalog,
                                )
                            }
                        }
                    }

                    uiState.heroItem?.let { hero ->
                        item(key = "tv_hero_${hero.id}") {
                            TvHeroStage(
                                media = hero,
                                isInWatchlist = hero.id in uiState.watchlistIds,
                                onPlayNow = onPlayNow,
                                onOpenDetails = onOpenDetails,
                                onToggleWatchlist = onToggleWatchlist,
                            )
                        }
                    }

                    item(key = "tv_genre_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                        ) {
                            items(uiState.availableGenres, key = { it.name }) { genre ->
                                TvFilterPill(
                                    label = genre.label,
                                    selected = genre == uiState.selectedGenre,
                                    onClick = { onSelectGenre(genre) },
                                )
                            }
                        }
                    }

                    items(
                        items = uiState.browseSections,
                        key = { it.id },
                    ) { section ->
                        TvMediaRow(
                            section = section,
                            isLoadingMore = uiState.isLoadingMore,
                            isExhausted = section.id in uiState.exhaustedSections,
                            onMediaClick = onOpenDetails,
                            onViewAllClick = onViewAllSection,
                            onLoadMoreClick = onLoadMoreSection,
                        )
                    }
                }
            }

            uiState.toastMessage?.let { toast ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                        .background(ElevatedCharcoal, RoundedCornerShape(10.dp))
                        .border(1.dp, YellowGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = toast,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                    )
                }
            }
        }
    }
}

@Composable
fun TvSearchScreen(
    query: String,
    isSearching: Boolean,
    results: List<MediaItem>,
    onQueryChange: (String) -> Unit,
    onSelectMedia: (MediaItem) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val quickTags = listOf("Action", "Sci-Fi", "Marvel", "Anime", "Thriller", "Comedy")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TvActionPillButton(
                label = "Back",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack,
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search movies & series on TV…",
                        color = MutedSilver,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = YellowGold,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DeepCharcoal,
                    unfocusedContainerColor = DeepCharcoal,
                    focusedBorderColor = YellowGold,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("tv_search_input"),
            )

            if (isSearching) {
                CircularProgressIndicator(
                    color = YellowGold,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(quickTags) { tag ->
                TvFilterPill(
                    label = tag,
                    selected = query.equals(tag, ignoreCase = true),
                    onClick = { onQueryChange(tag) },
                )
            }
        }

        Text(
            text = if (query.isBlank()) "Trending Searches" else "Results for \"$query\"",
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite,
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(results, key = { it.id }) { media ->
                TvPosterCard(
                    media = media,
                    onClick = onSelectMedia,
                )
            }
        }
    }
}

@Composable
fun TvSectionGridScreen(
    section: TvMediaSection,
    isLoadingMore: Boolean,
    isExhausted: Boolean,
    onSelectMedia: (MediaItem) -> Unit,
    onLoadMore: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TvActionPillButton(
                label = "Back",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack,
            )
            Text(
                text = section.title,
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite,
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(section.items, key = { it.id }) { media ->
                TvPosterCard(
                    media = media,
                    onClick = onSelectMedia,
                )
            }
            if (section.canLoadMore && !isExhausted) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TvActionPillButton(
                            label = if (isLoadingMore) "Loading more titles…" else "Load More Titles",
                            onClick = { onLoadMore(section.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TvDetailsScreen(
    media: MediaItem,
    related: List<MediaItem>,
    isInWatchlist: Boolean,
    onPlay: (Int, Int) -> Unit,
    onSeasonChanged: (Int) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onSelectRelated: (MediaItem) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedSeason by remember(media.id) {
        mutableIntStateOf(media.seasons.firstOrNull()?.seasonNumber ?: 1)
    }
    var selectedEpisode by remember(media.id) { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack),
    ) {
        MediaPosterImage(
            imageUrl = media.backdropUrl.ifBlank { media.posterUrl },
            fallbackRes = media.localBackdropRes,
            contentDescription = media.title,
            targetWidthPx = 780,
            targetHeightPx = 439,
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .fillMaxHeight(0.62f)
                .align(Alignment.TopEnd),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to PitchBlack,
                        0.42f to PitchBlack.copy(alpha = 0.94f),
                        0.85f to PitchBlack.copy(alpha = 0.55f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        0.72f to PitchBlack,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TvActionPillButton(
                label = "Back",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack,
            )

            Text(
                text = media.title,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = String.format("%.1f", media.rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = PitchBlack,
                    )
                }
                Text(
                    text = "${media.releaseYear} • ${media.genre} • ${media.qualityBadge}",
                    style = MaterialTheme.typography.labelLarge,
                    color = YellowGold,
                )
            }

            Text(
                text = media.description,
                style = MaterialTheme.typography.bodyLarge,
                color = PureWhite.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth(0.68f),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playLabel = if (media.type == MediaType.TV) {
                    "Play S$selectedSeason E$selectedEpisode"
                } else {
                    "Play Movie"
                }
                TvActionPillButton(
                    label = playLabel,
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true,
                    onClick = { onPlay(selectedSeason, selectedEpisode) },
                    modifier = Modifier.testTag("tv_detail_play_button"),
                )
                TvActionPillButton(
                    label = if (isInWatchlist) "Saved to My List" else "+ My List",
                    icon = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                    onClick = { onToggleWatchlist(media) },
                )
            }

            if (media.type == MediaType.TV && media.seasons.isNotEmpty()) {
                val activeSeason = media.seasons.firstOrNull { it.seasonNumber == selectedSeason }
                    ?: media.seasons.first()
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Seasons",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(media.seasons, key = { it.seasonNumber }) { season ->
                        TvFilterPill(
                            label = "Season ${season.seasonNumber}",
                            selected = season.seasonNumber == selectedSeason,
                            onClick = {
                                selectedSeason = season.seasonNumber
                                selectedEpisode = 1
                                onSeasonChanged(season.seasonNumber)
                            },
                        )
                    }
                }

                Text(
                    text = "Episodes",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                )
                val episodeCount = activeSeason.episodeCount.coerceAtLeast(1)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items((1..episodeCount).toList(), key = { it }) { ep ->
                        val epTitle = activeSeason.episodeTitles.getOrNull(ep - 1)?.takeIf { it.isNotBlank() }
                        Surface(
                            onClick = {
                                selectedEpisode = ep
                                onPlay(selectedSeason, ep)
                            },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (ep == selectedEpisode) ElevatedCharcoal else DeepCharcoal,
                                focusedContainerColor = CrimsonRed,
                                contentColor = PureWhite,
                                focusedContentColor = PureWhite,
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(
                                    BorderStroke(
                                        1.dp,
                                        if (ep == selectedEpisode) YellowGold else SubtleBorder,
                                    ),
                                ),
                                focusedBorder = Border(BorderStroke(2.dp, YellowGold)),
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "Episode $ep",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = YellowGold,
                                )
                                if (epTitle != null) {
                                    Text(
                                        text = epTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (related.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "More Like This",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    items(related, key = { it.id }) { item ->
                        TvPosterCard(
                            media = item,
                            onClick = onSelectRelated,
                        )
                    }
                }
            }
        }
    }
}
