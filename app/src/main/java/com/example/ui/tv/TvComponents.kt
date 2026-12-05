package com.example.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MediaItem
import com.example.ui.components.MediaPosterImage
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold
import com.example.ui.viewmodel.NavCategory
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun TvNavigationRail(
    selectedCategory: NavCategory,
    isSearchActive: Boolean,
    currentUser: FirebaseUser?,
    onSelectSearch: () -> Unit,
    onSelectCategory: (NavCategory) -> Unit,
    onAccountClick: () -> Unit,
    onSwitchToPhoneMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(196.dp)
            .background(DeepCharcoal)
            .border(width = 1.dp, color = SubtleBorder)
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // TV Brand Emblem Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_brand_emblem),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(34.dp),
                )
                Column {
                    Text(
                        text = "GLOBALFLIX",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                    )
                    Text(
                        text = "TV EDITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = YellowGold,
                        letterSpacing = 1.sp,
                    )
                }
            }

            HorizontalDivider(color = SubtleBorder, modifier = Modifier.padding(vertical = 6.dp))

            TvRailNavItem(
                icon = Icons.Default.Search,
                label = "Search",
                selected = isSearchActive,
                onClick = onSelectSearch,
                testTag = "tv_rail_search",
            )

            TvRailNavItem(
                icon = Icons.Default.Home,
                label = NavCategory.HOME.label,
                selected = !isSearchActive && selectedCategory == NavCategory.HOME,
                onClick = { onSelectCategory(NavCategory.HOME) },
                testTag = "tv_rail_home",
            )

            TvRailNavItem(
                icon = Icons.Default.Movie,
                label = NavCategory.MOVIES.label,
                selected = !isSearchActive && selectedCategory == NavCategory.MOVIES,
                onClick = { onSelectCategory(NavCategory.MOVIES) },
                testTag = "tv_rail_movies",
            )

            TvRailNavItem(
                icon = Icons.Default.LiveTv,
                label = NavCategory.TV_SHOWS.label,
                selected = !isSearchActive && selectedCategory == NavCategory.TV_SHOWS,
                onClick = { onSelectCategory(NavCategory.TV_SHOWS) },
                testTag = "tv_rail_tv",
            )

            TvRailNavItem(
                icon = Icons.Default.Bookmark,
                label = NavCategory.MY_LIST.label,
                selected = !isSearchActive && selectedCategory == NavCategory.MY_LIST,
                onClick = { onSelectCategory(NavCategory.MY_LIST) },
                testTag = "tv_rail_my_list",
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalDivider(color = SubtleBorder, modifier = Modifier.padding(bottom = 4.dp))
            TvRailNavItem(
                icon = Icons.Default.Smartphone,
                label = stringResource(R.string.switch_to_phone_mode),
                selected = false,
                accentGold = true,
                onClick = onSwitchToPhoneMode,
                testTag = "tv_rail_phone_mode",
            )
            TvRailNavItem(
                icon = Icons.Default.AccountCircle,
                label = currentUser?.displayName?.substringBefore(" ") ?: "Sign In",
                selected = false,
                accentGold = currentUser != null,
                onClick = onAccountClick,
                testTag = "tv_rail_account",
            )
        }
    }
}

@Composable
private fun TvRailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accentGold: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val containerColor by animateColorAsState(
        targetValue = when {
            isFocused -> CrimsonRed
            selected -> ElevatedCharcoal
            else -> Color.Transparent
        },
        label = "rail_bg",
    )
    val borderColor = when {
        isFocused -> YellowGold
        selected -> CrimsonRed.copy(alpha = 0.75f)
        else -> Color.Transparent
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.5.dp, borderColor) else null,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    isFocused || selected -> PureWhite
                    accentGold -> YellowGold
                    else -> MutedSilver
                },
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                color = if (isFocused || selected) PureWhite else MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TvHeroSpotlight(
    media: MediaItem,
    isInWatchlist: Boolean,
    primaryButtonFocusRequester: FocusRequester,
    onWatchClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val watchInteraction = remember { MutableInteractionSource() }
    val watchFocused by watchInteraction.collectIsFocusedAsState()
    val watchlistInteraction = remember { MutableInteractionSource() }
    val watchlistFocused by watchlistInteraction.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .height(276.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp)),
    ) {
        MediaPosterImage(
            imageUrl = media.backdropUrl.ifBlank { media.posterUrl },
            fallbackRes = media.localBackdropRes,
            contentDescription = "${media.title} featured backdrop",
            contentScale = ContentScale.Crop,
            targetWidthPx = 780,
            targetHeightPx = 440,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to PitchBlack.copy(alpha = 0.96f),
                            0.48f to PitchBlack.copy(alpha = 0.78f),
                            1.0f to PitchBlack.copy(alpha = 0.20f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.72f to PitchBlack.copy(alpha = 0.70f),
                            1.0f to PitchBlack.copy(alpha = 0.95f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 580.dp)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Box(
                    modifier = Modifier
                        .background(DeepCharcoal.copy(alpha = 0.92f), RoundedCornerShape(6.dp))
                        .border(1.dp, YellowGold.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = media.qualityBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = YellowGold,
                    )
                }

                Text(
                    text = "${media.releaseYear} • ${media.genre}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = media.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = media.description,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onWatchClick(media) },
                    interactionSource = watchInteraction,
                    shape = RoundedCornerShape(10.dp),
                    border = if (watchFocused) BorderStroke(2.dp, YellowGold) else null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .scale(if (watchFocused) 1.05f else 1f)
                        .focusRequester(primaryButtonFocusRequester)
                        .testTag("tv_hero_watch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.watch_now),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = { onToggleWatchlist(media) },
                    interactionSource = watchlistInteraction,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (watchlistFocused) 2.dp else 1.dp,
                        color = when {
                            watchlistFocused -> YellowGold
                            isInWatchlist -> YellowGold
                            else -> PureWhite.copy(alpha = 0.45f)
                        },
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeepCharcoal.copy(alpha = 0.85f),
                        contentColor = if (isInWatchlist || watchlistFocused) YellowGold else PureWhite,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .scale(if (watchlistFocused) 1.05f else 1f)
                        .testTag("tv_hero_watchlist_button"),
                ) {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isInWatchlist) {
                            stringResource(R.string.in_watchlist)
                        } else {
                            stringResource(R.string.add_watchlist)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun TvMediaCarousel(
    title: String,
    items: List<MediaItem>,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    isTopTen: Boolean = false,
    onSeeAll: (() -> Unit)? = null,
) {
    if (items.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .background(if (isTopTen) YellowGold else CrimsonRed, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onSeeAll != null) {
                val seeAllInteraction = remember { MutableInteractionSource() }
                val seeAllFocused by seeAllInteraction.collectIsFocusedAsState()
                Surface(
                    onClick = onSeeAll,
                    interactionSource = seeAllInteraction,
                    shape = RoundedCornerShape(10.dp),
                    color = if (seeAllFocused) YellowGold else ElevatedCharcoal,
                    border = BorderStroke(
                        width = if (seeAllFocused) 2.dp else 1.dp,
                        color = if (seeAllFocused) YellowGold else SubtleBorder,
                    ),
                    modifier = Modifier.scale(if (seeAllFocused) 1.05f else 1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (seeAllFocused) PitchBlack else YellowGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "See all $title",
                            tint = if (seeAllFocused) PitchBlack else YellowGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isTopTen) {
                itemsIndexed(items.take(10), key = { _, item -> "tv_top10_${item.id}" }) { index, item ->
                    TvPosterCard(
                        media = item,
                        rankBadge = index + 1,
                        onClick = { onMediaClick(item) },
                        modifier = Modifier.width(152.dp),
                    )
                }
            } else {
                items(items, key = { "tv_row_${title}_${it.id}" }) { item ->
                    TvPosterCard(
                        media = item,
                        onClick = { onMediaClick(item) },
                        modifier = Modifier.width(152.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TvPosterCard(
    media: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rankBadge: Int? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        label = "tv_poster_scale",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DeepCharcoal,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) YellowGold else SubtleBorder,
        ),
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("tv_media_card_${media.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f),
            ) {
                MediaPosterImage(
                    imageUrl = media.posterUrl,
                    fallbackRes = media.localPosterRes,
                    contentDescription = "${media.title} poster",
                    contentScale = ContentScale.Crop,
                    targetWidthPx = 300,
                    targetHeightPx = 440,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    PitchBlack.copy(alpha = 0.40f),
                                    Color.Transparent,
                                    PitchBlack.copy(alpha = 0.78f),
                                ),
                            ),
                        ),
                )

                if (rankBadge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(CrimsonRed, RoundedCornerShape(6.dp))
                            .border(1.dp, YellowGold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "#$rankBadge",
                            style = MaterialTheme.typography.labelSmall,
                            color = YellowGold,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(PitchBlack.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                            .border(0.75.dp, YellowGold.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = media.qualityBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = YellowGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(YellowGold, RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = PitchBlack,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = String.format("%.1f", media.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = PitchBlack,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isFocused) ElevatedCharcoal else DeepCharcoal)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isFocused) YellowGold else PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val primaryGenre = media.resolvedGenres.firstOrNull() ?: media.type.label
                Text(
                    text = "${media.releaseYear} • $primaryGenre",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TvMediaGrid(
    headerTitle: String,
    items: List<MediaItem>,
    onWatchMedia: (MediaItem) -> Unit,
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
            lastVisible >= (uniqueItems.size - 8).coerceAtLeast(0)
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
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) {
                val backInteraction = remember { MutableInteractionSource() }
                val backFocused by backInteraction.collectIsFocusedAsState()
                Surface(
                    onClick = onBack,
                    interactionSource = backInteraction,
                    shape = CircleShape,
                    color = if (backFocused) CrimsonRed else ElevatedCharcoal,
                    border = BorderStroke(
                        width = if (backFocused) 2.dp else 1.dp,
                        color = if (backFocused) YellowGold else SubtleBorder,
                    ),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 22.dp)
                        .background(CrimsonRed, RoundedCornerShape(2.dp)),
                )
            }
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
            )
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(5),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            items(uniqueItems, key = { "tv_grid_${it.id}" }) { item ->
                TvPosterCard(
                    media = item,
                    onClick = { onWatchMedia(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (onLoadMore != null) {
                item(span = { GridItemSpan(5) }, key = "tv_load_more_footer") {
                    val moreInteraction = remember { MutableInteractionSource() }
                    val moreFocused by moreInteraction.collectIsFocusedAsState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !isLoadingMore,
                            interactionSource = moreInteraction,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (moreFocused) 2.dp else 1.dp,
                                color = if (moreFocused) YellowGold else YellowGold.copy(alpha = 0.65f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (moreFocused) YellowGold else DeepCharcoal,
                                contentColor = if (moreFocused) PitchBlack else YellowGold,
                            ),
                            modifier = Modifier.height(48.dp),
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
