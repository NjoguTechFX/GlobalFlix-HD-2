@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.example.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import com.example.core.R as CoreR
import com.example.model.MediaItem
import com.example.tv.TvMediaSection
import com.example.tv.TvNavTab
import com.example.ui.components.MediaPosterImage
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold

@Composable
fun TvLeftNavRail(
    selectedTab: TvNavTab,
    onSelectTab: (TvNavTab) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var railFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(if (railFocused) 196.dp else 76.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(PitchBlack, DeepCharcoal.copy(alpha = 0.94f)),
                ),
            )
            .border(width = 1.dp, color = SubtleBorder.copy(alpha = 0.6f))
            .onFocusChanged { railFocused = it.hasFocus }
            .padding(vertical = 22.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
        ) {
            Image(
                painter = painterResource(id = CoreR.drawable.ic_brand_emblem),
                contentDescription = "GlobalFlix TV",
                modifier = Modifier.size(36.dp),
            )
            if (railFocused) {
                Column {
                    Text(
                        text = "GLOBALFLIX",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = PureWhite,
                        maxLines = 1,
                    )
                    Text(
                        text = "TV EDITION",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = YellowGold,
                    )
                }
            }
        }

        TvNavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                TvNavTab.SEARCH -> Icons.Default.Search
                TvNavTab.HOME -> Icons.Default.Home
                TvNavTab.MOVIES -> Icons.Default.Movie
                TvNavTab.TV_SHOWS -> Icons.Default.LiveTv
                TvNavTab.MY_LIST -> Icons.Default.Bookmark
            }
            TvRailItem(
                label = tab.label,
                icon = icon,
                selected = selected,
                expanded = railFocused,
                onClick = {
                    if (tab == TvNavTab.SEARCH) {
                        onOpenSearch()
                    } else {
                        onSelectTab(tab)
                    }
                },
                modifier = Modifier.testTag("tv_rail_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun TvRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val bgColor by animateColorAsState(
        targetValue = when {
            focused -> CrimsonRed
            selected -> ElevatedCharcoal
            else -> Color.Transparent
        },
        label = "railItemBg",
    )

    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bgColor,
            focusedContainerColor = CrimsonRed,
            contentColor = PureWhite,
            focusedContentColor = PureWhite,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (selected && !focused) Border(BorderStroke(1.dp, SubtleBorder)) else Border.None,
            focusedBorder = Border(BorderStroke(2.dp, YellowGold)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    focused -> PureWhite
                    selected -> YellowGold
                    else -> MutedSilver
                },
                modifier = Modifier.size(22.dp),
            )
            if (expanded) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (focused || selected) PureWhite else MutedSilver,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun TvActionPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isPrimary) CrimsonRed else ElevatedCharcoal,
            focusedContainerColor = if (isPrimary) PureWhite else CrimsonRed,
            contentColor = PureWhite,
            focusedContentColor = if (isPrimary) PitchBlack else PureWhite,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (isPrimary) Border.None else Border(BorderStroke(1.dp, SubtleBorder)),
            focusedBorder = Border(BorderStroke(2.5.dp, YellowGold)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun TvFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) YellowGold else DeepCharcoal,
            focusedContainerColor = CrimsonRed,
            contentColor = if (selected) PitchBlack else PureWhite,
            focusedContentColor = PureWhite,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (selected) YellowGold else SubtleBorder)),
            focusedBorder = Border(BorderStroke(2.dp, YellowGold)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun TvHeroStage(
    media: MediaItem,
    isInWatchlist: Boolean,
    onPlayNow: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(DeepCharcoal)
            .border(1.dp, SubtleBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
    ) {
        MediaPosterImage(
            imageUrl = media.backdropUrl.ifBlank { media.posterUrl },
            fallbackRes = media.localBackdropRes,
            contentDescription = media.title,
            targetWidthPx = 780,
            targetHeightPx = 439,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .fillMaxHeight()
                .align(Alignment.CenterEnd),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to PitchBlack,
                        0.38f to PitchBlack.copy(alpha = 0.96f),
                        0.66f to PitchBlack.copy(alpha = 0.55f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.65f to Color.Transparent,
                        1.0f to PitchBlack.copy(alpha = 0.85f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.60f)
                .align(Alignment.CenterStart)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(CrimsonRed, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (media.isTrending) "FEATURED STREAM" else media.type.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = String.format("%.1f", media.rating),
                        style = MaterialTheme.typography.labelLarge,
                        color = YellowGold,
                    )
                }
                Text(
                    text = "${media.releaseYear} • ${media.qualityBadge}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver,
                )
            }

            Text(
                text = media.title,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp, lineHeight = 35.sp),
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = media.description,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.84f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvActionPillButton(
                    label = "Play Now",
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true,
                    onClick = { onPlayNow(media) },
                    modifier = Modifier.testTag("tv_hero_play_button"),
                )
                TvActionPillButton(
                    label = "Details",
                    icon = Icons.Default.Info,
                    onClick = { onOpenDetails(media) },
                    modifier = Modifier.testTag("tv_hero_details_button"),
                )
                TvActionPillButton(
                    label = if (isInWatchlist) "Saved" else "My List",
                    icon = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                    onClick = { onToggleWatchlist(media) },
                    modifier = Modifier.testTag("tv_hero_watchlist_button"),
                )
            }
        }
    }
}

@Composable
fun TvPosterCard(
    media: MediaItem,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    rankNumber: Int? = null,
) {
    Card(
        onClick = { onClick(media) },
        shape = CardDefaults.shape(RoundedCornerShape(12.dp)),
        scale = CardDefaults.scale(focusedScale = 1.07f),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, SubtleBorder)),
            focusedBorder = Border(BorderStroke(3.dp, YellowGold)),
        ),
        colors = CardDefaults.colors(containerColor = DeepCharcoal),
        modifier = modifier
            .width(142.dp)
            .height(212.dp)
            .testTag("tv_poster_${media.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaPosterImage(
                imageUrl = media.posterUrl,
                fallbackRes = media.localPosterRes,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                targetWidthPx = 284,
                targetHeightPx = 424,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, PitchBlack.copy(alpha = 0.94f)),
                        ),
                    ),
            )

            if (rankNumber != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(CrimsonRed, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "#$rankNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(PitchBlack.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = String.format("%.1f", media.rating),
                    style = MaterialTheme.typography.labelSmall,
                    color = YellowGold,
                )
            }

            Text(
                text = media.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
fun TvMediaRow(
    section: TvMediaSection,
    isLoadingMore: Boolean,
    isExhausted: Boolean,
    onMediaClick: (MediaItem) -> Unit,
    onViewAllClick: (TvMediaSection) -> Unit,
    onLoadMoreClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(CrimsonRed, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                )
            }

            Surface(
                onClick = { onViewAllClick(section) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = ElevatedCharcoal,
                    focusedContainerColor = CrimsonRedDark,
                    contentColor = YellowGold,
                    focusedContentColor = PureWhite,
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, YellowGold)),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(
                items = section.items,
                key = { _, item -> "${section.id}_${item.id}" },
            ) { index, media ->
                TvPosterCard(
                    media = media,
                    rankNumber = if (section.isTopTen) index + 1 else null,
                    onClick = onMediaClick,
                )
            }

            if (section.canLoadMore && !isExhausted) {
                item(key = "load_more_${section.id}") {
                    Card(
                        onClick = { onLoadMoreClick(section.id) },
                        shape = CardDefaults.shape(RoundedCornerShape(12.dp)),
                        scale = CardDefaults.scale(focusedScale = 1.05f),
                        border = CardDefaults.border(
                            border = Border(BorderStroke(1.dp, SubtleBorder)),
                            focusedBorder = Border(BorderStroke(2.5.dp, YellowGold)),
                        ),
                        colors = CardDefaults.colors(containerColor = DeepCharcoal),
                        modifier = Modifier
                            .width(126.dp)
                            .height(212.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isLoadingMore) "Loading…" else "Load More\nTitles",
                                style = MaterialTheme.typography.labelLarge,
                                color = YellowGold,
                            )
                        }
                    }
                }
            }
        }
    }
}
