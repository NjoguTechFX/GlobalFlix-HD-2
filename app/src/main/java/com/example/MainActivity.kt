package com.example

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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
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
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.CatalogCacheStore
import com.example.data.SupabaseCatalogRepository
import com.example.data.TmdbRepository
import com.example.data.WatchlistRepository
import com.example.ui.components.AuthModal
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WatchScreen
import com.example.ui.theme.GlobalFlixTheme
import com.example.ui.viewmodel.GlobalFlixViewModel
import com.example.util.DeviceProfileDetector
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_WATCH = "watch/{mediaId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            GlobalFlixTheme {
                GlobalFlixApp()
            }
        }
    }
}

@Composable
fun GlobalFlixApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var showAuthModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
        )
    }

    val userKey = currentUser?.uid?.takeIf { it.isNotBlank() } ?: "guest"

    key(userKey) {
        val uidOrNull = currentUser?.uid?.takeIf { it.isNotBlank() }
        val viewModel: GlobalFlixViewModel = viewModel(
            key = userKey,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val profile = DeviceProfileDetector.detect(app)
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    val watchlistRepo = if (uidOrNull != null) WatchlistRepository(db, auth) else null
                    GlobalFlixViewModel(
                        tmdbRepository = TmdbRepository(
                            rawSupabaseUrl = BuildConfig.SUPABASE_URL,
                            rawSupabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
                            isLowSpecTv = profile.isLowSpecTv,
                        ),
                        catalogRepository = SupabaseCatalogRepository(
                            rawSupabaseUrl = BuildConfig.SUPABASE_URL,
                            rawSupabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
                        ),
                        watchlistRepository = watchlistRepo,
                        currentUserId = uidOrNull,
                        catalogCacheStore = CatalogCacheStore(app),
                        isLowSpecTv = profile.isLowSpecTv,
                    )
                }
            },
        )

        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val tvSeasonsCache by viewModel.tvSeasonsCache.collectAsStateWithLifecycle()
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    uiState = uiState,
                    currentUser = currentUser,
                    onSelectCategory = viewModel::selectCategory,
                    onSelectGenre = viewModel::selectGenre,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onOpenAuthModal = { showAuthModal = true },
                    onSignOutClick = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                        )
                    },
                    onWatchMedia = { media ->
                        navController.navigate("watch/${media.id}")
                    },
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onLoadMore = viewModel::loadMoreCatalog,
                    onLoadMoreSection = viewModel::loadMoreForSection,
                    onRetryCatalog = { viewModel.refreshCatalog(isUserRetry = true) },
                    onDismissNotice = viewModel::dismissNotice,
                    onClearSnackbar = viewModel::clearSnackbar,
                )
            }

            composable(
                route = ROUTE_WATCH,
                arguments = listOf(navArgument("mediaId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val mediaId = backStackEntry.arguments?.getString("mediaId").orEmpty()
                val media = viewModel.findMediaById(mediaId)
                if (media != null) {
                    val resumeProgress = remember(media.id) { viewModel.getResumeProgress(media.id) }
                    LaunchedEffect(media.id) {
                        viewModel.loadTvSeasonsIfNeeded(media)
                        viewModel.recordWatchedProgress(
                            media = media,
                            positionMs = resumeProgress?.positionMs ?: 0L,
                            durationMs = resumeProgress?.durationMs ?: 0L,
                            season = resumeProgress?.season ?: (media.seasons.firstOrNull()?.seasonNumber ?: 1),
                            episode = resumeProgress?.episode ?: 1,
                        )
                    }
                    val resolvedSeasons = tvSeasonsCache[media.tmdbId] ?: media.seasons
                    val resolvedMedia = remember(media, resolvedSeasons) {
                        media.copy(seasons = resolvedSeasons)
                    }
                    val related = remember(media.id, uiState.allMedia) {
                        uiState.allMedia.filter { it.id != media.id }.take(8)
                    }
                    WatchScreen(
                        media = resolvedMedia,
                        relatedMedia = related,
                        watchlistIds = uiState.watchlistIds,
                        initialSeason = resumeProgress?.season ?: (resolvedMedia.seasons.firstOrNull()?.seasonNumber ?: 1),
                        initialEpisode = resumeProgress?.episode ?: 1,
                        initialPositionMs = resumeProgress?.positionMs ?: 0L,
                        onProgressUpdate = { posMs, durMs, seasonNum, epNum ->
                            viewModel.recordWatchedProgress(
                                media = resolvedMedia,
                                positionMs = posMs,
                                durationMs = durMs,
                                season = seasonNum,
                                episode = epNum,
                            )
                        },
                        onBack = { navController.popBackStack() },
                        onSelectRelated = { nextMedia ->
                            navController.navigate("watch/${nextMedia.id}") {
                                popUpTo("watch/$mediaId") { inclusive = true }
                            }
                        },
                        onSeasonSelectedForEpisodes = { seasonNum ->
                            viewModel.loadSeasonEpisodes(media.tmdbId, seasonNum)
                        },
                        onToggleWatchlist = viewModel::toggleWatchlist,
                    )
                }
            }
        }

        if (showAuthModal) {
            AuthModal(
                onDismiss = { showAuthModal = false },
                onAuthSuccess = { showAuthModal = false },
            )
        }
    }
}
