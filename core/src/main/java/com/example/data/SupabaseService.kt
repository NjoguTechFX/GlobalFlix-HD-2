package com.example.data

import android.util.Log
import com.example.core.R
import com.example.model.CustomEmbed
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SeasonInfo
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class SupabaseMediaDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "tmdb_id") val tmdbId: Long = 0L,
    @Json(name = "title") val title: String = "",
    @Json(name = "type") val type: String = "movie",
    @Json(name = "poster_url") val posterUrl: String? = null,
    @Json(name = "backdrop_url") val backdropUrl: String? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "release_year") val releaseYear: Int? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "custom_embeds") val customEmbeds: List<CustomEmbed>? = null,
)

interface SupabaseRestApi {
    @GET("rest/v1/media")
    suspend fun fetchMediaCatalog(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "rating.desc",
    ): List<SupabaseMediaDto>
}

enum class CatalogDataSource {
    LIVE_SUPABASE,
    PREVIEW_FALLBACK,
}

data class CatalogResult(
    val items: List<MediaItem>,
    val source: CatalogDataSource,
    val statusNote: String? = null,
)

class SupabaseCatalogRepository(
    rawSupabaseUrl: String = "",
    rawSupabaseAnonKey: String = "",
) {
    private val supabaseUrl: String = normalizeSupabaseOrigin(rawSupabaseUrl)
    private val supabaseAnonKey: String = rawSupabaseAnonKey.trim()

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

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder().build()
    }

    suspend fun loadCatalog(): CatalogResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext CatalogResult(
                items = FallbackCatalog.items,
                source = CatalogDataSource.PREVIEW_FALLBACK,
                statusNote = "Preview catalog active • Add TMDB_API_KEY or Supabase keys in Secrets for live catalog",
            )
        }

        try {
            val retrofit = Retrofit.Builder()
                .baseUrl("$supabaseUrl/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()

            val api = retrofit.create(SupabaseRestApi::class.java)
            val rows = api.fetchMediaCatalog(
                apiKey = supabaseAnonKey,
                bearer = if (supabaseAnonKey.startsWith("eyJ")) "Bearer $supabaseAnonKey" else null,
            )

            if (rows.isEmpty()) {
                return@withContext CatalogResult(
                    items = FallbackCatalog.items,
                    source = CatalogDataSource.PREVIEW_FALLBACK,
                    statusNote = "Supabase media table is empty • Showing preview catalog",
                )
            }

            val mapped = rows
                .mapIndexed { idx, dto -> dto.toDomain(idx) }
                .distinctBy { it.id }
            CatalogResult(
                items = mapped,
                source = CatalogDataSource.LIVE_SUPABASE,
                statusNote = null,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Supabase fetch failed; falling back to local catalog: ${e.message}", e)
            CatalogResult(
                items = FallbackCatalog.items,
                source = CatalogDataSource.PREVIEW_FALLBACK,
                statusNote = "Supabase unreachable • Showing offline preview catalog",
            )
        }
    }

    suspend fun syncWatchlistEntryToSupabase(
        userId: String,
        mediaId: String,
        remove: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        try {
            val requestBuilder = Request.Builder()
                .addHeader("apikey", supabaseAnonKey)
                .addHeader("Content-Type", "application/json")
            if (supabaseAnonKey.startsWith("eyJ")) {
                requestBuilder.addHeader("Authorization", "Bearer $supabaseAnonKey")
            }

            val request = if (remove) {
                requestBuilder
                    .url("$supabaseUrl/rest/v1/watchlist?user_id=eq.$userId&media_id=eq.$mediaId")
                    .delete()
                    .build()
            } else {
                val jsonBody = """{"user_id":"$userId","media_id":"$mediaId"}"""
                requestBuilder
                    .url("$supabaseUrl/rest/v1/watchlist")
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            okHttpClient.newCall(request).execute().close()
        } catch (e: Exception) {
            Log.w(TAG, "Supabase watchlist sync skipped: ${e.message}")
        }
    }

    private fun SupabaseMediaDto.toDomain(index: Int): MediaItem {
        val mediaType = MediaType.fromApi(type)
        val fallbackPoster = when (index % 4) {
            0 -> R.drawable.img_hero_nebula
            1 -> R.drawable.img_poster_cyber
            2 -> R.drawable.img_poster_crown
            else -> R.drawable.img_poster_abyss
        }
        val defaultSeasons = if (mediaType == MediaType.TV) {
            listOf(
                SeasonInfo(1, 10),
                SeasonInfo(2, 10),
            )
        } else {
            emptyList()
        }
        return MediaItem(
            id = id.ifBlank { if (tmdbId > 0L) "supa-$tmdbId-$index" else "supa-row-$index" },
            tmdbId = tmdbId,
            title = title.ifBlank { "Untitled" },
            type = mediaType,
            posterUrl = posterUrl.orEmpty(),
            backdropUrl = backdropUrl.orEmpty(),
            localPosterRes = fallbackPoster,
            localBackdropRes = R.drawable.img_hero_nebula,
            rating = rating ?: 8.5,
            releaseYear = releaseYear ?: 2025,
            genre = genre ?: if (mediaType == MediaType.TV) "Drama • Series" else "Action • Cinema",
            qualityBadge = if ((rating ?: 0.0) >= 8.7) "4K HDR" else "HD",
            runtimeLabel = if (mediaType == MediaType.TV) "${defaultSeasons.size} Seasons" else "2h 12m",
            description = description ?: "Stream in HD & 4K with multi-server failover and built-in popup shield.",
            customEmbeds = customEmbeds.orEmpty(),
            seasons = defaultSeasons,
            isTrending = index < 6,
            isFeatured = index == 0,
        )
    }

    private companion object {
        const val TAG = "SupabaseCatalogRepo"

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
    }
}
