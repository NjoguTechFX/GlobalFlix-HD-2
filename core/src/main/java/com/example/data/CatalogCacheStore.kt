package com.example.data

import android.content.Context
import android.util.Log
import com.example.core.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.example.model.StreamingGenre
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@JsonClass(generateAdapter = true)
data class CachedMediaDto(
    val id: String,
    val tmdbId: Long,
    val title: String,
    val type: String,
    val posterUrl: String,
    val backdropUrl: String,
    val rating: Double,
    val releaseYear: Int,
    val genre: String,
    val genres: List<String>,
    val qualityBadge: String,
    val runtimeLabel: String,
    val description: String,
    val isTrending: Boolean,
    val isFeatured: Boolean,
)

@JsonClass(generateAdapter = true)
data class CachedCatalogPayload(
    val savedAtMs: Long,
    val trending: List<CachedMediaDto>,
    val topRatedMovies: List<CachedMediaDto>,
    val popularMovies: List<CachedMediaDto>,
    val nowPlayingMovies: List<CachedMediaDto>,
    val popularTv: List<CachedMediaDto>,
    val topRatedTv: List<CachedMediaDto>,
    val genreMovies: Map<String, List<CachedMediaDto>>,
    val genreTv: Map<String, List<CachedMediaDto>>,
)

class CatalogCacheStore(context: Context) {
    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
    private val adapter by lazy { moshi.adapter(CachedCatalogPayload::class.java) }

    suspend fun load(): TmdbCatalogBundle? = withContext(Dispatchers.IO) {
        runCatching {
            if (!cacheFile.exists() || cacheFile.length() <= 0L) return@withContext null
            val json = cacheFile.readText()
            val payload = adapter.fromJson(json) ?: return@withContext null
            val ageMs = System.currentTimeMillis() - payload.savedAtMs
            if (ageMs > MAX_STALE_MS) return@withContext null

            val trending = payload.trending.map { it.toDomain() }
            val topMovies = payload.topRatedMovies.map { it.toDomain() }
            val popMovies = payload.popularMovies.map { it.toDomain() }
            val nowPlaying = payload.nowPlayingMovies.map { it.toDomain() }
            val popTv = payload.popularTv.map { it.toDomain() }
            val topTv = payload.topRatedTv.map { it.toDomain() }
            val gMovies = payload.genreMovies.mapNotNull { (key, list) ->
                StreamingGenre.entries.firstOrNull { it.name == key }?.let { g ->
                    g to list.map { it.toDomain() }
                }
            }.toMap()
            val gTv = payload.genreTv.mapNotNull { (key, list) ->
                StreamingGenre.entries.firstOrNull { it.name == key }?.let { g ->
                    g to list.map { it.toDomain() }
                }
            }.toMap()

            val merged = buildList {
                addAll(trending)
                addAll(popMovies)
                addAll(nowPlaying)
                addAll(topMovies)
                addAll(popTv)
                addAll(topTv)
                gMovies.values.forEach { addAll(it) }
                gTv.values.forEach { addAll(it) }
            }.distinctBy { it.id }

            if (merged.isEmpty()) return@withContext null

            TmdbCatalogBundle(
                trending = trending,
                topRatedMovies = topMovies,
                popularMovies = popMovies,
                nowPlayingMovies = nowPlaying,
                popularTv = popTv,
                topRatedTv = topTv,
                genreMovies = gMovies,
                genreTv = gTv,
                mergedAll = merged,
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed reading catalog cache: ${err.message}")
        }.getOrNull()
    }

    suspend fun save(bundle: TmdbCatalogBundle) = withContext(Dispatchers.IO) {
        runCatching {
            val payload = CachedCatalogPayload(
                savedAtMs = System.currentTimeMillis(),
                trending = bundle.trending.take(MAX_PER_SECTION).map { it.toDto() },
                topRatedMovies = bundle.topRatedMovies.take(MAX_PER_SECTION).map { it.toDto() },
                popularMovies = bundle.popularMovies.take(MAX_PER_SECTION).map { it.toDto() },
                nowPlayingMovies = bundle.nowPlayingMovies.take(MAX_PER_SECTION).map { it.toDto() },
                popularTv = bundle.popularTv.take(MAX_PER_SECTION).map { it.toDto() },
                topRatedTv = bundle.topRatedTv.take(MAX_PER_SECTION).map { it.toDto() },
                genreMovies = bundle.genreMovies.mapKeys { it.key.name }
                    .mapValues { entry -> entry.value.take(MAX_PER_GENRE).map { it.toDto() } },
                genreTv = bundle.genreTv.mapKeys { it.key.name }
                    .mapValues { entry -> entry.value.take(MAX_PER_GENRE).map { it.toDto() } },
            )
            val tmpFile = File(cacheFile.parentFile, "$CACHE_FILE_NAME.tmp")
            tmpFile.writeText(adapter.toJson(payload))
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(tmpFile.readText())
                tmpFile.delete()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed saving catalog cache: ${err.message}")
        }
    }

    private fun MediaItem.toDto(): CachedMediaDto = CachedMediaDto(
        id = id,
        tmdbId = tmdbId,
        title = title,
        type = type.apiValue,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        rating = rating,
        releaseYear = releaseYear,
        genre = genre,
        genres = genres,
        qualityBadge = qualityBadge,
        runtimeLabel = runtimeLabel,
        description = description,
        isTrending = isTrending,
        isFeatured = isFeatured,
    )

    private fun CachedMediaDto.toDomain(): MediaItem {
        val mediaType = MediaType.fromApi(type)
        val fallbackPoster = when ((tmdbId % 4).toInt()) {
            0 -> R.drawable.img_hero_nebula
            1 -> R.drawable.img_poster_cyber
            2 -> R.drawable.img_poster_crown
            else -> R.drawable.img_poster_abyss
        }
        val defaultSeasons = if (mediaType == MediaType.TV) {
            listOf(SeasonInfo(1, 10), SeasonInfo(2, 10))
        } else {
            emptyList()
        }
        return MediaItem(
            id = id,
            tmdbId = tmdbId,
            title = title,
            type = mediaType,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            localPosterRes = fallbackPoster,
            localBackdropRes = R.drawable.img_hero_nebula,
            rating = rating,
            releaseYear = releaseYear,
            genre = genre,
            genres = genres,
            qualityBadge = qualityBadge,
            runtimeLabel = runtimeLabel,
            description = description,
            seasons = defaultSeasons,
            isTrending = isTrending,
            isFeatured = isFeatured,
        )
    }

    private companion object {
        const val TAG = "CatalogCacheStore"
        const val CACHE_FILE_NAME = "globalflix_catalog_cache.json"
        const val MAX_PER_SECTION = 40
        const val MAX_PER_GENRE = 20
        const val MAX_STALE_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
