package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogCacheStore
import com.example.data.CatalogDataSource
import com.example.data.FallbackCatalog
import com.example.data.SupabaseCatalogRepository
import com.example.data.TmdbCatalogBundle
import com.example.data.TmdbFetchResult
import com.example.data.TmdbRepository
import com.example.data.WatchlistRepository
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.example.model.StreamingGenre
import com.example.model.WatchlistItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NavCategory(val label: String) {
    HOME("Home"),
    MOVIES("Movies"),
    TV_SHOWS("TV Shows"),
    MY_LIST("My List"),
}

data class MediaSection(
    val id: String,
    val title: String,
    val items: List<MediaItem>,
    val isTopTen: Boolean = false,
    val canLoadMore: Boolean = false,
)

sealed interface WatchlistStreamState {
    data object Guest : WatchlistStreamState
    data object Loading : WatchlistStreamState
    data class Synced(val items: List<WatchlistItem>) : WatchlistStreamState
    data class Error(val message: String) : WatchlistStreamState
}

data class GlobalFlixUiState(
    val allMedia: List<MediaItem> = FallbackCatalog.items,
    val liveTrending: List<MediaItem> = emptyList(),
    val liveTopMovies: List<MediaItem> = emptyList(),
    val livePopularMovies: List<MediaItem> = emptyList(),
    val liveNowPlayingMovies: List<MediaItem> = emptyList(),
    val livePopularTv: List<MediaItem> = emptyList(),
    val liveTopRatedTv: List<MediaItem> = emptyList(),
    val liveGenreMovies: Map<StreamingGenre, List<MediaItem>> = emptyMap(),
    val liveGenreTv: Map<StreamingGenre, List<MediaItem>> = emptyMap(),
    val liveSearchResults: List<MediaItem> = emptyList(),
    val isSearchingLive: Boolean = false,
    val selectedCategory: NavCategory = NavCategory.HOME,
    val selectedGenre: StreamingGenre = StreamingGenre.ALL,
    val searchQuery: String = "",
    val watchlistIds: Set<String> = emptySet(),
    val catalogSource: CatalogDataSource = CatalogDataSource.PREVIEW_FALLBACK,
    val catalogNotice: String? = null,
    val noticeDismissed: Boolean = false,
    val isRefreshingCatalog: Boolean = false,
    val isLoadingMore: Boolean = false,
    val exhaustedSections: Set<String> = emptySet(),
    val snackbarMessage: String? = null,
    val watchedItems: List<MediaItem> = emptyList(),
    val isSignedIn: Boolean = false,
) {
    val allMovies: List<MediaItem>
        get() = allMedia.filter { it.type == MediaType.MOVIE }

    val allTvShows: List<MediaItem>
        get() = allMedia.filter { it.type == MediaType.TV }

    val heroItem: MediaItem?
        get() {
            val basePool = when (selectedCategory) {
                NavCategory.MOVIES -> popularMovies.ifEmpty { topRatedMovies }
                NavCategory.TV_SHOWS -> popularTvSeries
                else -> trendingItems.ifEmpty { allMedia }
            }
            val genrePool = if (selectedGenre == StreamingGenre.ALL) {
                basePool
            } else {
                basePool.filter { it.matchesGenre(selectedGenre) }
                    .ifEmpty {
                        when (selectedCategory) {
                            NavCategory.MOVIES -> allMovies.filter { it.matchesGenre(selectedGenre) }
                            NavCategory.TV_SHOWS -> allTvShows.filter { it.matchesGenre(selectedGenre) }
                            else -> allMedia.filter { it.matchesGenre(selectedGenre) }
                        }
                    }
            }
            return genrePool.firstOrNull { it.isFeatured }
                ?: genrePool.firstOrNull()
                ?: basePool.firstOrNull()
        }

    val filteredSearchResults: List<MediaItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return emptyList()
            if (liveSearchResults.isNotEmpty()) return liveSearchResults
            return allMedia.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.genre.contains(q, ignoreCase = true) ||
                    item.releaseYear.toString().contains(q)
            }
        }

    val trendingItems: List<MediaItem>
        get() = liveTrending.ifEmpty {
            allMedia.filter { it.isTrending }.ifEmpty { allMedia.take(10) }
        }

    val topRatedMovies: List<MediaItem>
        get() = liveTopMovies.ifEmpty {
            allMovies.sortedByDescending { it.rating }
        }

    val popularMovies: List<MediaItem>
        get() = livePopularMovies.ifEmpty { allMovies }

    val nowPlayingMovies: List<MediaItem>
        get() = liveNowPlayingMovies.ifEmpty {
            allMovies.filter { it.isTrending || it.releaseYear >= 2024 }
        }

    val popularTvSeries: List<MediaItem>
        get() = livePopularTv.ifEmpty { allTvShows }

    val topRatedTvSeries: List<MediaItem>
        get() = liveTopRatedTv.ifEmpty {
            allTvShows.sortedByDescending { it.rating }
        }

    val myListItems: List<MediaItem>
        get() = allMedia.filter { watchlistIds.contains(it.id) }

    val activeGenreItems: List<MediaItem>
        get() {
            val base = when (selectedCategory) {
                NavCategory.MOVIES -> allMovies
                NavCategory.TV_SHOWS -> allTvShows
                NavCategory.MY_LIST -> myListItems
                NavCategory.HOME -> allMedia
            }.distinctBy { it.id }
            return if (selectedGenre == StreamingGenre.ALL) {
                base
            } else {
                val discovered = when (selectedCategory) {
                    NavCategory.MOVIES -> liveGenreMovies[selectedGenre].orEmpty()
                    NavCategory.TV_SHOWS -> liveGenreTv[selectedGenre].orEmpty()
                    NavCategory.HOME -> interleaveLists(
                        liveGenreMovies[selectedGenre].orEmpty(),
                        liveGenreTv[selectedGenre].orEmpty(),
                    )
                    NavCategory.MY_LIST -> emptyList()
                }
                (discovered + base.filter { it.matchesGenre(selectedGenre) })
                    .distinctBy { it.id }
            }
        }

    val availableGenres: List<StreamingGenre>
        get() {
            val base = when (selectedCategory) {
                NavCategory.MOVIES -> allMovies
                NavCategory.TV_SHOWS -> allTvShows
                NavCategory.MY_LIST -> myListItems
                NavCategory.HOME -> allMedia
            }
            val populated = StreamingGenre.entries.filter { genre ->
                if (genre == StreamingGenre.ALL) {
                    true
                } else {
                    val hasDiscovered = when (selectedCategory) {
                        NavCategory.MOVIES -> liveGenreMovies[genre].orEmpty().isNotEmpty()
                        NavCategory.TV_SHOWS -> liveGenreTv[genre].orEmpty().isNotEmpty()
                        NavCategory.HOME -> liveGenreMovies[genre].orEmpty().isNotEmpty() ||
                            liveGenreTv[genre].orEmpty().isNotEmpty()
                        NavCategory.MY_LIST -> false
                    }
                    hasDiscovered || base.any { it.matchesGenre(genre) }
                }
            }
            return populated.ifEmpty { listOf(StreamingGenre.ALL) }
        }

    val browseSections: List<MediaSection>
        get() = when (selectedCategory) {
            NavCategory.HOME -> buildHomeSections()
            NavCategory.MOVIES -> buildMovieSections()
            NavCategory.TV_SHOWS -> buildTvSections()
            NavCategory.MY_LIST -> emptyList()
        }

    private fun buildHomeSections(): List<MediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matchingMovies = (liveGenreMovies[selectedGenre].orEmpty() +
                allMovies.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            val matchingTv = (liveGenreTv[selectedGenre].orEmpty() +
                allTvShows.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            return buildList {
                if (matchingMovies.isNotEmpty()) {
                    add(MediaSection("genre_movies_${selectedGenre.name}", "${selectedGenre.label} Movies", matchingMovies))
                }
                if (matchingTv.isNotEmpty()) {
                    add(MediaSection("genre_tv_${selectedGenre.name}", "${selectedGenre.label} TV Shows", matchingTv))
                }
            }
        }

        val usedIds = mutableSetOf<String>()
        fun prioritizeFresh(candidates: List<MediaItem>): List<MediaItem> {
            val deduped = candidates.distinctBy { it.id }
            val fresh = deduped.filter { it.id !in usedIds }
            fresh.take(8).forEach { usedIds.add(it.id) }
            val freshIds = fresh.mapTo(HashSet(fresh.size)) { it.id }
            val remainder = deduped.filter { it.id !in freshIds }
            return fresh + remainder
        }

        return buildList {
            if (watchedItems.isNotEmpty()) {
                val watchedRow = watchedItems.distinctBy { it.id }
                watchedRow.forEach { usedIds.add(it.id) }
                add(MediaSection("home_continue_watching", "Continue Watching", watchedRow))
            }

            val topTen = trendingItems.distinctBy { it.id }.filter { it.id !in usedIds }.take(10)
            if (topTen.isNotEmpty()) {
                topTen.forEach { usedIds.add(it.id) }
                add(MediaSection("home_top_10", "Top 10 Today", topTen, isTopTen = true, canLoadMore = false))
            }

            val orderedPopularMovies = prioritizeFresh(popularMovies)
            if (orderedPopularMovies.isNotEmpty()) {
                add(MediaSection("home_popular_movies", "Popular Movies", orderedPopularMovies, canLoadMore = true))
            }

            val orderedPopularTv = prioritizeFresh(popularTvSeries)
            if (orderedPopularTv.isNotEmpty()) {
                add(MediaSection("home_popular_tv", "Popular TV Series", orderedPopularTv, canLoadMore = true))
            }

            val orderedNowPlaying = prioritizeFresh(nowPlayingMovies)
            if (orderedNowPlaying.isNotEmpty()) {
                add(MediaSection("home_now_playing", "Now Playing & New Releases", orderedNowPlaying, canLoadMore = true))
            }

            val orderedTopMovies = prioritizeFresh(topRatedMovies)
            if (orderedTopMovies.isNotEmpty()) {
                add(MediaSection("home_top_movies", "Critically Acclaimed Movies", orderedTopMovies, canLoadMore = true))
            }

            val orderedTopTv = prioritizeFresh(topRatedTvSeries)
            if (orderedTopTv.isNotEmpty()) {
                add(MediaSection("home_top_tv", "Binge-Worthy Top TV", orderedTopTv, canLoadMore = true))
            }

            StreamingGenre.entries
                .filter { it != StreamingGenre.ALL }
                .forEach { genre ->
                    val combinedGenrePool = (
                        interleaveLists(
                            liveGenreMovies[genre].orEmpty(),
                            liveGenreTv[genre].orEmpty(),
                        ) + allMedia.filter { it.matchesGenre(genre) }
                        ).distinctBy { it.id }

                    val orderedGenreItems = prioritizeFresh(combinedGenrePool)
                    if (orderedGenreItems.isNotEmpty()) {
                        add(MediaSection("home_genre_${genre.name}", genre.label, orderedGenreItems, canLoadMore = true))
                    }
                }
        }
    }

    private fun buildMovieSections(): List<MediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matching = (liveGenreMovies[selectedGenre].orEmpty() +
                allMovies.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            val topRated = matching.sortedByDescending { it.rating }
            return buildList {
                if (matching.isNotEmpty()) {
                    add(MediaSection("movies_genre_popular_${selectedGenre.name}", "Popular ${selectedGenre.label}", matching, canLoadMore = true))
                }
                if (topRated.size > 4) {
                    val freshTop = topRated.filter { item -> matching.take(6).none { it.id == item.id } }
                    if (freshTop.isNotEmpty()) {
                        add(MediaSection("movies_genre_top_${selectedGenre.name}", "Top Rated ${selectedGenre.label}", freshTop))
                    }
                }
            }
        }

        val usedIds = mutableSetOf<String>()
        fun prioritizeFresh(candidates: List<MediaItem>): List<MediaItem> {
            val deduped = candidates.distinctBy { it.id }
            val fresh = deduped.filter { it.id !in usedIds }
            fresh.take(8).forEach { usedIds.add(it.id) }
            val freshIds = fresh.mapTo(HashSet(fresh.size)) { it.id }
            val remainder = deduped.filter { it.id !in freshIds }
            return fresh + remainder
        }

        return buildList {
            val topTenMovies = popularMovies.ifEmpty { topRatedMovies }.distinctBy { it.id }.take(10)
            if (topTenMovies.isNotEmpty()) {
                topTenMovies.forEach { usedIds.add(it.id) }
                add(MediaSection("movies_top_10", "Top 10 Movies Today", topTenMovies, isTopTen = true, canLoadMore = false))
            }

            val orderedPopular = prioritizeFresh(popularMovies)
            if (orderedPopular.isNotEmpty()) {
                add(MediaSection("movies_popular", "Popular Blockbusters", orderedPopular, canLoadMore = true))
            }

            val orderedNowPlaying = prioritizeFresh(nowPlayingMovies)
            if (orderedNowPlaying.isNotEmpty()) {
                add(MediaSection("movies_now_playing", "Now Playing & New Films", orderedNowPlaying, canLoadMore = true))
            }

            val orderedTopRated = prioritizeFresh(topRatedMovies)
            if (orderedTopRated.isNotEmpty()) {
                add(MediaSection("movies_top_rated", "Top Rated Cinema", orderedTopRated, canLoadMore = true))
            }

            StreamingGenre.entries
                .filter { it != StreamingGenre.ALL }
                .forEach { genre ->
                    val genrePool = (liveGenreMovies[genre].orEmpty() +
                        allMovies.filter { it.matchesGenre(genre) }).distinctBy { it.id }
                    val orderedGenreMovies = prioritizeFresh(genrePool)
                    if (orderedGenreMovies.isNotEmpty()) {
                        add(MediaSection("movies_genre_${genre.name}", "${genre.label} Movies", orderedGenreMovies, canLoadMore = true))
                    }
                }
        }
    }

    private fun buildTvSections(): List<MediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matching = (liveGenreTv[selectedGenre].orEmpty() +
                allTvShows.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            val topRated = matching.sortedByDescending { it.rating }
            return buildList {
                if (matching.isNotEmpty()) {
                    add(MediaSection("tv_genre_popular_${selectedGenre.name}", "Popular ${selectedGenre.label} Series", matching, canLoadMore = true))
                }
                if (topRated.size > 4) {
                    val freshTop = topRated.filter { item -> matching.take(6).none { it.id == item.id } }
                    if (freshTop.isNotEmpty()) {
                        add(MediaSection("tv_genre_top_${selectedGenre.name}", "Top Rated ${selectedGenre.label} Series", freshTop))
                    }
                }
            }
        }

        val usedIds = mutableSetOf<String>()
        fun prioritizeFresh(candidates: List<MediaItem>): List<MediaItem> {
            val deduped = candidates.distinctBy { it.id }
            val fresh = deduped.filter { it.id !in usedIds }
            fresh.take(8).forEach { usedIds.add(it.id) }
            val freshIds = fresh.mapTo(HashSet(fresh.size)) { it.id }
            val remainder = deduped.filter { it.id !in freshIds }
            return fresh + remainder
        }

        return buildList {
            val topTenTv = popularTvSeries.distinctBy { it.id }.take(10)
            if (topTenTv.isNotEmpty()) {
                topTenTv.forEach { usedIds.add(it.id) }
                add(MediaSection("tv_top_10", "Top 10 TV Series Today", topTenTv, isTopTen = true, canLoadMore = false))
            }

            val orderedPopularTv = prioritizeFresh(popularTvSeries)
            if (orderedPopularTv.isNotEmpty()) {
                add(MediaSection("tv_popular", "Popular Series", orderedPopularTv, canLoadMore = true))
            }

            val orderedTopTv = prioritizeFresh(topRatedTvSeries)
            if (orderedTopTv.isNotEmpty()) {
                add(MediaSection("tv_top_rated", "Critically Acclaimed Series", orderedTopTv, canLoadMore = true))
            }

            StreamingGenre.entries
                .filter { it != StreamingGenre.ALL }
                .forEach { genre ->
                    val genrePool = (liveGenreTv[genre].orEmpty() +
                        allTvShows.filter { it.matchesGenre(genre) }).distinctBy { it.id }
                    val orderedGenreTv = prioritizeFresh(genrePool)
                    if (orderedGenreTv.isNotEmpty()) {
                        add(MediaSection("tv_genre_${genre.name}", "${genre.label} Series", orderedGenreTv, canLoadMore = true))
                    }
                }
        }
    }

    private fun interleaveLists(first: List<MediaItem>, second: List<MediaItem>): List<MediaItem> {
        val result = ArrayList<MediaItem>(first.size + second.size)
        val maxLen = maxOf(first.size, second.size)
        for (i in 0 until maxLen) {
            if (i < first.size) result.add(first[i])
            if (i < second.size) result.add(second[i])
        }
        return result
    }
}

class GlobalFlixViewModel(
    private val tmdbRepository: TmdbRepository,
    private val catalogRepository: SupabaseCatalogRepository,
    private val watchlistRepository: WatchlistRepository?,
    private val currentUserId: String?,
    private val catalogCacheStore: CatalogCacheStore? = null,
    private val isLowSpecTv: Boolean = false,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(NavCategory.HOME)
    private val _selectedGenre = MutableStateFlow(StreamingGenre.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _guestWatchlistIds = MutableStateFlow<Set<String>>(emptySet())
    private val _watchedItems = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _catalogItems = MutableStateFlow(FallbackCatalog.items)
    private val _liveTrending = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _liveTopMovies = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _livePopularMovies = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _liveNowPlayingMovies = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _livePopularTv = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _liveTopRatedTv = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _liveGenreMovies = MutableStateFlow<Map<StreamingGenre, List<MediaItem>>>(emptyMap())
    private val _liveGenreTv = MutableStateFlow<Map<StreamingGenre, List<MediaItem>>>(emptyMap())
    private val _liveSearchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isSearchingLive = MutableStateFlow(false)
    private val _catalogSource = MutableStateFlow(CatalogDataSource.PREVIEW_FALLBACK)
    private val _catalogNotice = MutableStateFlow<String?>(null)
    private val _noticeDismissed = MutableStateFlow(false)
    private val _isRefreshing = MutableStateFlow(false)
    private val _isLoadingMore = MutableStateFlow(false)
    private val _exhaustedSections = MutableStateFlow<Set<String>>(emptySet())
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val initialCoreNextPage = if (isLowSpecTv) 3 else 5
    private val initialGenreNextPage = if (isLowSpecTv) 2 else 3
    private var nextMoviePage = initialCoreNextPage
    private var nextTvPage = initialCoreNextPage
    private var nextNowPlayingPage = initialCoreNextPage
    private var nextTopMoviesPage = initialCoreNextPage
    private var nextTopTvPage = initialCoreNextPage
    private val nextGenrePage = mutableMapOf<String, Int>()

    private val _tvSeasonsCache = MutableStateFlow<Map<Long, List<SeasonInfo>>>(emptyMap())
    val tvSeasonsCache: StateFlow<Map<Long, List<SeasonInfo>>> = _tvSeasonsCache.asStateFlow()

    private var searchJob: Job? = null

    private val cloudWatchlistState: StateFlow<WatchlistStreamState> =
        if (!currentUserId.isNullOrBlank() && watchlistRepository != null) {
            watchlistRepository.observeWatchlist(currentUserId)
                .map<List<WatchlistItem>, WatchlistStreamState> { WatchlistStreamState.Synced(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing watchlist", rootError)
                    emit(WatchlistStreamState.Error(rootError.message ?: "Failed to load watchlist"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = WatchlistStreamState.Loading,
                )
        } else {
            MutableStateFlow<WatchlistStreamState>(WatchlistStreamState.Guest).asStateFlow()
        }

    val uiState: StateFlow<GlobalFlixUiState> = combine(
        _catalogItems,
        _selectedCategory,
    ) { items, category ->
        Pair(items, category)
    }.combine(_selectedGenre) { (items, category), genre ->
        Triple(items, category, genre)
    }.combine(_searchQuery) { (items, category, genre), query ->
        class Quad(val items: List<MediaItem>, val category: NavCategory, val genre: StreamingGenre, val query: String)
        Quad(items, category, genre, query)
    }.combine(cloudWatchlistState) { quad, cloudState ->
        GlobalFlixUiState(
            allMedia = quad.items,
            selectedCategory = quad.category,
            selectedGenre = quad.genre,
            searchQuery = quad.query,
            watchlistIds = if (cloudState is WatchlistStreamState.Synced) {
                cloudState.items.map { it.mediaId }.toSet()
            } else {
                emptySet()
            },
            isSignedIn = !currentUserId.isNullOrBlank(),
        )
    }.combine(_watchedItems) { state, watched ->
        state.copy(watchedItems = watched)
    }.combine(_guestWatchlistIds) { state, guestIds ->
        if (state.isSignedIn) state else state.copy(watchlistIds = guestIds)
    }.combine(_liveTrending) { state, trending ->
        state.copy(liveTrending = trending)
    }.combine(_liveTopMovies) { state, movies ->
        state.copy(liveTopMovies = movies)
    }.combine(_livePopularMovies) { state, popularMovies ->
        state.copy(livePopularMovies = popularMovies)
    }.combine(_liveNowPlayingMovies) { state, nowPlaying ->
        state.copy(liveNowPlayingMovies = nowPlaying)
    }.combine(_livePopularTv) { state, tv ->
        state.copy(livePopularTv = tv)
    }.combine(_liveTopRatedTv) { state, topTv ->
        state.copy(liveTopRatedTv = topTv)
    }.combine(_liveGenreMovies) { state, genreMovies ->
        state.copy(liveGenreMovies = genreMovies)
    }.combine(_liveGenreTv) { state, genreTv ->
        state.copy(liveGenreTv = genreTv)
    }.combine(_liveSearchResults) { state, searchResults ->
        state.copy(liveSearchResults = searchResults)
    }.combine(_isSearchingLive) { state, searching ->
        state.copy(isSearchingLive = searching)
    }.combine(_catalogSource) { state, source ->
        state.copy(catalogSource = source)
    }.combine(_catalogNotice) { state, notice ->
        state.copy(catalogNotice = notice)
    }.combine(_noticeDismissed) { state, dismissed ->
        state.copy(noticeDismissed = dismissed)
    }.combine(_isRefreshing) { state, refreshing ->
        state.copy(isRefreshingCatalog = refreshing)
    }.combine(_isLoadingMore) { state, loadingMore ->
        state.copy(isLoadingMore = loadingMore)
    }.combine(_exhaustedSections) { state, exhausted ->
        state.copy(exhaustedSections = exhausted)
    }.combine(_snackbarMessage) { state, msg ->
        state.copy(snackbarMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GlobalFlixUiState(isSignedIn = !currentUserId.isNullOrBlank()),
    )

    init {
        viewModelScope.launch {
            if (!currentUserId.isNullOrBlank() && watchlistRepository != null) {
                runCatching {
                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    db.collection("users").document(currentUserId).collection("watched")
                        .addSnapshotListener { snapshot, _ ->
                            if (snapshot != null) {
                                val items = snapshot.documents.mapNotNull { doc ->
                                    val id = doc.getString("mediaId") ?: return@mapNotNull null
                                    val title = doc.getString("title") ?: "Untitled"
                                    val typeStr = doc.getString("mediaType") ?: "movie"
                                    val posterUrl = doc.getString("posterUrl") ?: ""
                                    val rating = doc.getDouble("rating") ?: 0.0
                                    val releaseYear = doc.getLong("releaseYear")?.toInt() ?: 2024
                                    val genre = doc.getString("genre") ?: "Drama"
                                    val tmdbId = doc.getLong("tmdbId") ?: 0L
                                    MediaItem(
                                        id = id,
                                        tmdbId = tmdbId,
                                        title = title,
                                        type = if (typeStr == "tv") MediaType.TV else MediaType.MOVIE,
                                        posterUrl = posterUrl,
                                        backdropUrl = posterUrl,
                                        rating = rating,
                                        releaseYear = releaseYear,
                                        genre = genre,
                                        description = title,
                                    )
                                }
                                _watchedItems.value = items
                            }
                        }
                }
            }
            val cached = catalogCacheStore?.load()
            if (cached != null) {
                applyLiveBundle(cached, preserveGenreMaps = false)
            }
            refreshCatalog(isUserRetry = false, hasCachedPreview = cached != null)
        }
    }

    fun recordWatched(media: MediaItem) {
        val uid = currentUserId
        if (!uid.isNullOrBlank() && watchlistRepository != null) {
            viewModelScope.launch {
                watchlistRepository.recordWatchedMovie(uid, media)
            }
        }
        _watchedItems.update { current ->
            (listOf(media) + current.filter { it.id != media.id }).take(20)
        }
    }

    private fun applyLiveBundle(bundle: TmdbCatalogBundle, preserveGenreMaps: Boolean) {
        _liveTrending.value = bundle.trending
        _liveTopMovies.value = bundle.topRatedMovies
        _livePopularMovies.value = bundle.popularMovies
        _liveNowPlayingMovies.value = bundle.nowPlayingMovies
        _livePopularTv.value = bundle.popularTv
        _liveTopRatedTv.value = bundle.topRatedTv
        if (!preserveGenreMaps || bundle.genreMovies.isNotEmpty()) {
            _liveGenreMovies.value = bundle.genreMovies
        }
        if (!preserveGenreMaps || bundle.genreTv.isNotEmpty()) {
            _liveGenreTv.value = bundle.genreTv
        }
        _catalogItems.value = bundle.mergedAll
        _catalogSource.value = CatalogDataSource.LIVE_SUPABASE
        _catalogNotice.value = null
        _noticeDismissed.value = false
    }

    fun refreshCatalog(isUserRetry: Boolean = false, hasCachedPreview: Boolean = false) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            if (isUserRetry) {
                _catalogNotice.value = "Retrying live TMDB connection…"
            }
            nextMoviePage = initialCoreNextPage
            nextTvPage = initialCoreNextPage
            nextNowPlayingPage = initialCoreNextPage
            nextTopMoviesPage = initialCoreNextPage
            nextTopTvPage = initialCoreNextPage
            nextGenrePage.clear()
            _exhaustedSections.value = emptySet()

            val tmdbResult = tmdbRepository.fetchLiveCatalog(
                onPhase1Ready = { phase1Bundle ->
                    // Show core rows right away if we don't already have cached/live content
                    if (!hasCachedPreview && _liveTrending.value.isEmpty()) {
                        applyLiveBundle(phase1Bundle, preserveGenreMaps = true)
                    }
                },
            )
            when (tmdbResult) {
                is TmdbFetchResult.Success -> {
                    val tmdbBundle = tmdbResult.bundle
                    applyLiveBundle(tmdbBundle, preserveGenreMaps = false)
                    launch { catalogCacheStore?.save(tmdbBundle) }
                    if (isUserRetry) {
                        _snackbarMessage.value = "Connected to live TMDB catalog"
                    }
                }
                is TmdbFetchResult.Failure -> {
                    val alreadyHasLive = _catalogSource.value == CatalogDataSource.LIVE_SUPABASE &&
                        _catalogItems.value.size > FallbackCatalog.items.size
                    if (!alreadyHasLive) {
                        val result = catalogRepository.loadCatalog()
                        _liveTrending.value = emptyList()
                        _liveTopMovies.value = emptyList()
                        _livePopularMovies.value = emptyList()
                        _liveNowPlayingMovies.value = emptyList()
                        _livePopularTv.value = emptyList()
                        _liveTopRatedTv.value = emptyList()
                        _liveGenreMovies.value = emptyMap()
                        _liveGenreTv.value = emptyMap()
                        _catalogItems.value = result.items.distinctBy { it.id }
                        _catalogSource.value = result.source
                        _catalogNotice.value =
                            "Live TMDB unavailable (${tmdbResult.reason}) • Showing fallback catalog"
                        _noticeDismissed.value = false
                    }
                    if (isUserRetry) {
                        _snackbarMessage.value = "Retry failed: ${tmdbResult.reason.take(90)}"
                    }
                }
            }
            if (_selectedGenre.value != StreamingGenre.ALL &&
                _selectedGenre.value !in uiState.value.availableGenres
            ) {
                _selectedGenre.value = StreamingGenre.ALL
            }
            _isRefreshing.value = false
        }
    }

    fun loadMoreCatalog(type: MediaType? = null) {
        if (_isLoadingMore.value || !tmdbRepository.isConfigured) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            val fetched = when (type) {
                MediaType.MOVIE -> {
                    val items = tmdbRepository.fetchCatalogPage(MediaType.MOVIE, nextMoviePage)
                    if (items.isNotEmpty()) nextMoviePage++
                    items
                }
                MediaType.TV -> {
                    val items = tmdbRepository.fetchCatalogPage(MediaType.TV, nextTvPage)
                    if (items.isNotEmpty()) nextTvPage++
                    items
                }
                null -> {
                    val movies = tmdbRepository.fetchCatalogPage(MediaType.MOVIE, nextMoviePage)
                    val tv = tmdbRepository.fetchCatalogPage(MediaType.TV, nextTvPage)
                    if (movies.isNotEmpty()) nextMoviePage++
                    if (tv.isNotEmpty()) nextTvPage++
                    movies + tv
                }
            }
            if (fetched.isNotEmpty()) {
                _catalogItems.update { current ->
                    val map = current.associateBy { it.id }.toMutableMap()
                    fetched.forEach { map.putIfAbsent(it.id, it) }
                    map.values.toList()
                }
            }
            _isLoadingMore.value = false
        }
    }

    fun loadMoreForSection(sectionId: String) {
        if (_isLoadingMore.value || !tmdbRepository.isConfigured) return
        if (sectionId in _exhaustedSections.value) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            val fetched: List<MediaItem> = when {
                sectionId == "home_popular_movies" || sectionId == "movies_popular" -> {
                    val items = tmdbRepository.fetchEndpointPage("/movie/popular", MediaType.MOVIE, nextMoviePage)
                    if (items.isNotEmpty()) {
                        nextMoviePage++
                        _livePopularMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                sectionId == "home_now_playing" || sectionId == "movies_now_playing" -> {
                    val items = tmdbRepository.fetchEndpointPage(
                        "/movie/now_playing",
                        MediaType.MOVIE,
                        nextNowPlayingPage,
                        isTrending = true,
                    )
                    if (items.isNotEmpty()) {
                        nextNowPlayingPage++
                        _liveNowPlayingMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                sectionId == "home_top_movies" || sectionId == "movies_top_rated" -> {
                    val items = tmdbRepository.fetchEndpointPage("/movie/top_rated", MediaType.MOVIE, nextTopMoviesPage)
                    if (items.isNotEmpty()) {
                        nextTopMoviesPage++
                        _liveTopMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                sectionId == "home_popular_tv" || sectionId == "tv_popular" -> {
                    val items = tmdbRepository.fetchEndpointPage("/tv/popular", MediaType.TV, nextTvPage)
                    if (items.isNotEmpty()) {
                        nextTvPage++
                        _livePopularTv.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                sectionId == "home_top_tv" || sectionId == "tv_top_rated" -> {
                    val items = tmdbRepository.fetchEndpointPage("/tv/top_rated", MediaType.TV, nextTopTvPage)
                    if (items.isNotEmpty()) {
                        nextTopTvPage++
                        _liveTopRatedTv.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                else -> {
                    val genre = parseGenreFromSectionId(sectionId)
                    if (genre == null) {
                        emptyList()
                    } else {
                        val mediaType: MediaType? = when {
                            sectionId.startsWith("movies_genre_") || sectionId.startsWith("genre_movies_") -> MediaType.MOVIE
                            sectionId.startsWith("tv_genre_") || sectionId.startsWith("genre_tv_") -> MediaType.TV
                            else -> null
                        }
                        val key = "${mediaType?.name ?: "ALL"}_${genre.name}"
                        val page = nextGenrePage[key] ?: initialGenreNextPage
                        val items = tmdbRepository.fetchGenrePage(genre, mediaType, page)
                        if (items.isNotEmpty()) {
                            nextGenrePage[key] = page + 1
                            val movies = items.filter { it.type == MediaType.MOVIE }
                            val tv = items.filter { it.type == MediaType.TV }
                            if (movies.isNotEmpty()) {
                                _liveGenreMovies.update { map ->
                                    val updated = (map[genre].orEmpty() + movies).distinctBy { it.id }
                                    map + (genre to updated)
                                }
                            }
                            if (tv.isNotEmpty()) {
                                _liveGenreTv.update { map ->
                                    val updated = (map[genre].orEmpty() + tv).distinctBy { it.id }
                                    map + (genre to updated)
                                }
                            }
                        }
                        items
                    }
                }
            }

            if (fetched.isNotEmpty()) {
                _catalogItems.update { current ->
                    val map = current.associateBy { it.id }.toMutableMap()
                    fetched.forEach { map.putIfAbsent(it.id, it) }
                    map.values.toList()
                }
            } else {
                _exhaustedSections.update { it + sectionId }
            }
            _isLoadingMore.value = false
        }
    }

    private fun parseGenreFromSectionId(sectionId: String): StreamingGenre? {
        val prefixes = listOf(
            "home_genre_",
            "genre_movies_",
            "genre_tv_",
            "movies_genre_popular_",
            "movies_genre_",
            "tv_genre_popular_",
            "tv_genre_",
        )
        val matchedPrefix = prefixes.firstOrNull { sectionId.startsWith(it) } ?: return null
        val genreName = sectionId.removePrefix(matchedPrefix)
        return StreamingGenre.entries.firstOrNull { it.name == genreName }
    }

    fun selectCategory(category: NavCategory) {
        _selectedCategory.value = category
        _selectedGenre.value = StreamingGenre.ALL
    }

    fun selectGenre(genre: StreamingGenre) {
        _selectedGenre.value = genre
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !tmdbRepository.isConfigured) {
            _liveSearchResults.value = emptyList()
            _isSearchingLive.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearchingLive.value = true
            delay(300)
            val results = tmdbRepository.searchMedia(trimmed)
            _liveSearchResults.value = results
            if (results.isNotEmpty()) {
                _catalogItems.update { current ->
                    val map = current.associateBy { it.id }.toMutableMap()
                    results.forEach { map.putIfAbsent(it.id, it) }
                    map.values.toList()
                }
            }
            _isSearchingLive.value = false
        }
    }

    fun loadTvSeasonsIfNeeded(media: MediaItem) {
        if (media.type != MediaType.TV || !tmdbRepository.isConfigured) return
        if (_tvSeasonsCache.value.containsKey(media.tmdbId)) return
        viewModelScope.launch {
            val seasons = tmdbRepository.fetchTvSeasons(media.tmdbId)
            if (seasons.isNotEmpty()) {
                _tvSeasonsCache.update { it + (media.tmdbId to seasons) }
            }
        }
    }

    fun loadSeasonEpisodes(tmdbId: Long, seasonNumber: Int) {
        if (!tmdbRepository.isConfigured) return
        val existingSeasons = _tvSeasonsCache.value[tmdbId].orEmpty()
        val target = existingSeasons.firstOrNull { it.seasonNumber == seasonNumber }
        if (target != null && target.episodeTitles.isNotEmpty()) return
        viewModelScope.launch {
            val titles = tmdbRepository.fetchSeasonEpisodes(tmdbId, seasonNumber)
            if (titles.isNotEmpty()) {
                _tvSeasonsCache.update { cache ->
                    val updated = cache[tmdbId].orEmpty().map { season ->
                        if (season.seasonNumber == seasonNumber) {
                            season.copy(
                                episodeCount = maxOf(season.episodeCount, titles.size),
                                episodeTitles = titles,
                            )
                        } else {
                            season
                        }
                    }
                    cache + (tmdbId to updated)
                }
            }
        }
    }

    fun dismissNotice() {
        _noticeDismissed.value = true
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun toggleWatchlist(media: MediaItem) {
        val currentlySaved = uiState.value.watchlistIds.contains(media.id)
        val uid = currentUserId
        if (uid.isNullOrBlank() || watchlistRepository == null) {
            _guestWatchlistIds.update { ids ->
                if (currentlySaved) ids - media.id else ids + media.id
            }
            _snackbarMessage.value = if (currentlySaved) {
                "Removed \"${media.title}\" from preview watchlist"
            } else {
                "Added \"${media.title}\" • Sign in with Google to sync"
            }
            return
        }

        viewModelScope.launch {
            val result = watchlistRepository.toggleWatchlist(uid, media, currentlySaved)
            result.onSuccess { added ->
                catalogRepository.syncWatchlistEntryToSupabase(uid, media.id, remove = !added)
                _snackbarMessage.value = if (added) {
                    "Added \"${media.title}\" to My Watchlist"
                } else {
                    "Removed \"${media.title}\" from My Watchlist"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update watchlist"
            }
        }
    }

    fun findMediaById(mediaId: String): MediaItem? {
        return uiState.value.allMedia.firstOrNull { it.id == mediaId }
            ?: uiState.value.liveSearchResults.firstOrNull { it.id == mediaId }
            ?: FallbackCatalog.items.firstOrNull { it.id == mediaId }
    }

    private companion object {
        const val TAG = "GlobalFlixVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
