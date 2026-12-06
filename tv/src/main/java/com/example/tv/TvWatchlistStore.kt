package com.example.tv

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tvWatchlistDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "globalflix_tv_watchlist",
)

class TvWatchlistStore(context: Context, private val dataStoreName: String = "globalflix_tv_watchlist") {
    private val appContext = context.applicationContext
    private val Context.customDataStore: DataStore<Preferences> by preferencesDataStore(name = dataStoreName)
    private val watchlistKey = stringSetPreferencesKey("saved_media_ids")

    val watchlistIds: Flow<Set<String>> = appContext.customDataStore.data.map { prefs ->
        prefs[watchlistKey] ?: emptySet()
    }

    suspend fun toggle(mediaId: String): Boolean {
        var addedNow = false
        appContext.customDataStore.edit { prefs ->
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
