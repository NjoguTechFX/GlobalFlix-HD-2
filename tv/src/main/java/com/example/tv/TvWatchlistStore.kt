package com.example.tv

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MediaItem
import com.example.model.MediaType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tvWatchlistDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "globalflix_tv_watchlist",
)

private val Context.tvWatchedHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "globalflix_tv_watched_history",
)

class TvWatchlistStore(context: Context) {
    private val appContext = context.applicationContext
    private val watchlistKey = stringSetPreferencesKey("saved_media_ids")

    val watchlistIds: Flow<Set<String>> = appContext.tvWatchlistDataStore.data.map { prefs ->
        prefs[watchlistKey] ?: emptySet()
    }

    suspend fun toggle(mediaId: String): Boolean {
        var addedNow = false
        appContext.tvWatchlistDataStore.edit { prefs ->
            val current = prefs[watchlistKey] ?: emptySet()
            if (mediaId in current) {
                prefs[watchlistKey] = current - mediaId
                addedNow = false
            } else {
                prefs[watchlistKey] = current + mediaId
                addedNow = true
            }
        }
        return addedNow
    }
}

@JsonClass(generateAdapter = true)
data class TvWatchedEntryDto(
    val id: String,
    val tmdbId: Long,
    val title: String,
    val mediaType: String,
    val posterUrl: String,
    val backdropUrl: String,
    val rating: Double,
    val releaseYear: Int,
    val genre: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val season: Int = 1,
    val episode: Int = 1,
    val watchedAtMs: Long = 0L,
)

data class TvWatchedProgress(
    val media: MediaItem,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val season: Int = 1,
    val episode: Int = 1,
    val watchedAtMs: Long = 0L,
)

class TvWatchedStore(context: Context) {
    private val appContext = context.applicationContext
    private val historyKey = stringPreferencesKey("watched_history_json")

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
    private val listType = Types.newParameterizedType(List::class.java, TvWatchedEntryDto::class.java)
    private val adapter by lazy { moshi.adapter<List<TvWatchedEntryDto>>(listType) }

    val watchedProgress: Flow<List<TvWatchedProgress>> = appContext.tvWatchedHistoryDataStore.data.map { prefs ->
        val raw = prefs[historyKey].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching {
                adapter.fromJson(raw).orEmpty().map { dto ->
                    val mediaType = MediaType.fromApi(dto.mediaType)
                    TvWatchedProgress(
                        media = MediaItem(
                            id = dto.id,
                            tmdbId = dto.tmdbId,
                            title = dto.title,
                            type = mediaType,
                            posterUrl = dto.posterUrl,
                            backdropUrl = dto.backdropUrl.ifBlank { dto.posterUrl },
                            rating = dto.rating,
                            releaseYear = dto.releaseYear,
                            genre = dto.genre,
                            description = dto.title,
                        ),
                        positionMs = dto.positionMs.coerceAtLeast(0L),
                        durationMs = dto.durationMs.coerceAtLeast(0L),
                        season = dto.season.coerceAtLeast(1),
                        episode = dto.episode.coerceAtLeast(1),
                        watchedAtMs = dto.watchedAtMs,
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun upsertProgress(
        media: MediaItem,
        positionMs: Long,
        durationMs: Long,
        season: Int,
        episode: Int,
    ) {
        val entry = TvWatchedEntryDto(
            id = media.id,
            tmdbId = media.tmdbId,
            title = media.title,
            mediaType = media.type.apiValue,
            posterUrl = media.posterUrl,
            backdropUrl = media.backdropUrl.ifBlank { media.posterUrl },
            rating = media.rating,
            releaseYear = media.releaseYear,
            genre = media.genre,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            season = season.coerceAtLeast(1),
            episode = episode.coerceAtLeast(1),
            watchedAtMs = System.currentTimeMillis(),
        )
        appContext.tvWatchedHistoryDataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { adapter.fromJson(raw) }.getOrNull() }
                .orEmpty()
            val updated = (listOf(entry) + current.filter { it.id != media.id }).take(25)
            prefs[historyKey] = adapter.toJson(updated)
        }
    }
}
