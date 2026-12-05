package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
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

@Composable
fun TopNavbar(
    selectedCategory: NavCategory,
    searchQuery: String,
    watchlistCount: Int,
    currentUser: FirebaseUser?,
    onSelectCategory: (NavCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAuthModal: () -> Unit,
    onSignOutClick: () -> Unit,
    onSwitchToTvMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var userMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PitchBlack.copy(alpha = 0.96f),
                        PitchBlack.copy(alpha = 0.88f),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlobalFlixLogo(
                modifier = Modifier
                    .clickable {
                        onSearchQueryChange("")
                        onSelectCategory(NavCategory.HOME)
                    }
                    .testTag("brand_logo"),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onSwitchToTvMode,
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCharcoal,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = YellowGold.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tv_mode_toggle_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = stringResource(R.string.switch_to_tv_mode),
                            tint = YellowGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "TV",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = YellowGold,
                        )
                    }
                }

                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded && searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("search_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search catalog",
                        tint = if (searchExpanded) YellowGold else PureWhite,
                    )
                }

                if (currentUser != null) {
                    Box {
                        Surface(
                            onClick = { userMenuExpanded = true },
                            shape = RoundedCornerShape(24.dp),
                            color = DeepCharcoal,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                YellowGold.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("user_avatar_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val photoUrl = currentUser.photoUrl?.toString()
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Profile avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Profile avatar",
                                        tint = YellowGold,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = currentUser.displayName?.substringBefore(" ") ?: "Account",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = userMenuExpanded,
                            onDismissRequest = { userMenuExpanded = false },
                            modifier = Modifier.background(ElevatedCharcoal),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = currentUser.displayName ?: "Signed in",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                        )
                                        Text(
                                            text = currentUser.email.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSilver,
                                        )
                                    }
                                },
                                onClick = {},
                                enabled = false,
                            )
                            HorizontalDivider(color = SubtleBorder)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${stringResource(R.string.my_watchlist_shortcut)} ($watchlistCount)",
                                        color = YellowGold,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = YellowGold,
                                    )
                                },
                                onClick = {
                                    userMenuExpanded = false
                                    onSelectCategory(NavCategory.MY_LIST)
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.sign_out),
                                        color = CrimsonRed,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = CrimsonRed,
                                    )
                                },
                                onClick = {
                                    userMenuExpanded = false
                                    onSignOutClick()
                                },
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onOpenAuthModal,
                        shape = RoundedCornerShape(20.dp),
                        color = CrimsonRed,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("navbar_sign_in_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(PureWhite, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "G",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CrimsonRed,
                                )
                            }
                            Text(
                                text = stringResource(R.string.sign_in_short),
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }
        }

        // Expandable Live Search Bar
        AnimatedVisibility(visible = searchExpanded || searchQuery.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .height(46.dp)
                    .background(DeepCharcoal, RoundedCornerShape(12.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = YellowGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = PureWhite),
                            cursorBrush = SolidColor(CrimsonRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MutedSilver,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Pills Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                val label = if (category == NavCategory.MY_LIST && watchlistCount > 0) {
                    "${category.label} ($watchlistCount)"
                } else {
                    category.label
                }
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) CrimsonRed else DeepCharcoal,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) CrimsonRed else SubtleBorder,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("category_tab_${category.name.lowercase()}"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) PureWhite else MutedSilver,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.65f), thickness = 0.75.dp)
    }
}
