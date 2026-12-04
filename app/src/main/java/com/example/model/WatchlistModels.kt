package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val tmdbId: Long = 0L,
    val title: String = "",
    val mediaType: String = "movie",
    val posterUrl: String = "",
    val rating: Double = 0.0,
    val releaseYear: Long = 2025L,
    val genre: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
