package com.example.tv

import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.CatalogCacheStore
import com.example.data.SupabaseCatalogRepository
import com.example.data.TmdbRepository
import com.example.tv.ui.TvBrowseScreen
import com.example.tv.ui.TvDetailsScreen
import com.example.tv.ui.TvPlayerScreen
import com.example.tv.ui.TvSearchScreen
import com.example.tv.ui.TvSectionGridScreen
import com.example.ui.theme.GlobalFlixTheme
import kotlinx.coroutines.delay

private const val ROUTE_TV_BROWSE = "tv_browse"
private const val ROUTE_TV_SEARCH = "tv_search"
private const val ROUTE_TV_SECTION = "tv_section/{sectionId}"
private const val ROUTE_TV_DETAILS = "tv_details/{mediaId}"
private const val ROUTE_TV_WATCH = "tv_watch/{mediaId}/{season}/{episode}"

class TvMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            GlobalFlixTheme {
                GlobalFlixTvApp()
            }
        }
    }
}

@Composable
fun GlobalFlixTvApp() {
    val viewModel: TvViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                TvViewModel(
                    tmdbRepository = TmdbRepository(
                        rawSupabaseUrl = BuildConfig.SUPABASE_URL,
                        rawSupabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
                        isLowSpecTv = true,
                    ),
                    catalogRepository = SupabaseCatalogRepository(
                        rawSupabaseUrl = BuildConfig.SUPABASE_URL,
                        rawSupabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
                    ),
                    catalogCacheStore = CatalogCacheStore(app),
                    watchlistStore = TvWatchlistStore(app),
                    watchedStore = TvWatchedStore(app),
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tvSeasonsCache by viewModel.tvSeasonsCache.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2500L)
            viewModel.clearToast()
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_TV_BROWSE,
    ) {
        composable(ROUTE_TV_BROWSE) {
            TvBrowseScreen(
                uiState = uiState,
                onSelectTab = viewModel::selectTab,
                onSelectGenre = viewModel::selectGenre,
                onOpenSearch = { navController.navigate(ROUTE_TV_SEARCH) },
                onRetryCatalog = { viewModel.refreshCatalog(isUserRetry = true) },
                onPlayNow = { media ->
                    val resume = viewModel.getResumeProgress(media.id)
                    val season = resume?.season ?: (media.seasons.firstOrNull()?.seasonNumber ?: 1)
                    val episode = resume?.episode ?: 1
                    navController.navigate("tv_watch/${media.id}/$season/$episode")
                },
                onOpenDetails = { media ->
                    navController.navigate("tv_details/${media.id}")
                },
                onToggleWatchlist = viewModel::toggleWatchlist,
                onViewAllSection = { section ->
                    navController.navigate("tv_section/${section.id}")
                },
                onLoadMoreSection = viewModel::loadMoreForSection,
            )
        }

        composable(ROUTE_TV_SEARCH) {
            TvSearchScreen(
                query = uiState.searchQuery,
                isSearching = uiState.isSearchingLive,
                results = uiState.filteredSearchResults,
                onQueryChange = viewModel::updateSearchQuery,
                onSelectMedia = { media ->
                    navController.navigate("tv_details/${media.id}")
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = ROUTE_TV_SECTION,
            arguments = listOf(navArgument("sectionId") { type = NavType.StringType }),
        ) { entry ->
            val sectionId = entry.arguments?.getString("sectionId").orEmpty()
            val section = uiState.browseSections.firstOrNull { it.id == sectionId }
                ?: TvMediaSection(sectionId, "Catalog", uiState.allMedia)
            TvSectionGridScreen(
                section = section,
                isLoadingMore = uiState.isLoadingMore,
                isExhausted = sectionId in uiState.exhaustedSections,
                onSelectMedia = { media ->
                    navController.navigate("tv_details/${media.id}")
                },
                onLoadMore = viewModel::loadMoreForSection,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = ROUTE_TV_DETAILS,
            arguments = listOf(navArgument("mediaId") { type = NavType.StringType }),
        ) { entry ->
            val mediaId = entry.arguments?.getString("mediaId").orEmpty()
            val media = viewModel.findMediaById(mediaId)
            if (media != null) {
                LaunchedEffect(media.id) {
                    viewModel.loadTvSeasonsIfNeeded(media)
                }
                val resolvedSeasons = tvSeasonsCache[media.tmdbId] ?: media.seasons
                val resolvedMedia = remember(media, resolvedSeasons) {
                    media.copy(seasons = resolvedSeasons)
                }
                val related = remember(media.id, uiState.allMedia) {
                    uiState.allMedia.filter { it.id != media.id }.take(10)
                }
                TvDetailsScreen(
                    media = resolvedMedia,
                    related = related,
                    isInWatchlist = media.id in uiState.watchlistIds,
                    onPlay = { season, episode ->
                        navController.navigate("tv_watch/${media.id}/$season/$episode")
                    },
                    onSeasonChanged = { seasonNum ->
                        viewModel.loadSeasonEpisodes(media.tmdbId, seasonNum)
                    },
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onSelectRelated = { nextMedia ->
                        navController.navigate("tv_details/${nextMedia.id}") {
                            popUpTo("tv_details/$mediaId") { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }

        composable(
            route = ROUTE_TV_WATCH,
            arguments = listOf(
                navArgument("mediaId") { type = NavType.StringType },
                navArgument("season") { type = NavType.IntType },
                navArgument("episode") { type = NavType.IntType },
            ),
        ) { entry ->
            val mediaId = entry.arguments?.getString("mediaId").orEmpty()
            val season = entry.arguments?.getInt("season") ?: 1
            val episode = entry.arguments?.getInt("episode") ?: 1
            val media = viewModel.findMediaById(mediaId)
            if (media != null) {
                val resume = remember(media.id) { viewModel.getResumeProgress(media.id) }
                LaunchedEffect(media.id) {
                    viewModel.recordWatchedProgress(
                        media = media,
                        positionMs = resume?.positionMs ?: 0L,
                        durationMs = resume?.durationMs ?: 0L,
                        season = season,
                        episode = episode,
                    )
                }
                val resolvedSeasons = tvSeasonsCache[media.tmdbId] ?: media.seasons
                val resolvedMedia = remember(media, resolvedSeasons) {
                    media.copy(seasons = resolvedSeasons)
                }
                val shouldResumePos = if (resume != null && resume.season == season && resume.episode == episode) {
                    resume.positionMs
                } else {
                    0L
                }
                TvPlayerScreen(
                    media = resolvedMedia,
                    initialSeason = season,
                    initialEpisode = episode,
                    initialPositionMs = shouldResumePos,
                    onProgressUpdate = { posMs, durMs, s, e ->
                        viewModel.recordWatchedProgress(
                            media = resolvedMedia,
                            positionMs = posMs,
                            durationMs = durMs,
                            season = s,
                            episode = e,
                        )
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
