package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.util.DeviceProfileDetector
import com.example.R
import com.example.ads.AdsterraBannerFormat
import com.example.ads.SponsoredBannerSlot
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.StreamingGenre
import com.example.ui.components.HeroBanner
import com.example.ui.components.MediaCarousel
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.TopNavbar
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import com.example.ui.viewmodel.GlobalFlixUiState
import com.example.ui.viewmodel.MediaSection
import com.example.ui.viewmodel.NavCategory
import com.google.firebase.auth.FirebaseUser

@Composable
fun HomeScreen(
    uiState: GlobalFlixUiState,
    currentUser: FirebaseUser?,
    onSelectCategory: (NavCategory) -> Unit,
    onSelectGenre: (StreamingGenre) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAuthModal: () -> Unit,
    onSignOutClick: () -> Unit,
    onWatchMedia: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onLoadMore: (MediaType?) -> Unit,
    onLoadMoreSection: (String) -> Unit = {},
    onRetryCatalog: () -> Unit,
    onDismissNotice: () -> Unit,
    onClearSnackbar: () -> Unit,
) {
    val context = LocalContext.current
    val isLowRam = remember(context) { DeviceProfileDetector.detect(context).isLowRam }
    val snackbarHostState = remember { SnackbarHostState() }
    var focusedSectionId by remember { mutableStateOf<String?>(null) }
    var isGridView by remember { mutableStateOf(false) }

    val focusedSection = remember(focusedSectionId, uiState.browseSections) {
        focusedSectionId?.let { id -> uiState.browseSections.firstOrNull { it.id == id } }
    }

    LaunchedEffect(uiState.selectedCategory, uiState.selectedGenre) {
        focusedSectionId = null
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onClearSnackbar()
        }
    }

    val isSearching = uiState.searchQuery.isNotBlank()
    BackHandler(enabled = !isSearching && (focusedSection != null || isGridView)) {
        if (focusedSection != null) {
            focusedSectionId = null
        } else {
            isGridView = false
        }
    }

    Scaffold(
        containerColor = PitchBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            )
        },
        topBar = {
            TopNavbar(
                selectedCategory = uiState.selectedCategory,
                searchQuery = uiState.searchQuery,
                watchlistCount = uiState.watchlistIds.size,
                currentUser = currentUser,
                onSelectCategory = { category ->
                    focusedSectionId = null
                    onSelectCategory(category)
                },
                onSearchQueryChange = onSearchQueryChange,
                onOpenAuthModal = onOpenAuthModal,
                onSignOutClick = onSignOutClick,
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .padding(innerPadding),
        ) {
            val gridColumns = when {
                maxWidth >= 900.dp -> 5
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            when {
                isSearching -> {
                    val results = uiState.filteredSearchResults
                    if (uiState.isSearchingLive && results.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = CrimsonRed)
                        }
                    } else if (results.isEmpty()) {
                        EmptyCatalogState(
                            icon = Icons.Default.SearchOff,
                            title = "No matches for \"${uiState.searchQuery}\"",
                            subtitle = "Try another movie title, TV series, genre, or release year.",
                            ctaLabel = "Clear Search",
                            onCtaClick = { onSearchQueryChange("") },
                        )
                    } else {
                        MediaGridView(
                            headerTitle = "Search Results",
                            items = results,
                            columns = gridColumns,
                            watchlistIds = uiState.watchlistIds,
                            onWatchMedia = onWatchMedia,
                            onToggleWatchlist = onToggleWatchlist,
                        )
                    }
                }

                uiState.selectedCategory == NavCategory.MY_LIST -> {
                    val myList = uiState.myListItems
                    if (myList.isEmpty()) {
                        EmptyCatalogState(
                            icon = Icons.Default.BookmarkBorder,
                            title = "Your Watchlist is Empty",
                            subtitle = if (currentUser == null) {
                                "Tap + Watchlist on any title, or sign in with Google to sync your saved shows across devices."
                            } else {
                                "Tap + Watchlist on any movie or TV series to save it here for instant access."
                            },
                            ctaLabel = if (currentUser == null) {
                                stringResource(R.string.sign_in_google)
                            } else {
                                "Browse Catalog"
                            },
                            onCtaClick = {
                                if (currentUser == null) {
                                    onOpenAuthModal()
                                } else {
                                    onSelectCategory(NavCategory.HOME)
                                }
                            },
                        )
                    } else {
                        MediaGridView(
                            headerTitle = "My Watchlist",
                            items = myList,
                            columns = gridColumns,
                            watchlistIds = uiState.watchlistIds,
                            onWatchMedia = onWatchMedia,
                            onToggleWatchlist = onToggleWatchlist,
                        )
                    }
                }

                focusedSection != null -> {
                    val section = focusedSection
                    MediaGridView(
                        headerTitle = section.title,
                        items = section.items,
                        columns = gridColumns,
                        watchlistIds = uiState.watchlistIds,
                        onBack = { focusedSectionId = null },
                        isLoadingMore = uiState.isLoadingMore,
                        onLoadMore = if (section.canLoadMore && section.id !in uiState.exhaustedSections) {
                            { onLoadMoreSection(section.id) }
                        } else {
                            null
                        },
                        onWatchMedia = onWatchMedia,
                        onToggleWatchlist = onToggleWatchlist,
                    )
                }

                else -> {
                    val loadMoreType = when (uiState.selectedCategory) {
                        NavCategory.MOVIES -> MediaType.MOVIE
                        NavCategory.TV_SHOWS -> MediaType.TV
                        else -> null
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        GenreFilterBar(
                            availableGenres = uiState.availableGenres,
                            selectedGenre = uiState.selectedGenre,
                            selectedCategory = uiState.selectedCategory,
                            isGridView = isGridView,
                            onSelectGenre = onSelectGenre,
                            onToggleGridView = { isGridView = !isGridView },
                        )

                        AnimatedVisibility(
                            visible = uiState.isRefreshingCatalog && uiState.catalogNotice.isNullOrBlank(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DeepCharcoal,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = YellowGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Connecting to live TMDB catalog…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = !uiState.noticeDismissed && !uiState.catalogNotice.isNullOrBlank(),
                        ) {
                            CatalogNoticeBanner(
                                notice = uiState.catalogNotice.orEmpty(),
                                isRefreshing = uiState.isRefreshingCatalog,
                                onRetry = onRetryCatalog,
                                onDismiss = onDismissNotice,
                            )
                        }

                        if (isGridView) {
                            val gridItems = uiState.activeGenreItems
                            val categoryWord = when (uiState.selectedCategory) {
                                NavCategory.MOVIES -> "Movies"
                                NavCategory.TV_SHOWS -> "TV Shows"
                                else -> "Movies & TV Shows"
                            }
                            val genrePrefix = if (uiState.selectedGenre == StreamingGenre.ALL) {
                                "All"
                            } else {
                                uiState.selectedGenre.label
                            }

                            if (gridItems.isEmpty()) {
                                EmptyCatalogState(
                                    icon = Icons.Default.SearchOff,
                                    title = "No $genrePrefix $categoryWord Yet",
                                    subtitle = "Switch back to All Genres or load more titles from the live catalog.",
                                    ctaLabel = "Show All Genres",
                                    onCtaClick = { onSelectGenre(StreamingGenre.ALL) },
                                )
                            } else {
                                MediaGridView(
                                    headerTitle = "$genrePrefix $categoryWord",
                                    items = gridItems,
                                    columns = gridColumns,
                                    watchlistIds = uiState.watchlistIds,
                                    isLoadingMore = uiState.isLoadingMore,
                                    onLoadMore = { onLoadMore(loadMoreType) },
                                    onWatchMedia = onWatchMedia,
                                    onToggleWatchlist = onToggleWatchlist,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(bottom = 28.dp),
                            ) {

                                // Featured Hero Banner
                                uiState.heroItem?.let { hero ->
                                    item(key = "hero_${hero.id}_${uiState.selectedCategory.name}_${uiState.selectedGenre.name}") {
                                        HeroBanner(
                                            media = hero,
                                            isInWatchlist = uiState.watchlistIds.contains(hero.id),
                                            onWatchClick = onWatchMedia,
                                            onToggleWatchlist = onToggleWatchlist,
                                        )
                                    }
                                }

                                val sections = uiState.browseSections
                                if (sections.isEmpty()) {
                                    item(key = "empty_genre") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 32.dp),
                                        ) {
                                            EmptyCatalogState(
                                                icon = Icons.Default.SearchOff,
                                                title = "No titles in ${uiState.selectedGenre.label}",
                                                subtitle = "Try another genre or reset to All Genres.",
                                                ctaLabel = "All Genres",
                                                onCtaClick = { onSelectGenre(StreamingGenre.ALL) },
                                            )
                                        }
                                    }
                                } else {
                                    sections.forEachIndexed { index, section ->
                                        item(key = section.id) {
                                            MediaCarousel(
                                                title = section.title,
                                                items = section.items,
                                                watchlistIds = uiState.watchlistIds,
                                                isTopTen = section.isTopTen,
                                                onSeeAll = if (!section.isTopTen && section.items.isNotEmpty()) {
                                                    { focusedSectionId = section.id }
                                                } else {
                                                    null
                                                },
                                                onMediaClick = onWatchMedia,
                                                onToggleWatchlist = onToggleWatchlist,
                                            )
                                        }

                                        if (index == 1 || (!isLowRam && index == 4 && sections.size >= 6)) {
                                            item(key = "home_ad_banner_$index") {
                                                SponsoredBannerSlot(
                                                    format = AdsterraBannerFormat.BANNER_320X50,
                                                    testTag = "home_banner_slot_$index",
                                                )
                                            }
                                        }
                                    }

                                    item(key = "browse_all_cta") {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = DeepCharcoal,
                                            border = BorderStroke(1.dp, SubtleBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val label = when (uiState.selectedCategory) {
                                                        NavCategory.MOVIES -> "Explore All Movies"
                                                        NavCategory.TV_SHOWS -> "Explore All TV Shows"
                                                        else -> "Explore Full Catalog"
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = PureWhite,
                                                    )
                                                    Text(
                                                        text = "Browse the full streaming library in HD & 4K",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MutedSilver,
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Button(
                                                    onClick = { isGridView = true },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CrimsonRed,
                                                        contentColor = PureWhite,
                                                    ),
                                                    modifier = Modifier
                                                        .height(44.dp)
                                                        .testTag("open_all_grid_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.GridView,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "View All",
                                                        style = MaterialTheme.typography.labelLarge,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "nav_spacer") {
                                    Spacer(
                                        modifier = Modifier
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                            .height(12.dp),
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

@Composable
private fun CatalogNoticeBanner(
    notice: String,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, YellowGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = YellowGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRetry,
                enabled = !isRefreshing,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("retry_catalog_button"),
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        color = YellowGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Text(
                        text = "Retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = YellowGold,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss notice",
                    tint = MutedSilver,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun GenreFilterBar(
    availableGenres: List<StreamingGenre>,
    selectedGenre: StreamingGenre,
    selectedCategory: NavCategory,
    isGridView: Boolean,
    onSelectGenre: (StreamingGenre) -> Unit,
    onToggleGridView: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(PitchBlack),
    ) {
        item(key = "view_mode_toggle") {
            val viewLabel = if (isGridView) {
                "Rows View"
            } else {
                when (selectedCategory) {
                    NavCategory.MOVIES -> "All Movies"
                    NavCategory.TV_SHOWS -> "All Shows"
                    else -> "Browse All"
                }
            }
            Surface(
                onClick = onToggleGridView,
                shape = RoundedCornerShape(18.dp),
                color = if (isGridView) YellowGold else ElevatedCharcoal,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isGridView) YellowGold else YellowGold.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("grid_mode_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Default.ViewCarousel else Icons.Default.GridView,
                        contentDescription = null,
                        tint = if (isGridView) PitchBlack else YellowGold,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = viewLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGridView) PitchBlack else YellowGold,
                    )
                }
            }
        }

        items(availableGenres, key = { it.name }) { genre ->
            val isSelected = selectedGenre == genre
            Surface(
                onClick = { onSelectGenre(genre) },
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) CrimsonRed else DeepCharcoal,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) CrimsonRed else SubtleBorder,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("genre_chip_${genre.name.lowercase()}"),
            ) {
                Text(
                    text = genre.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) PureWhite else MutedSilver,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun MediaGridView(
    headerTitle: String,
    items: List<MediaItem>,
    columns: Int,
    watchlistIds: Set<String>,
    onWatchMedia: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onBack: (() -> Unit)? = null,
    isLoadingMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
) {
    val uniqueItems = remember(items) { items.distinctBy { it.id } }
    val gridState = rememberLazyGridState()

    LaunchedEffect(headerTitle) {
        gridState.scrollToItem(0)
    }

    LaunchedEffect(gridState, uniqueItems.size, onLoadMore, isLoadingMore) {
        if (onLoadMore == null) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= (uniqueItems.size - 6).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                if (nearEnd && !isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 20.dp)
                        .background(CrimsonRed, RoundedCornerShape(2.dp)),
                )
            }
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
            )
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            items(uniqueItems, key = { it.id }) { item ->
                MediaPosterCard(
                    media = item,
                    isInWatchlist = watchlistIds.contains(item.id),
                    onClick = { onWatchMedia(item) },
                    onToggleWatchlist = { onToggleWatchlist(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (onLoadMore != null) {
                item(span = { GridItemSpan(columns) }, key = "load_more_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !isLoadingMore,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, YellowGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = DeepCharcoal,
                                contentColor = YellowGold,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("load_more_catalog_button"),
                        ) {
                            if (isLoadingMore) {
                                CircularProgressIndicator(
                                    color = YellowGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Loading more titles…", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Text("Load More Movies & Shows", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ElevatedCharcoal,
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = YellowGold,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .height(48.dp)
                        .testTag("empty_state_cta"),
                ) {
                    Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
