package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.MediaItem
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.YellowGold

@Composable
fun MediaCarousel(
    title: String,
    items: List<MediaItem>,
    watchlistIds: Set<String>,
    onMediaClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    isTopTen: Boolean = false,
    onSeeAll: (() -> Unit)? = null,
) {
    if (items.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                        .width(4.dp)
                        .height(20.dp)
                        .background(if (isTopTen) YellowGold else CrimsonRed, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onSeeAll != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeAll)
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "See All (${items.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = YellowGold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "See all $title",
                        tint = YellowGold,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Text(
                    text = "${items.size} titles",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver,
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isTopTen) 16.dp else 12.dp),
        ) {
            if (isTopTen) {
                itemsIndexed(items.take(10), key = { _, item -> "top10_${item.id}" }) { index, item ->
                    RankedPosterCard(
                        rank = index + 1,
                        media = item,
                        isInWatchlist = watchlistIds.contains(item.id),
                        onClick = { onMediaClick(item) },
                        onToggleWatchlist = { onToggleWatchlist(item) },
                    )
                }
            } else {
                items(items, key = { it.id }) { item ->
                    MediaPosterCard(
                        media = item,
                        isInWatchlist = watchlistIds.contains(item.id),
                        onClick = { onMediaClick(item) },
                        onToggleWatchlist = { onToggleWatchlist(item) },
                        modifier = Modifier.width(146.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedPosterCard(
    rank: Int,
    media: MediaItem,
    isInWatchlist: Boolean,
    onClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
) {
    Box(
        modifier = Modifier.width(172.dp),
    ) {
        MediaPosterCard(
            media = media,
            isInWatchlist = isInWatchlist,
            onClick = onClick,
            onToggleWatchlist = onToggleWatchlist,
            modifier = Modifier
                .width(144.dp)
                .align(Alignment.CenterEnd),
        )
        Text(
            text = rank.toString(),
            color = PitchBlack,
            fontSize = 68.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-3).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-2).dp, y = (-30).dp)
                .zIndex(2f),
        )
        Text(
            text = rank.toString(),
            color = if (rank <= 3) YellowGold else PureWhite.copy(alpha = 0.92f),
            fontSize = 64.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-3).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 0.dp, y = (-32).dp)
                .zIndex(3f),
        )
    }
}

@Composable
fun MediaPosterCard(
    media: MediaItem,
    isInWatchlist: Boolean,
    onClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_scale",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DeepCharcoal,
        border = BorderStroke(
            width = if (isPressed) 1.5.dp else 1.dp,
            color = if (isPressed) CrimsonRed else SubtleBorder,
        ),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = CrimsonRed),
                onClick = onClick,
            )
            .testTag("media_card_${media.id}"),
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
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    PitchBlack.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    PitchBlack.copy(alpha = 0.78f),
                                ),
                            ),
                        ),
                )

                // Top-left Quality Badge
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

                // Top-right Rating Badge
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

                // Bottom-right quick watchlist toggle (48dp touch area)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .clickable(onClick = onToggleWatchlist)
                        .testTag("card_watchlist_${media.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(
                                color = if (isInWatchlist) CrimsonRed else PitchBlack.copy(alpha = 0.78f),
                                shape = CircleShape,
                            )
                            .border(
                                width = 1.dp,
                                color = if (isInWatchlist) YellowGold else PureWhite.copy(alpha = 0.5f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = if (isInWatchlist) "Remove from watchlist" else "Add to watchlist",
                            tint = if (isInWatchlist) YellowGold else PureWhite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val primaryGenre = media.resolvedGenres.firstOrNull() ?: media.type.label
                Text(
                    text = "${media.releaseYear} • $primaryGenre",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
