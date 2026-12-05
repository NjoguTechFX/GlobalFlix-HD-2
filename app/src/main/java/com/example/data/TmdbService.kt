package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.example.model.StreamingGenre
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TmdbPagedResponse(
    @Json(name = "results") val results: List<TmdbMediaResult>? = emptyList(),
    @Json(name = "status_message") val statusMessage: String? = null,
    @Json(name = "error") val error: String? = null,
)

@JsonClass(generateAdapter = true)
data class TmdbMediaResult(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "genre_ids") val genreIds: List<Int>? = emptyList(),
    @Json(name = "vote_count") val voteCount: Int? = null,
)

@JsonClass(generateAdapter = true)
data class TmdbTvDetailsResponse(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "number_of_seasons") val numberOfSeasons: Int = 1,
    @Json(name = "seasons") val seasons: List<TmdbSeasonSummary>? = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonSummary(
    @Json(name = "season_number") val seasonNumber: Int = 0,
    @Json(name = "episode_count") val episodeCount: Int = 0,
    @Json(name = "name") val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonDetailsResponse(
    @Json(name = "season_number") val seasonNumber: Int = 1,
    @Json(name = "episodes") val episodes: List<TmdbEpisodeSummary>? = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TmdbEpisodeSummary(
    @Json(name = "episode_number") val episodeNumber: Int = 1,
    @Json(name = "name") val name: String? = null,
)

interface TmdbProxyApi {
    @GET("functions/v1/tmdb-proxy")
    suspend fun getPagedResponse(
        @Query("endpoint") endpoint: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): Response<TmdbPagedResponse>

    @GET("functions/v1/tmdb-proxy")
    suspend fun getPaged(
        @Query("endpoint") endpoint: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): TmdbPagedResponse

    @GET("functions/v1/tmdb-proxy")
    suspend fun discoverByGenre(
        @Query("endpoint") endpoint: String,
        @Query("with_genres") withGenres: String,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): TmdbPagedResponse

    @GET("functions/v1/tmdb-proxy")
    suspend fun searchMulti(
        @Query("endpoint") endpoint: String = "/search/multi",
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
    ): TmdbPagedResponse

    @GET("functions/v1/tmdb-proxy")
    suspend fun getTvDetails(
        @Query("endpoint") endpoint: String,
        @Query("language") language: String = "en-US",
    ): TmdbTvDetailsResponse

    @GET("functions/v1/tmdb-proxy")
    suspend fun getSeasonDetails(
        @Query("endpoint") endpoint: String,
        @Query("language") language: String = "en-US",
    ): TmdbSeasonDetailsResponse
}

data class TmdbCatalogBundle(
    val trending: List<MediaItem>,
    val topRatedMovies: List<MediaItem>,
    val popularMovies: List<MediaItem>,
    val nowPlayingMovies: List<MediaItem>,
    val popularTv: List<MediaItem>,
    val topRatedTv: List<MediaItem>,
    val genreMovies: Map<StreamingGenre, List<MediaItem>> = emptyMap(),
    val genreTv: Map<StreamingGenre, List<MediaItem>> = emptyMap(),
    val mergedAll: List<MediaItem>,
)

sealed interface TmdbFetchResult {
    data class Success(val bundle: TmdbCatalogBundle) : TmdbFetchResult
    data class Failure(val reason: String) : TmdbFetchResult
}

class TmdbRepository(
    private val isLowSpecTv: Boolean = false,
) {
    private val supabaseUrl: String = normalizeSupabaseOrigin(BuildConfig.SUPABASE_URL)
    private val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") &&
            !supabaseUrl.contains("YOUR_", ignoreCase = true) &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseAnonKey.contains("YOUR_", ignoreCase = true)

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val api: TmdbProxyApi by lazy {
        val supabaseHeadersInterceptor = Interceptor { chain ->
            val builder = chain.request().newBuilder()
                .addHeader("apikey", supabaseAnonKey)
                .addHeader("Accept", "application/json")
            if (supabaseAnonKey.startsWith("eyJ")) {
                builder.addHeader("Authorization", "Bearer $supabaseAnonKey")
            }
            chain.proceed(builder.build())
        }

        val dispatcher = Dispatcher().apply {
            maxRequests = if (isLowSpecTv) 12 else 48
            maxRequestsPerHost = if (isLowSpecTv) 4 else 16
        }

        val client = OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(supabaseHeadersInterceptor)
            .build()

        Retrofit.Builder()
            .baseUrl("$supabaseUrl/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TmdbProxyApi::class.java)
    }

    private suspend fun safePaged(endpoint: String, page: Int = 1): Pair<TmdbPagedResponse?, String?> {
        return try {
            val response = api.getPagedResponse(endpoint = endpoint, page = page)
            if (response.isSuccessful) {
                val body = response.body()
                val err = body?.error ?: body?.statusMessage
                if (body?.results.isNullOrEmpty() && !err.isNullOrBlank()) {
                    null to "tmdb-proxy ($endpoint): $err"
                } else {
                    body to null
                }
            } else {
                val errBody = runCatching { response.errorBody()?.string()?.take(180) }.getOrNull().orEmpty()
                val hint = when (response.code()) {
                    401 -> if (errBody.contains("status_message", ignoreCase = true) ||
                        errBody.contains("Invalid API key", ignoreCase = true)
                    ) {
                        "TMDB rejected TMDB_API_KEY in Supabase Secrets: $errBody"
                    } else {
                        "Disable 'Verify JWT' on tmdb-proxy or use legacy eyJ... anon key ($errBody)"
                    }
                    404 -> "Function 'tmdb-proxy' not found on Supabase project"
                    else -> errBody.ifBlank { response.message() }
                }
                null to "HTTP ${response.code()} from tmdb-proxy: $hint"
            }
        } catch (e: Exception) {
            val raw = e.localizedMessage ?: e::class.java.simpleName
            val friendly = if (raw.contains("JSON", ignoreCase = true) ||
                raw.contains("BEGIN_OBJECT", ignoreCase = true) ||
                raw.contains("lenient", ignoreCase = true)
            ) {
                "Invalid JSON from tmdb-proxy (verify Edge Function uses https://api.themoviedb.org/3)"
            } else {
                raw
            }
            null to friendly
        }
    }

    suspend fun fetchLiveCatalog(
        onPhase1Ready: ((TmdbCatalogBundle) -> Unit)? = null,
    ): TmdbFetchResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext TmdbFetchResult.Failure(
                "Missing SUPABASE_URL or SUPABASE_ANON_KEY in AI Studio Secrets",
            )
        }
        try {
            supervisorScope {
                // Phase 1: Grab page 1 of core carousels immediately so UI shows live movies fast
                val trendingP1 = async { safePaged("/trending/all/week", page = 1) }
                val topMoviesP1 = async { safePaged("/movie/top_rated", page = 1) }
                val popularMoviesP1 = async { safePaged("/movie/popular", page = 1) }
                val nowPlayingP1 = async { safePaged("/movie/now_playing", page = 1) }
                val popularTvP1 = async { safePaged("/tv/popular", page = 1) }
                val topTvP1 = async { safePaged("/tv/top_rated", page = 1) }

                val t1 = trendingP1.await()
                val m1 = topMoviesP1.await()
                val pm1 = popularMoviesP1.await()
                val np1 = nowPlayingP1.await()
                val tv1 = popularTvP1.await()
                val ttv1 = topTvP1.await()

                val firstError = listOfNotNull(
                    t1.second,
                    pm1.second,
                    m1.second,
                    tv1.second,
                    np1.second,
                    ttv1.second,
                ).firstOrNull()

                val phase1HasData = listOf(t1.first, m1.first, pm1.first, np1.first, tv1.first, ttv1.first)
                    .any { !it?.results.isNullOrEmpty() }

                if (!phase1HasData) {
                    val reason = firstError ?: "tmdb-proxy returned 0 results"
                    Log.w(TAG, "TMDB Phase 1 failed: $reason")
                    return@supervisorScope TmdbFetchResult.Failure(reason)
                }

                // Emit Phase 1 bundle immediately so low-spec TVs & phones become interactive right away
                if (onPhase1Ready != null) {
                    val p1Trending = t1.first?.results.orEmpty()
                        .filter { (it.mediaType == "movie" || it.mediaType == "tv") && isPlayableRelease(it) }
                        .distinctBy { "${it.mediaType}-${it.id}" }
                        .mapIndexed { idx, item ->
                            val type = if (item.mediaType == "tv") MediaType.TV else MediaType.MOVIE
                            item.toDomain(forcedType = type, isTrending = true, isFeatured = idx == 0)
                        }
                    val p1TopMovies = m1.first?.results.orEmpty().filter { isPlayableRelease(it) }.distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.MOVIE) }
                    val p1PopMovies = pm1.first?.results.orEmpty().filter { isPlayableRelease(it) }.distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.MOVIE) }
                    val p1NowPlaying = np1.first?.results.orEmpty().filter { isPlayableRelease(it) }.distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.MOVIE, isTrending = true) }
                    val p1PopTv = tv1.first?.results.orEmpty().filter { isPlayableRelease(it) }.distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.TV) }
                    val p1TopTv = ttv1.first?.results.orEmpty().filter { isPlayableRelease(it) }.distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.TV) }

                    val p1Merged = mergeItems(
                        p1Trending + p1PopMovies + p1NowPlaying + p1TopMovies + p1PopTv + p1TopTv,
                    )
                    if (p1Merged.isNotEmpty()) {
                        onPhase1Ready(
                            TmdbCatalogBundle(
                                trending = p1Trending,
                                topRatedMovies = p1TopMovies,
                                popularMovies = p1PopMovies,
                                nowPlayingMovies = p1NowPlaying,
                                popularTv = p1PopTv,
                                topRatedTv = p1TopTv,
                                mergedAll = p1Merged,
                            ),
                        )
                    }
                }

                // Phase 2: Load deeper pages & genres (bounded concurrency & fewer eager pages on low-RAM TVs)
                val trendingP2 = async { safePaged("/trending/all/week", page = 2) }
                val topMoviesP2 = async { safePaged("/movie/top_rated", page = 2) }
                val popularMoviesP2 = async { safePaged("/movie/popular", page = 2) }
                val nowPlayingP2 = async { safePaged("/movie/now_playing", page = 2) }
                val popularTvP2 = async { safePaged("/tv/popular", page = 2) }
                val topTvP2 = async { safePaged("/tv/top_rated", page = 2) }

                val topMoviesP3 = if (!isLowSpecTv) async { safePaged("/movie/top_rated", page = 3) } else null
                val topMoviesP4 = if (!isLowSpecTv) async { safePaged("/movie/top_rated", page = 4) } else null
                val popularMoviesP3 = if (!isLowSpecTv) async { safePaged("/movie/popular", page = 3) } else null
                val popularMoviesP4 = if (!isLowSpecTv) async { safePaged("/movie/popular", page = 4) } else null
                val nowPlayingP3 = if (!isLowSpecTv) async { safePaged("/movie/now_playing", page = 3) } else null
                val nowPlayingP4 = if (!isLowSpecTv) async { safePaged("/movie/now_playing", page = 4) } else null
                val popularTvP3 = if (!isLowSpecTv) async { safePaged("/tv/popular", page = 3) } else null
                val popularTvP4 = if (!isLowSpecTv) async { safePaged("/tv/popular", page = 4) } else null
                val topTvP3 = if (!isLowSpecTv) async { safePaged("/tv/top_rated", page = 3) } else null
                val topTvP4 = if (!isLowSpecTv) async { safePaged("/tv/top_rated", page = 4) } else null

                val movieGenreDeferreds = MOVIE_GENRE_IDS.entries.map { (genre, genreId) ->
                    genre to buildList {
                        add(async { runCatching { api.discoverByGenre("/discover/movie", withGenres = genreId, page = 1) }.getOrNull() })
                        if (!isLowSpecTv) {
                            add(async { runCatching { api.discoverByGenre("/discover/movie", withGenres = genreId, page = 2) }.getOrNull() })
                        }
                    }
                }

                val tvGenreDeferreds = TV_GENRE_IDS.entries.map { (genre, genreId) ->
                    genre to buildList {
                        add(async { runCatching { api.discoverByGenre("/discover/tv", withGenres = genreId, page = 1) }.getOrNull() })
                        if (!isLowSpecTv) {
                            add(async { runCatching { api.discoverByGenre("/discover/tv", withGenres = genreId, page = 2) }.getOrNull() })
                        }
                    }
                }

                val t2 = trendingP2.await()
                val m2 = topMoviesP2.await()
                val m3 = topMoviesP3?.await()
                val m4 = topMoviesP4?.await()
                val pm2 = popularMoviesP2.await()
                val pm3 = popularMoviesP3?.await()
                val pm4 = popularMoviesP4?.await()
                val np2 = nowPlayingP2.await()
                val np3 = nowPlayingP3?.await()
                val np4 = nowPlayingP4?.await()
                val tv2 = popularTvP2.await()
                val tv3 = popularTvP3?.await()
                val tv4 = popularTvP4?.await()
                val ttv2 = topTvP2.await()
                val ttv3 = topTvP3?.await()
                val ttv4 = topTvP4?.await()

                val trendingRaw = listOfNotNull(t1.first, t2.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { (it.mediaType == "movie" || it.mediaType == "tv") && isPlayableRelease(it) }
                    .distinctBy { "${it.mediaType}-${it.id}" }

                val trending = trendingRaw.mapIndexed { idx, item ->
                    val type = if (item.mediaType == "tv") MediaType.TV else MediaType.MOVIE
                    item.toDomain(
                        forcedType = type,
                        isTrending = true,
                        isFeatured = idx == 0,
                    )
                }

                val topMovies = listOfNotNull(m1.first, m2.first, m3?.first, m4?.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { isPlayableRelease(it) }
                    .distinctBy { it.id }
                    .map { it.toDomain(forcedType = MediaType.MOVIE) }

                val popularMovies = listOfNotNull(pm1.first, pm2.first, pm3?.first, pm4?.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { isPlayableRelease(it) }
                    .distinctBy { it.id }
                    .map { it.toDomain(forcedType = MediaType.MOVIE) }

                val nowPlayingMovies = listOfNotNull(np1.first, np2.first, np3?.first, np4?.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { isPlayableRelease(it) }
                    .distinctBy { it.id }
                    .map { it.toDomain(forcedType = MediaType.MOVIE, isTrending = true) }

                val popularTv = listOfNotNull(tv1.first, tv2.first, tv3?.first, tv4?.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { isPlayableRelease(it) }
                    .distinctBy { it.id }
                    .map { it.toDomain(forcedType = MediaType.TV) }

                val topRatedTv = listOfNotNull(ttv1.first, ttv2.first, ttv3?.first, ttv4?.first)
                    .flatMap { it.results.orEmpty() }
                    .filter { isPlayableRelease(it) }
                    .distinctBy { it.id }
                    .map { it.toDomain(forcedType = MediaType.TV) }

                val genreMoviesMap = linkedMapOf<StreamingGenre, List<MediaItem>>()
                movieGenreDeferreds.forEach { (genre, deferredPages) ->
                    val list = deferredPages
                        .flatMap { it.await()?.results.orEmpty() }
                        .filter { isPlayableRelease(it) }
                        .distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.MOVIE) }
                    if (list.isNotEmpty()) {
                        genreMoviesMap[genre] = list
                    }
                }

                val genreTvMap = linkedMapOf<StreamingGenre, List<MediaItem>>()
                tvGenreDeferreds.forEach { (genre, deferredPages) ->
                    val list = deferredPages
                        .flatMap { it.await()?.results.orEmpty() }
                        .filter { isPlayableRelease(it) }
                        .distinctBy { it.id }
                        .map { it.toDomain(forcedType = MediaType.TV) }
                    if (list.isNotEmpty()) {
                        genreTvMap[genre] = list
                    }
                }

                val mergedList = mergeItems(
                    trending + popularMovies + nowPlayingMovies + topMovies +
                        popularTv + topRatedTv +
                        genreMoviesMap.values.flatten() +
                        genreTvMap.values.flatten(),
                )

                if (mergedList.isEmpty()) {
                    return@supervisorScope TmdbFetchResult.Failure(
                        firstError ?: "tmdb-proxy returned 0 results",
                    )
                }

                TmdbFetchResult.Success(
                    TmdbCatalogBundle(
                        trending = trending,
                        topRatedMovies = topMovies,
                        popularMovies = popularMovies.ifEmpty {
                            mergedList.filter { it.type == MediaType.MOVIE }
                        },
                        nowPlayingMovies = nowPlayingMovies,
                        popularTv = popularTv,
                        topRatedTv = topRatedTv.ifEmpty {
                            mergedList.filter { it.type == MediaType.TV }.sortedByDescending { it.rating }
                        },
                        genreMovies = genreMoviesMap,
                        genreTv = genreTvMap,
                        mergedAll = mergedList,
                    ),
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "TMDB proxy fetch failed; falling back: ${e.message}", e)
            TmdbFetchResult.Failure(e.localizedMessage ?: "TMDB proxy request failed")
        }
    }

    private fun mergeItems(items: List<MediaItem>): List<MediaItem> {
        val mergedMap = linkedMapOf<String, MediaItem>()
        items.forEach { media ->
            val existing = mergedMap[media.id]
            if (existing == null) {
                mergedMap[media.id] = media
            } else {
                mergedMap[media.id] = existing.copy(
                    isTrending = existing.isTrending || media.isTrending,
                    isFeatured = existing.isFeatured || media.isFeatured,
                    genres = (existing.genres + media.genres).distinct(),
                )
            }
        }
        return mergedMap.values.toList()
    }

    suspend fun fetchCatalogPage(type: MediaType, page: Int): List<MediaItem> = withContext(Dispatchers.IO) {
        if (!isConfigured || page < 1) return@withContext emptyList()
        val endpoint = if (type == MediaType.MOVIE) "/movie/popular" else "/tv/popular"
        val fallbackEndpoint = if (type == MediaType.MOVIE) "/movie/top_rated" else "/tv/popular"
        val primary = runCatching { api.getPaged(endpoint = endpoint, page = page) }.getOrNull()
        val results = primary?.results?.takeIf { it.isNotEmpty() }
            ?: runCatching { api.getPaged(endpoint = fallbackEndpoint, page = page) }.getOrNull()?.results
            ?: emptyList()
        results
            .filter { isPlayableRelease(it) }
            .map { it.toDomain(forcedType = type) }
    }

    suspend fun fetchEndpointPage(
        endpoint: String,
        type: MediaType,
        page: Int,
        isTrending: Boolean = false,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        if (!isConfigured || page < 1) return@withContext emptyList()
        val res = runCatching { api.getPaged(endpoint = endpoint, page = page) }.getOrNull()
        res?.results.orEmpty()
            .filter { isPlayableRelease(it) }
            .distinctBy { it.id }
            .map { it.toDomain(forcedType = type, isTrending = isTrending) }
    }

    suspend fun fetchGenrePage(
        genre: StreamingGenre,
        type: MediaType?,
        page: Int,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        if (!isConfigured || page < 1 || genre == StreamingGenre.ALL) return@withContext emptyList()
        supervisorScope {
            val movieDeferred = if (type == null || type == MediaType.MOVIE) {
                MOVIE_GENRE_IDS[genre]?.let { genreId ->
                    async {
                        runCatching { api.discoverByGenre("/discover/movie", withGenres = genreId, page = page) }
                            .getOrNull()?.results.orEmpty()
                            .filter { isPlayableRelease(it) }
                            .distinctBy { it.id }
                            .map { it.toDomain(forcedType = MediaType.MOVIE) }
                    }
                }
            } else {
                null
            }
            val tvDeferred = if (type == null || type == MediaType.TV) {
                TV_GENRE_IDS[genre]?.let { genreId ->
                    async {
                        runCatching { api.discoverByGenre("/discover/tv", withGenres = genreId, page = page) }
                            .getOrNull()?.results.orEmpty()
                            .filter { isPlayableRelease(it) }
                            .distinctBy { it.id }
                            .map { it.toDomain(forcedType = MediaType.TV) }
                    }
                }
            } else {
                null
            }
            val movies = movieDeferred?.await().orEmpty()
            val tv = tvDeferred?.await().orEmpty()
            (movies + tv).distinctBy { it.id }
        }
    }

    suspend fun searchMedia(query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        if (!isConfigured || query.isBlank()) return@withContext emptyList()
        try {
            val q = query.trim()
            supervisorScope {
                val pages = (1..5).map { page ->
                    async { runCatching { api.searchMulti(query = q, page = page) }.getOrNull()?.results.orEmpty() }
                }
                pages.flatMap { it.await() }
                    .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                    .distinctBy { "${it.mediaType}-${it.id}" }
                    .map { item ->
                        val type = if (item.mediaType == "tv") MediaType.TV else MediaType.MOVIE
                        item.toDomain(forcedType = type)
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TMDB proxy search failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchTvSeasons(tmdbId: Long): List<SeasonInfo> = withContext(Dispatchers.IO) {
        if (!isConfigured || tmdbId <= 0L) return@withContext emptyList()
        try {
            val details = api.getTvDetails(endpoint = "/tv/$tmdbId")
            val validSeasons = details.seasons.orEmpty().filter { it.seasonNumber >= 1 && it.episodeCount > 0 }
            if (validSeasons.isEmpty()) {
                return@withContext listOf(SeasonInfo(1, 10))
            }
            val firstSeasonNum = validSeasons.first().seasonNumber
            val firstSeasonEpisodes = runCatching {
                api.getSeasonDetails(endpoint = "/tv/$tmdbId/season/$firstSeasonNum")
                    .episodes.orEmpty()
                    .sortedBy { it.episodeNumber }
                    .map { it.name.orEmpty() }
            }.getOrDefault(emptyList())

            validSeasons.mapIndexed { idx, summary ->
                SeasonInfo(
                    seasonNumber = summary.seasonNumber,
                    episodeCount = summary.episodeCount,
                    episodeTitles = if (idx == 0) firstSeasonEpisodes else emptyList(),
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "TMDB proxy TV details fetch failed for $tmdbId: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchSeasonEpisodes(tmdbId: Long, seasonNumber: Int): List<String> = withContext(Dispatchers.IO) {
        if (!isConfigured || tmdbId <= 0L) return@withContext emptyList()
        try {
            api.getSeasonDetails(endpoint = "/tv/$tmdbId/season/$seasonNumber")
                .episodes.orEmpty()
                .sortedBy { it.episodeNumber }
                .map { it.name.orEmpty() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun TmdbMediaResult.toDomain(
        forcedType: MediaType,
        isTrending: Boolean = false,
        isFeatured: Boolean = false,
    ): MediaItem {
        val rawTitle = (title ?: name).orEmpty().ifBlank { "Untitled" }
        val rawDate = releaseDate ?: firstAirDate ?: "2025"
        val year = rawDate.take(4).toIntOrNull() ?: 2025
        val posterWidth = if (isLowSpecTv) "w342" else "w500"
        val backdropWidth = if (isLowSpecTv) "w780" else "w1280"
        val posterFull = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/$posterWidth$it" }.orEmpty()
        val backdropFull = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/$backdropWidth$it" }
            ?: posterFull
        val mappedGenres = genreIds.orEmpty().mapNotNull { TMDB_GENRES[it] }.distinct()
        val genreLabel = mappedGenres
            .take(2)
            .joinToString(" • ")
            .ifBlank { if (forcedType == MediaType.TV) "Series • Drama" else "Cinema • Feature" }
        val score = ((voteAverage ?: 7.5) * 10.0).toInt() / 10.0
        val defaultSeasons = if (forcedType == MediaType.TV) {
            listOf(SeasonInfo(1, 10), SeasonInfo(2, 10))
        } else {
            emptyList()
        }
        val fallbackPoster = when ((id % 4).toInt()) {
            0 -> R.drawable.img_hero_nebula
            1 -> R.drawable.img_poster_cyber
            2 -> R.drawable.img_poster_crown
            else -> R.drawable.img_poster_abyss
        }

        return MediaItem(
            id = "tmdb-${forcedType.apiValue}-$id",
            tmdbId = id,
            title = rawTitle,
            type = forcedType,
            posterUrl = posterFull,
            backdropUrl = backdropFull,
            localPosterRes = fallbackPoster,
            localBackdropRes = R.drawable.img_hero_nebula,
            rating = score,
            releaseYear = year,
            genre = genreLabel,
            genres = mappedGenres,
            qualityBadge = if (score >= 7.8) "4K HDR" else "HD",
            runtimeLabel = if (forcedType == MediaType.TV) "TV Series" else "HD Feature",
            description = overview?.takeIf { it.isNotBlank() }
                ?: "Stream $rawTitle in HD & 4K with multi-server failover.",
            seasons = defaultSeasons,
            isTrending = isTrending,
            isFeatured = isFeatured,
        )
    }

    private fun isPlayableRelease(item: TmdbMediaResult): Boolean {
        val rawDate = (item.releaseDate ?: item.firstAirDate).orEmpty().trim()
        if (rawDate.length >= 10) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (rawDate.take(10) > today) return false
        }
        val votes = item.voteCount ?: 1
        val avg = item.voteAverage ?: 1.0
        return votes > 0 && avg > 0.0
    }

    private companion object {
        const val TAG = "TmdbRepository"

        fun normalizeSupabaseOrigin(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            if (trimmed.isBlank()) return ""
            val withScheme = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://") && trimmed.contains(".")) {
                "https://$trimmed"
            } else {
                trimmed
            }
            val parsed = withScheme.toHttpUrlOrNull() ?: return withScheme
            val portSuffix = if ((parsed.scheme == "https" && parsed.port == 443) || (parsed.scheme == "http" && parsed.port == 80)) {
                ""
            } else {
                ":${parsed.port}"
            }
            return "${parsed.scheme}://${parsed.host}$portSuffix"
        }

        val MOVIE_GENRE_IDS = mapOf(
            StreamingGenre.ACTION to "28",
            StreamingGenre.SCI_FI to "878",
            StreamingGenre.THRILLER to "53",
            StreamingGenre.DRAMA to "18",
            StreamingGenre.COMEDY to "35",
            StreamingGenre.HORROR to "27",
            StreamingGenre.ANIMATION to "16",
            StreamingGenre.ROMANCE to "10749",
            StreamingGenre.DOCUMENTARY to "99",
        )

        val TV_GENRE_IDS = mapOf(
            StreamingGenre.ACTION to "10759",
            StreamingGenre.SCI_FI to "10765",
            StreamingGenre.THRILLER to "80",
            StreamingGenre.DRAMA to "18",
            StreamingGenre.COMEDY to "35",
            StreamingGenre.HORROR to "9648",
            StreamingGenre.ANIMATION to "16",
            StreamingGenre.DOCUMENTARY to "99",
        )

        val TMDB_GENRES = mapOf(
            28 to "Action",
            12 to "Adventure",
            16 to "Animation",
            35 to "Comedy",
            80 to "Crime",
            99 to "Documentary",
            18 to "Drama",
            10751 to "Family",
            14 to "Fantasy",
            36 to "History",
            27 to "Horror",
            10402 to "Music",
            9648 to "Mystery",
            10749 to "Romance",
            878 to "Sci-Fi",
            10770 to "TV Movie",
            53 to "Thriller",
            10752 to "War",
            37 to "Western",
            10759 to "Action & Adventure",
            10765 to "Sci-Fi & Fantasy",
            10768 to "War & Politics",
        )
    }
}
