package com.example.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.StreamingGenre
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import com.example.ui.viewmodel.GlobalFlixUiState
import com.example.ui.viewmodel.NavCategory
import com.google.firebase.auth.FirebaseUser

@Composable
fun TvHomeScreen(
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
    onLoadMoreSection: (String) -> Unit,
    onRetryCatalog: () -> Unit,
    onDismissNotice: () -> Unit,
    onClearSnackbar: () -> Unit,
    onSwitchToPhoneMode: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var isSearchMode by remember { mutableStateOf(false) }
    var focusedSectionId by remember { mutableStateOf<String?>(null) }
    var isGridView by remember { mutableStateOf(false) }
    val heroWatchFocusRequester = remember { FocusRequester() }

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

    BackHandler(enabled = isSearchMode || focusedSection != null || isGridView || uiState.selectedCategory != NavCategory.HOME) {
        when {
            focusedSection != null -> focusedSectionId = null
            isGridView -> isGridView = false
            isSearchMode -> {
                isSearchMode = false
                onSearchQueryChange("")
            }
            uiState.selectedCategory != NavCategory.HOME -> onSelectCategory(NavCategory.HOME)
        }
    }

    Scaffold(
        containerColor = PitchBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .padding(innerPadding),
        ) {
            TvNavigationRail(
                selectedCategory = uiState.selectedCategory,
                isSearchActive = isSearchMode,
                currentUser = currentUser,
                onSelectSearch = {
                    isSearchMode = true
                    focusedSectionId = null
                    isGridView = false
                },
                onSelectCategory = { category ->
                    isSearchMode = false
                    if (uiState.searchQuery.isNotEmpty()) {
                        onSearchQueryChange("")
                    }
                    focusedSectionId = null
                    onSelectCategory(category)
                },
                onAccountClick = {
                    if (currentUser == null) {
                        onOpenAuthModal()
                    } else {
                        onSignOutClick()
                    }
                },
                onSwitchToPhoneMode = onSwitchToPhoneMode,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(PitchBlack),
            ) {
                when {
                    isSearchMode -> {
                        TvSearchPane(
                            query = uiState.searchQuery,
                            isSearching = uiState.isSearchingLive,
                            results = uiState.filteredSearchResults,
                            onQueryChange = onSearchQueryChange,
                            onWatchMedia = onWatchMedia,
                        )
                    }

                    uiState.selectedCategory == NavCategory.MY_LIST -> {
                        val myList = uiState.myListItems
                        if (myList.isEmpty()) {
                            TvEmptyState(
                                icon = Icons.Default.BookmarkBorder,
                                title = "Your Watchlist is Empty",
                                subtitle = if (currentUser == null) {
                                    "Add titles from any movie or sign in with Google to sync across TV & phone."
                                } else {
                                    "Press + Watchlist on any movie or TV series to save it here."
                                },
                                ctaLabel = if (currentUser == null) stringResource(R.string.sign_in_google) else "Browse Catalog",
                                onCtaClick = {
                                    if (currentUser == null) onOpenAuthModal() else onSelectCategory(NavCategory.HOME)
                                },
                            )
                        } else {
                            TvMediaGrid(
                                headerTitle = "My Watchlist",
                                items = myList,
                                onWatchMedia = onWatchMedia,
                            )
                        }
                    }

                    focusedSection != null -> {
                        val section = focusedSection
                        TvMediaGrid(
                            headerTitle = section.title,
                            items = section.items,
                            onWatchMedia = onWatchMedia,
                            onBack = { focusedSectionId = null },
                            isLoadingMore = uiState.isLoadingMore,
                            onLoadMore = if (section.canLoadMore && section.id !in uiState.exhaustedSections) {
                                { onLoadMoreSection(section.id) }
                            } else {
                                null
                            },
                        )
                    }

                    else -> {
                        val loadMoreType = when (uiState.selectedCategory) {
                            NavCategory.MOVIES -> MediaType.MOVIE
                            NavCategory.TV_SHOWS -> MediaType.TV
                            else -> null
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            TvGenreFilterRow(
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = YellowGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Updating live catalog…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !uiState.noticeDismissed && !uiState.catalogNotice.isNullOrBlank(),
                            ) {
                                TvNoticeBanner(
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
                                    TvEmptyState(
                                        icon = Icons.Default.SearchOff,
                                        title = "No $genrePrefix $categoryWord Yet",
                                        subtitle = "Switch back to All Genres or load more live titles.",
                                        ctaLabel = "Show All Genres",
                                        onCtaClick = { onSelectGenre(StreamingGenre.ALL) },
                                    )
                                } else {
                                    TvMediaGrid(
                                        headerTitle = "$genrePrefix $categoryWord",
                                        items = gridItems,
                                        onWatchMedia = onWatchMedia,
                                        onBack = { isGridView = false },
                                        isLoadingMore = uiState.isLoadingMore,
                                        onLoadMore = { onLoadMore(loadMoreType) },
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(bottom = 28.dp),
                                ) {
                                    uiState.heroItem?.let { hero ->
                                        item(key = "tv_hero_${hero.id}_${uiState.selectedCategory.name}_${uiState.selectedGenre.name}") {
                                            TvHeroSpotlight(
                                                media = hero,
                                                isInWatchlist = uiState.watchlistIds.contains(hero.id),
                                                primaryButtonFocusRequester = heroWatchFocusRequester,
                                                onWatchClick = onWatchMedia,
                                                onToggleWatchlist = onToggleWatchlist,
                                            )
                                        }
                                    }

                                    val sections = uiState.browseSections
                                    if (sections.isEmpty()) {
                                        item(key = "tv_empty_genre") {
                                            TvEmptyState(
                                                icon = Icons.Default.SearchOff,
                                                title = "No titles in ${uiState.selectedGenre.label}",
                                                subtitle = "Try another genre or reset to All Genres.",
                                                ctaLabel = "All Genres",
                                                onCtaClick = { onSelectGenre(StreamingGenre.ALL) },
                                            )
                                        }
                                    } else {
                                        items(sections, key = { "tv_sec_${it.id}" }) { section ->
                                            TvMediaCarousel(
                                                title = section.title,
                                                items = section.items,
                                                isTopTen = section.isTopTen,
                                                onSeeAll = if (!section.isTopTen && section.items.isNotEmpty()) {
                                                    { focusedSectionId = section.id }
                                                } else {
                                                    null
                                                },
                                                onMediaClick = onWatchMedia,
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
    }
}

@Composable
private fun TvGenreFilterRow(
    availableGenres: List<StreamingGenre>,
    selectedGenre: StreamingGenre,
    selectedCategory: NavCategory,
    isGridView: Boolean,
    onSelectGenre: (StreamingGenre) -> Unit,
    onToggleGridView: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        item(key = "tv_grid_toggle") {
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val label = if (isGridView) {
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
                interactionSource = interaction,
                shape = RoundedCornerShape(18.dp),
                color = if (isGridView || focused) YellowGold else ElevatedCharcoal,
                border = BorderStroke(
                    width = if (focused) 2.dp else 1.dp,
                    color = YellowGold.copy(alpha = if (focused) 1f else 0.6f),
                ),
                modifier = Modifier.scale(if (focused) 1.05f else 1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Default.ViewCarousel else Icons.Default.GridView,
                        contentDescription = null,
                        tint = if (isGridView || focused) PitchBlack else YellowGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isGridView || focused) PitchBlack else YellowGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        items(availableGenres, key = { "tv_genre_${it.name}" }) { genre ->
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val selected = selectedGenre == genre
            Surface(
                onClick = { onSelectGenre(genre) },
                interactionSource = interaction,
                shape = RoundedCornerShape(18.dp),
                color = if (selected) CrimsonRed else if (focused) ElevatedCharcoal else DeepCharcoal,
                border = BorderStroke(
                    width = if (focused) 2.dp else 1.dp,
                    color = when {
                        focused -> YellowGold
                        selected -> CrimsonRed
                        else -> SubtleBorder
                    },
                ),
                modifier = Modifier.scale(if (focused) 1.05f else 1f),
            ) {
                Text(
                    text = genre.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected || focused) PureWhite else MutedSilver,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun TvSearchPane(
    query: String,
    isSearching: Boolean,
    results: List<MediaItem>,
    onQueryChange: (String) -> Unit,
    onWatchMedia: (MediaItem) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val quickTags = listOf("Action", "Marvel", "Thriller", "Comedy", "Sci-Fi", "Anime")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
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
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MutedSilver,
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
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
        }

        if (query.isBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(quickTags, key = { it }) { tag ->
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    Surface(
                        onClick = { onQueryChange(tag) },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(16.dp),
                        color = if (focused) CrimsonRed else ElevatedCharcoal,
                        border = BorderStroke(
                            width = if (focused) 2.dp else 1.dp,
                            color = if (focused) YellowGold else SubtleBorder,
                        ),
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            TvEmptyState(
                icon = Icons.Default.Search,
                title = "Search Movies & TV Shows",
                subtitle = "Type any title with your remote or pick a quick category above.",
                ctaLabel = "",
                onCtaClick = {},
            )
        } else if (isSearching && results.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = CrimsonRed)
            }
        } else if (results.isEmpty()) {
            TvEmptyState(
                icon = Icons.Default.SearchOff,
                title = "No matches for \"$query\"",
                subtitle = "Try another movie title, TV series, genre, or release year.",
                ctaLabel = "Clear Search",
                onCtaClick = { onQueryChange("") },
            )
        } else {
            TvMediaGrid(
                headerTitle = "Search Results",
                items = results,
                onWatchMedia = onWatchMedia,
            )
        }
    }
}

@Composable
private fun TvNoticeBanner(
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
            .padding(horizontal = 24.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            TextButton(onClick = onRetry, enabled = !isRefreshing) {
                Text("Retry", color = YellowGold)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = MutedSilver)
            }
        }
    }
}

@Composable
private fun TvEmptyState(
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
            modifier = Modifier.widthIn(max = 460.dp),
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
                if (ctaLabel.isNotBlank()) {
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    Button(
                        onClick = onCtaClick,
                        interactionSource = interaction,
                        shape = RoundedCornerShape(10.dp),
                        border = if (focused) BorderStroke(2.dp, YellowGold) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .height(48.dp),
                    ) {
                        Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
