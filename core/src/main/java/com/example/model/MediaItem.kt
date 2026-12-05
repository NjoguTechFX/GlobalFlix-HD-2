package com.example.model

import androidx.annotation.DrawableRes
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class MediaType(val apiValue: String, val label: String) {
    MOVIE("movie", "Movie"),
    TV("tv", "TV Series");

    companion object {
        fun fromApi(raw: String?): MediaType =
            entries.firstOrNull { it.apiValue.equals(raw, ignoreCase = true) } ?: MOVIE
    }
}

@JsonClass(generateAdapter = true)
data class CustomEmbed(
    @Json(name = "server") val server: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "quality") val quality: String = "HD",
)

data class SeasonInfo(
    val seasonNumber: Int,
    val episodeCount: Int,
    val episodeTitles: List<String> = emptyList(),
)

data class StreamingServer(
    val index: Int,
    val label: String,
    val qualityBadge: String,
    val defaultSandbox: Boolean,
)

// Anonymous server labels without exposing upstream embed providers
val DEFAULT_STREAMING_SERVERS = listOf(
    StreamingServer(
        index = 0,
        label = "Server 1",
        qualityBadge = "4K",
        defaultSandbox = false,
    ),
    StreamingServer(
        index = 1,
        label = "Server 2",
        qualityBadge = "HD",
        defaultSandbox = false,
    ),
    StreamingServer(
        index = 2,
        label = "Server 3",
        qualityBadge = "HD",
        defaultSandbox = false,
    ),
)

enum class StreamingGenre(
    val label: String,
    val keywords: Set<String>,
) {
    ALL("All Genres", emptySet()),
    ACTION("Action & Adventure", setOf("Action", "Adventure", "Action & Adventure", "War", "Disaster")),
    SCI_FI("Sci-Fi & Fantasy", setOf("Sci-Fi", "Fantasy", "Sci-Fi & Fantasy", "Space Opera", "IMAX Epic")),
    THRILLER("Thriller & Crime", setOf("Thriller", "Crime", "Mystery", "Cyber Noir", "Neo-Noir", "Tech Thriller", "Crime Drama", "Historical Thriller")),
    DRAMA("Drama", setOf("Drama", "Prestige Drama", "History", "War & Politics")),
    COMEDY("Comedy", setOf("Comedy")),
    HORROR("Horror & Mystery", setOf("Horror", "Mystery", "Supernatural")),
    ANIMATION("Animation & Family", setOf("Animation", "Family")),
    ROMANCE("Romance", setOf("Romance")),
    DOCUMENTARY("Documentary", setOf("Documentary")),
}

data class MediaItem(
    val id: String,
    val tmdbId: Long,
    val title: String,
    val type: MediaType,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    @DrawableRes val localPosterRes: Int = com.example.core.R.drawable.img_hero_nebula,
    @DrawableRes val localBackdropRes: Int = com.example.core.R.drawable.img_hero_nebula,
    val rating: Double,
    val releaseYear: Int,
    val genre: String,
    val genres: List<String> = emptyList(),
    val qualityBadge: String = "4K",
    val runtimeLabel: String = "2h 14m",
    val description: String,
    val customEmbeds: List<CustomEmbed> = emptyList(),
    val seasons: List<SeasonInfo> = emptyList(),
    val isTrending: Boolean = false,
    val isFeatured: Boolean = false,
) {
    val resolvedGenres: List<String>
        get() = genres.ifEmpty {
            genre.split("•", ",", "/")
                .map { it.trim() }
                .filter { it.isNotBlank() }
        }

    fun matchesGenre(target: StreamingGenre): Boolean {
        if (target == StreamingGenre.ALL) return true
        val itemGenres = resolvedGenres
        return itemGenres.any { g ->
            target.keywords.any { kw -> g.equals(kw, ignoreCase = true) || g.contains(kw, ignoreCase = true) }
        }
    }

    fun buildEmbedUrl(
        serverIndex: Int,
        season: Int = 1,
        episode: Int = 1,
    ): String {
        val custom = customEmbeds.getOrNull(serverIndex)?.url?.takeIf { it.isNotBlank() }
        if (custom != null) {
            return custom
                .replace("{tmdb_id}", tmdbId.toString())
                .replace("{season}", season.toString())
                .replace("{episode}", episode.toString())
        }
        val vidLinkParams =
            "primaryColor=B20710&secondaryColor=170000&icons=vid&iconColor=B20710&title=false&poster=true&autoplay=false&nextbutton=true&player=jw"
        return when (type) {
            MediaType.MOVIE -> when (serverIndex) {
                0 -> "https://vidlink.pro/movie/$tmdbId?$vidLinkParams"
                1 -> "https://vidsrc.sh/embed/movie/$tmdbId"
                else -> "https://multiembed.mov/?video_id=$tmdbId&tmdb=1"
            }
            MediaType.TV -> when (serverIndex) {
                0 -> "https://vidlink.pro/tv/$tmdbId/$season/$episode?$vidLinkParams"
                1 -> "https://vidsrc.sh/embed/tv/$tmdbId/$season/$episode"
                else -> "https://multiembed.mov/?video_id=$tmdbId&tmdb=1&s=$season&e=$episode"
            }
        }
    }
}
