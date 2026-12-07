package com.example.data

import com.example.model.MediaItem
import com.example.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WatchlistRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing watchlist.")
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for watchlist observation." }
        val path = "users/$uid/watchlist"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun toggleWatchlist(
        userId: String,
        media: MediaItem,
        currentlySaved: Boolean,
    ): Result<Boolean> {
        val mediaId = media.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docPath = "users/$userId/watchlist/$mediaId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(mediaId.isNotBlank()) { "Media ID must not be blank" }

            val docRef = db.collection("users")
                .document(uid)
                .collection("watchlist")
                .document(mediaId)

            if (currentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val safeTitle = media.title.trim().take(200).ifBlank { "Untitled" }
                val safeRating = media.rating.coerceIn(0.0, 10.0)
                val safeYear = media.releaseYear.coerceIn(1900, 2100).toLong()
                val safeGenre = media.genre.take(120)
                val safePoster = media.posterUrl.take(1000)

                val payload = mapOf(
                    "userId" to uid,
                    "mediaId" to mediaId,
                    "tmdbId" to media.tmdbId.coerceAtLeast(0L),
                    "title" to safeTitle,
                    "mediaType" to media.type.apiValue,
                    "posterUrl" to safePoster,
                    "rating" to safeRating,
                    "releaseYear" to safeYear,
                    "genre" to safeGenre,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlySaved) OperationType.DELETE else OperationType.CREATE,
                docPath,
            )
            Result.failure(e)
        }
    }

    fun observeWatched(userId: String): Flow<List<WatchedProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for watched observation." }
        val path = "users/$uid/watched"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("watched")
                .orderBy("watchedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val id = doc.getString("mediaId") ?: return@mapNotNull null
                        val tmdbId = doc.getLong("tmdbId") ?: 0L
                        val title = doc.getString("title") ?: "Untitled"
                        val typeStr = doc.getString("mediaType") ?: "movie"
                        val posterUrl = doc.getString("posterUrl") ?: ""
                        val backdropUrl = doc.getString("backdropUrl").orEmpty().ifBlank { posterUrl }
                        val rating = doc.getDouble("rating") ?: 0.0
                        val releaseYear = doc.getLong("releaseYear")?.toInt() ?: 2024
                        val genre = doc.getString("genre") ?: "Drama"
                        val positionMs = doc.getLong("positionMs")?.coerceAtLeast(0L) ?: 0L
                        val durationMs = doc.getLong("durationMs")?.coerceAtLeast(0L) ?: 0L
                        val season = doc.getLong("season")?.toInt()?.coerceAtLeast(1) ?: 1
                        val episode = doc.getLong("episode")?.toInt()?.coerceAtLeast(1) ?: 1
                        val watchedAtMs = doc.getTimestamp("watchedAt")?.toDate()?.time ?: 0L
                        val mediaType = com.example.model.MediaType.fromApi(typeStr)
                        WatchedProgress(
                            media = MediaItem(
                                id = id,
                                tmdbId = tmdbId,
                                title = title,
                                type = mediaType,
                                posterUrl = posterUrl,
                                backdropUrl = backdropUrl,
                                rating = rating,
                                releaseYear = releaseYear,
                                genre = genre,
                                description = title,
                            ),
                            positionMs = positionMs,
                            durationMs = durationMs,
                            season = season,
                            episode = episode,
                            watchedAtMs = watchedAtMs,
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun recordWatchedProgress(
        userId: String,
        media: MediaItem,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        season: Int = 1,
        episode: Int = 1,
    ): Result<Unit> {
        val mediaId = media.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docPath = "users/$userId/watched/$mediaId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(mediaId.isNotBlank()) { "Media ID must not be blank" }
            val docRef = db.collection("users")
                .document(uid)
                .collection("watched")
                .document(mediaId)

            val safeTitle = media.title.trim().take(200).ifBlank { "Untitled" }
            val payload = mapOf(
                "userId" to uid,
                "mediaId" to mediaId,
                "tmdbId" to media.tmdbId.coerceAtLeast(0L),
                "title" to safeTitle,
                "mediaType" to media.type.apiValue,
                "posterUrl" to media.posterUrl.take(1000),
                "backdropUrl" to media.backdropUrl.ifBlank { media.posterUrl }.take(1000),
                "rating" to media.rating.coerceIn(0.0, 10.0),
                "releaseYear" to media.releaseYear.coerceIn(1900, 2100).toLong(),
                "genre" to media.genre.take(120),
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "season" to season.coerceAtLeast(1),
                "episode" to episode.coerceAtLeast(1),
                "watchedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}

data class WatchedProgress(
    val media: MediaItem,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val season: Int = 1,
    val episode: Int = 1,
    val watchedAtMs: Long = 0L,
)
