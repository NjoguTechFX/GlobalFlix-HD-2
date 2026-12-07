package com.example.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogCacheStore
import com.example.data.CatalogDataSource
import com.example.data.FallbackCatalog
import com.example.data.SupabaseCatalogRepository
import com.example.data.TmdbCatalogBundle
import com.example.data.TmdbFetchResult
import com.example.data.TmdbRepository
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.example.model.StreamingGenre
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TvNavTab(val label: String) {
    SEARCH("Search"),
    HOME("Home"),
    MOVIES("Movies"),
    TV_SHOWS("TV Shows"),
    MY_LIST("My List"),
}

data class TvMediaSection(
    val id: String,
    val title: String,
    val items: List<MediaItem>,
    val isTopTen: Boolean = false,
    val canLoadMore: Boolean = false,
)

data class TvUiState(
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
    val selectedTab: TvNavTab = TvNavTab.HOME,
    val selectedGenre: StreamingGenre = StreamingGenre.ALL,
    val searchQuery: String = "",
    val watchlistIds: Set<String> = emptySet(),
    val catalogSource: CatalogDataSource = CatalogDataSource.PREVIEW_FALLBACK,
    val statusNotice: String? = null,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val exhaustedSections: Set<String> = emptySet(),
    val toastMessage: String? = null,
    val watchedProgress: List<TvWatchedProgress> = emptyList(),
) {
    val watchedItems: List<MediaItem>
        get() = watchedProgress.map { it.media }

    val allMovies: List<MediaItem>
        get() = allMedia.filter { it.type == MediaType.MOVIE }

    val allTvShows: List<MediaItem>
        get() = allMedia.filter { it.type == MediaType.TV }

    val trendingItems: List<MediaItem>
        get() = liveTrending.ifEmpty {
            allMedia.filter { it.isTrending }.ifEmpty { allMedia.take(10) }
        }

    val topRatedMovies: List<MediaItem>
        get() = liveTopMovies.ifEmpty { allMovies.sortedByDescending { it.rating } }

    val popularMovies: List<MediaItem>
        get() = livePopularMovies.ifEmpty { allMovies }

    val nowPlayingMovies: List<MediaItem>
        get() = liveNowPlayingMovies.ifEmpty {
            allMovies.filter { it.isTrending || it.releaseYear >= 2024 }
        }

    val popularTvSeries: List<MediaItem>
        get() = livePopularTv.ifEmpty { allTvShows }

    val topRatedTvSeries: List<MediaItem>
        get() = liveTopRatedTv.ifEmpty { allTvShows.sortedByDescending { it.rating } }

    val myListItems: List<MediaItem>
        get() = allMedia.filter { it.id in watchlistIds }

    val heroItem: MediaItem?
        get() {
            val basePool = when (selectedTab) {
                TvNavTab.MOVIES -> popularMovies.ifEmpty { topRatedMovies }
                TvNavTab.TV_SHOWS -> popularTvSeries
                TvNavTab.MY_LIST -> myListItems.ifEmpty { trendingItems }
                else -> trendingItems.ifEmpty { allMedia }
            }
            val genrePool = if (selectedGenre == StreamingGenre.ALL) {
                basePool
            } else {
                basePool.filter { it.matchesGenre(selectedGenre) }
                    .ifEmpty { allMedia.filter { it.matchesGenre(selectedGenre) } }
            }
            return genrePool.firstOrNull { it.isFeatured }
                ?: genrePool.firstOrNull()
                ?: basePool.firstOrNull()
        }

    val filteredSearchResults: List<MediaItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return trendingItems.take(15)
            if (liveSearchResults.isNotEmpty()) return liveSearchResults
            return allMedia.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.genre.contains(q, ignoreCase = true) ||
                    item.releaseYear.toString().contains(q)
            }
        }

    val availableGenres: List<StreamingGenre>
        get() = StreamingGenre.entries.filter { genre ->
            genre == StreamingGenre.ALL ||
                liveGenreMovies[genre].orEmpty().isNotEmpty() ||
                liveGenreTv[genre].orEmpty().isNotEmpty() ||
                allMedia.any { it.matchesGenre(genre) }
        }

    val browseSections: List<TvMediaSection>
        get() = when (selectedTab) {
            TvNavTab.HOME -> buildHomeSections()
            TvNavTab.MOVIES -> buildMovieSections()
            TvNavTab.TV_SHOWS -> buildTvSections()
            TvNavTab.MY_LIST, TvNavTab.SEARCH -> emptyList()
        }

    private fun buildHomeSections(): List<TvMediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matchingMovies = (liveGenreMovies[selectedGenre].orEmpty() +
                allMovies.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            val matchingTv = (liveGenreTv[selectedGenre].orEmpty() +
                allTvShows.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            return buildList {
                if (matchingMovies.isNotEmpty()) {
                    add(TvMediaSection("genre_movies_${selectedGenre.name}", "${selectedGenre.label} Movies", matchingMovies, canLoadMore = true))
                }
                if (matchingTv.isNotEmpty()) {
                    add(TvMediaSection("genre_tv_${selectedGenre.name}", "${selectedGenre.label} TV Shows", matchingTv, canLoadMore = true))
                }
            }
        }

        val usedIds = mutableSetOf<String>()
        fun prioritizeFresh(candidates: List<MediaItem>): List<MediaItem> {
            val deduped = candidates.distinctBy { it.id }
            val fresh = deduped.filter { it.id !in usedIds }
            fresh.take(8).forEach { usedIds.add(it.id) }
            val freshIds = fresh.mapTo(HashSet(fresh.size)) { it.id }
            return fresh + deduped.filter { it.id !in freshIds }
        }

        return buildList {
            if (watchedItems.isNotEmpty()) {
                val watchedRow = watchedItems.distinctBy { it.id }
                watchedRow.forEach { usedIds.add(it.id) }
                add(TvMediaSection("home_continue_watching", "Continue Watching", watchedRow))
            }
            val popMovies = prioritizeFresh(popularMovies)
            if (popMovies.isNotEmpty()) {
                add(TvMediaSection("home_popular_movies", "Popular Movies", popMovies, canLoadMore = true))
            }
            val popTv = prioritizeFresh(popularTvSeries)
            if (popTv.isNotEmpty()) {
                add(TvMediaSection("home_popular_tv", "Popular TV Series", popTv, canLoadMore = true))
            }
            val nowPlaying = prioritizeFresh(nowPlayingMovies)
            if (nowPlaying.isNotEmpty()) {
                add(TvMediaSection("home_now_playing", "Now Playing & New Releases", nowPlaying, canLoadMore = true))
            }
            val topMovies = prioritizeFresh(topRatedMovies)
            if (topMovies.isNotEmpty()) {
                add(TvMediaSection("home_top_movies", "Critically Acclaimed Movies", topMovies, canLoadMore = true))
            }
            val topTv = prioritizeFresh(topRatedTvSeries)
            if (topTv.isNotEmpty()) {
                add(TvMediaSection("home_top_tv", "Binge-Worthy Top TV", topTv, canLoadMore = true))
            }
            StreamingGenre.entries.filter { it != StreamingGenre.ALL }.forEach { genre ->
                val pool = (interleaveLists(
                    liveGenreMovies[genre].orEmpty(),
                    liveGenreTv[genre].orEmpty(),
                ) + allMedia.filter { it.matchesGenre(genre) }).distinctBy { it.id }
                val ordered = prioritizeFresh(pool)
                if (ordered.isNotEmpty()) {
                    add(TvMediaSection("home_genre_${genre.name}", genre.label, ordered, canLoadMore = true))
                }
            }
        }
    }

    private fun buildMovieSections(): List<TvMediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matching = (liveGenreMovies[selectedGenre].orEmpty() +
                allMovies.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            return if (matching.isNotEmpty()) {
                listOf(TvMediaSection("movies_genre_${selectedGenre.name}", "${selectedGenre.label} Movies", matching, canLoadMore = true))
            } else {
                emptyList()
            }
        }
        return buildList {
            val watchedMovies = watchedItems.filter { it.type == MediaType.MOVIE }.distinctBy { it.id }
            if (watchedMovies.isNotEmpty()) {
                add(TvMediaSection("movies_continue_watching", "Continue Watching", watchedMovies))
            }
            if (popularMovies.isNotEmpty()) add(TvMediaSection("movies_popular", "Popular Blockbusters", popularMovies, canLoadMore = true))
            if (nowPlayingMovies.isNotEmpty()) add(TvMediaSection("movies_now_playing", "Now Playing & New Films", nowPlayingMovies, canLoadMore = true))
            if (topRatedMovies.isNotEmpty()) add(TvMediaSection("movies_top_rated", "Top Rated Cinema", topRatedMovies, canLoadMore = true))
            StreamingGenre.entries.filter { it != StreamingGenre.ALL }.forEach { genre ->
                val pool = (liveGenreMovies[genre].orEmpty() + allMovies.filter { it.matchesGenre(genre) }).distinctBy { it.id }
                if (pool.isNotEmpty()) add(TvMediaSection("movies_genre_${genre.name}", "${genre.label} Movies", pool, canLoadMore = true))
            }
        }
    }

    private fun buildTvSections(): List<TvMediaSection> {
        if (selectedGenre != StreamingGenre.ALL) {
            val matching = (liveGenreTv[selectedGenre].orEmpty() +
                allTvShows.filter { it.matchesGenre(selectedGenre) }).distinctBy { it.id }
            return if (matching.isNotEmpty()) {
                listOf(TvMediaSection("tv_genre_${selectedGenre.name}", "${selectedGenre.label} Series", matching, canLoadMore = true))
            } else {
                emptyList()
            }
        }
        return buildList {
            val watchedSeries = watchedItems.filter { it.type == MediaType.TV }.distinctBy { it.id }
            if (watchedSeries.isNotEmpty()) {
                add(TvMediaSection("tv_continue_watching", "Continue Watching", watchedSeries))
            }
            if (popularTvSeries.isNotEmpty()) add(TvMediaSection("tv_popular", "Popular Series", popularTvSeries, canLoadMore = true))
            if (topRatedTvSeries.isNotEmpty()) add(TvMediaSection("tv_top_rated", "Critically Acclaimed Series", topRatedTvSeries, canLoadMore = true))
            StreamingGenre.entries.filter { it != StreamingGenre.ALL }.forEach { genre ->
                val pool = (liveGenreTv[genre].orEmpty() + allTvShows.filter { it.matchesGenre(genre) }).distinctBy { it.id }
                if (pool.isNotEmpty()) add(TvMediaSection("tv_genre_${genre.name}", "${genre.label} Series", pool, canLoadMore = true))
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

class TvViewModel(
    private val tmdbRepository: TmdbRepository,
    private val catalogRepository: SupabaseCatalogRepository,
    private val catalogCacheStore: CatalogCacheStore,
    private val watchlistStore: TvWatchlistStore,
    private val watchedStore: TvWatchedStore,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(TvNavTab.HOME)
    private val _selectedGenre = MutableStateFlow(StreamingGenre.ALL)
    private val _searchQuery = MutableStateFlow("")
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
    private val _statusNotice = MutableStateFlow<String?>(null)
    private val _isRefreshing = MutableStateFlow(false)
    private val _isLoadingMore = MutableStateFlow(false)
    private val _exhaustedSections = MutableStateFlow<Set<String>>(emptySet())
    private val _toastMessage = MutableStateFlow<String?>(null)

    private var nextMoviePage = 3
    private var nextTvPage = 3
    private var nextNowPlayingPage = 3
    private var nextTopMoviesPage = 3
    private var nextTopTvPage = 3
    private val nextGenrePage = mutableMapOf<String, Int>()
    private var searchJob: Job? = null

    private val _tvSeasonsCache = MutableStateFlow<Map<Long, List<SeasonInfo>>>(emptyMap())
    val tvSeasonsCache: StateFlow<Map<Long, List<SeasonInfo>>> = _tvSeasonsCache.asStateFlow()

    val uiState: StateFlow<TvUiState> = combine(
        _catalogItems,
        _selectedTab,
        _selectedGenre,
        _searchQuery,
        watchlistStore.watchlistIds,
    ) { items, tab, genre, query, watchlistIds ->
        TvUiState(
            allMedia = items,
            selectedTab = tab,
            selectedGenre = genre,
            searchQuery = query,
            watchlistIds = watchlistIds,
        )
    }.combine(watchedStore.watchedProgress) { s, watched ->
        s.copy(watchedProgress = watched)
    }.combine(_liveTrending) { s, v -> s.copy(liveTrending = v) }
        .combine(_liveTopMovies) { s, v -> s.copy(liveTopMovies = v) }
        .combine(_livePopularMovies) { s, v -> s.copy(livePopularMovies = v) }
        .combine(_liveNowPlayingMovies) { s, v -> s.copy(liveNowPlayingMovies = v) }
        .combine(_livePopularTv) { s, v -> s.copy(livePopularTv = v) }
        .combine(_liveTopRatedTv) { s, v -> s.copy(liveTopRatedTv = v) }
        .combine(_liveGenreMovies) { s, v -> s.copy(liveGenreMovies = v) }
        .combine(_liveGenreTv) { s, v -> s.copy(liveGenreTv = v) }
        .combine(_liveSearchResults) { s, v -> s.copy(liveSearchResults = v) }
        .combine(_isSearchingLive) { s, v -> s.copy(isSearchingLive = v) }
        .combine(_catalogSource) { s, v -> s.copy(catalogSource = v) }
        .combine(_statusNotice) { s, v -> s.copy(statusNotice = v) }
        .combine(_isRefreshing) { s, v -> s.copy(isRefreshing = v) }
        .combine(_isLoadingMore) { s, v -> s.copy(isLoadingMore = v) }
        .combine(_exhaustedSections) { s, v -> s.copy(exhaustedSections = v) }
        .combine(_toastMessage) { s, v -> s.copy(toastMessage = v) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = TvUiState(),
        )

    fun getResumeProgress(mediaId: String): TvWatchedProgress? {
        return uiState.value.watchedProgress.firstOrNull { it.media.id == mediaId }
    }

    fun recordWatchedProgress(
        media: MediaItem,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        season: Int = 1,
        episode: Int = 1,
    ) {
        viewModelScope.launch {
            watchedStore.upsertProgress(
                media = media,
                positionMs = positionMs,
                durationMs = durationMs,
                season = season,
                episode = episode,
            )
        }
    }

    init {
        viewModelScope.launch {
            val cached = catalogCacheStore.load()
            if (cached != null) {
                applyLiveBundle(cached, preserveGenreMaps = false)
            }
            refreshCatalog(isUserRetry = false, hasCached = cached != null)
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
        _statusNotice.value = null
    }

    fun refreshCatalog(isUserRetry: Boolean = false, hasCached: Boolean = false) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            nextMoviePage = 3
            nextTvPage = 3
            nextNowPlayingPage = 3
            nextTopMoviesPage = 3
            nextTopTvPage = 3
            nextGenrePage.clear()
            _exhaustedSections.value = emptySet()

            val tmdbResult = tmdbRepository.fetchLiveCatalog(
                onPhase1Ready = { phase1 ->
                    if (!hasCached && _liveTrending.value.isEmpty()) {
                        applyLiveBundle(phase1, preserveGenreMaps = true)
                    }
                },
            )
            when (tmdbResult) {
                is TmdbFetchResult.Success -> {
                    applyLiveBundle(tmdbResult.bundle, preserveGenreMaps = false)
                    launch { catalogCacheStore.save(tmdbResult.bundle) }
                    if (isUserRetry) _toastMessage.value = "Live catalog refreshed"
                }
                is TmdbFetchResult.Failure -> {
                    val alreadyHasLive = _catalogSource.value == CatalogDataSource.LIVE_SUPABASE &&
                        _catalogItems.value.size > FallbackCatalog.items.size
                    if (!alreadyHasLive) {
                        val fallback = catalogRepository.loadCatalog()
                        _catalogItems.value = fallback.items.distinctBy { it.id }
                        _catalogSource.value = fallback.source
                        _statusNotice.value = "Live TMDB unavailable (${tmdbResult.reason.take(80)}) • Preview catalog active"
                    }
                    if (isUserRetry) _toastMessage.value = tmdbResult.reason.take(80)
                }
            }
            _isRefreshing.value = false
        }
    }

    fun loadMoreForSection(sectionId: String) {
        if (_isLoadingMore.value || !tmdbRepository.isConfigured || sectionId in _exhaustedSections.value) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            val fetched: List<MediaItem> = when (sectionId) {
                "home_popular_movies", "movies_popular" -> {
                    val items = tmdbRepository.fetchEndpointPage("/movie/popular", MediaType.MOVIE, nextMoviePage)
                    if (items.isNotEmpty()) {
                        nextMoviePage++
                        _livePopularMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                "home_now_playing", "movies_now_playing" -> {
                    val items = tmdbRepository.fetchEndpointPage("/movie/now_playing", MediaType.MOVIE, nextNowPlayingPage, isTrending = true)
                    if (items.isNotEmpty()) {
                        nextNowPlayingPage++
                        _liveNowPlayingMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                "home_top_movies", "movies_top_rated" -> {
                    val items = tmdbRepository.fetchEndpointPage("/movie/top_rated", MediaType.MOVIE, nextTopMoviesPage)
                    if (items.isNotEmpty()) {
                        nextTopMoviesPage++
                        _liveTopMovies.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                "home_popular_tv", "tv_popular" -> {
                    val items = tmdbRepository.fetchEndpointPage("/tv/popular", MediaType.TV, nextTvPage)
                    if (items.isNotEmpty()) {
                        nextTvPage++
                        _livePopularTv.update { (it + items).distinctBy { m -> m.id } }
                    }
                    items
                }
                "home_top_tv", "tv_top_rated" -> {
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
                        val type = when {
                            sectionId.startsWith("movies_genre_") || sectionId.startsWith("genre_movies_") -> MediaType.MOVIE
                            sectionId.startsWith("tv_genre_") || sectionId.startsWith("genre_tv_") -> MediaType.TV
                            else -> null
                        }
                        val key = "${type?.name ?: "ALL"}_${genre.name}"
                        val page = nextGenrePage[key] ?: 2
                        val items = tmdbRepository.fetchGenrePage(genre, type, page)
                        if (items.isNotEmpty()) {
                            nextGenrePage[key] = page + 1
                            val movies = items.filter { it.type == MediaType.MOVIE }
                            val tv = items.filter { it.type == MediaType.TV }
                            if (movies.isNotEmpty()) {
                                _liveGenreMovies.update { map -> map + (genre to (map[genre].orEmpty() + movies).distinctBy { it.id }) }
                            }
                            if (tv.isNotEmpty()) {
                                _liveGenreTv.update { map -> map + (genre to (map[genre].orEmpty() + tv).distinctBy { it.id }) }
                            }
                        }
                        items
                    }
                }
            }
            if (fetched.isNotEmpty()) {
                _catalogItems.update { current -> (current + fetched).distinctBy { it.id } }
            } else {
                _exhaustedSections.update { it + sectionId }
            }
            _isLoadingMore.value = false
        }
    }

    private fun parseGenreFromSectionId(sectionId: String): StreamingGenre? {
        val prefixes = listOf("home_genre_", "genre_movies_", "genre_tv_", "movies_genre_", "tv_genre_")
        val prefix = prefixes.firstOrNull { sectionId.startsWith(it) } ?: return null
        return StreamingGenre.entries.firstOrNull { it.name == sectionId.removePrefix(prefix) }
    }

    fun selectTab(tab: TvNavTab) {
        _selectedTab.value = tab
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
            delay(320)
            val results = tmdbRepository.searchMedia(trimmed)
            _liveSearchResults.value = results
            if (results.isNotEmpty()) {
                _catalogItems.update { current -> (current + results).distinctBy { it.id } }
            }
            _isSearchingLive.value = false
        }
    }

    fun toggleWatchlist(media: MediaItem) {
        viewModelScope.launch {
            val added = watchlistStore.toggle(media.id)
            _toastMessage.value = if (added) {
                "Added \"${media.title}\" to My List"
            } else {
                "Removed \"${media.title}\" from My List"
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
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
        val existing = _tvSeasonsCache.value[tmdbId].orEmpty().firstOrNull { it.seasonNumber == seasonNumber }
        if (existing != null && existing.episodeTitles.isNotEmpty()) return
        viewModelScope.launch {
            val titles = tmdbRepository.fetchSeasonEpisodes(tmdbId, seasonNumber)
            if (titles.isNotEmpty()) {
                _tvSeasonsCache.update { cache ->
                    val updated = cache[tmdbId].orEmpty().map { s ->
                        if (s.seasonNumber == seasonNumber) {
                            s.copy(episodeCount = maxOf(s.episodeCount, titles.size), episodeTitles = titles)
                        } else {
                            s
                        }
                    }
                    cache + (tmdbId to updated)
                }
            }
        }
    }

    fun findMediaById(mediaId: String): MediaItem? {
        return uiState.value.allMedia.firstOrNull { it.id == mediaId }
            ?: uiState.value.watchedItems.firstOrNull { it.id == mediaId }
            ?: uiState.value.liveSearchResults.firstOrNull { it.id == mediaId }
            ?: FallbackCatalog.items.firstOrNull { it.id == mediaId }
    }
}
