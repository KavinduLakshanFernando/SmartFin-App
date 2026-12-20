package com.example.smartfin_app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.syncMetadataDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smartfin_sync_metadata"
)

data class UserSyncMetadata(
    val lastSyncedAt: Long? = null,
    val lastError: String? = null
)

interface SyncMetadataStore {
    fun observeForUser(userId: String): Flow<UserSyncMetadata>
    suspend fun recordSuccess(userId: String, syncedAtMillis: Long)
    suspend fun recordFailure(userId: String, errorMessage: String)
    suspend fun clearError(userId: String)
}

@Singleton
class SyncPreferencesDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SyncMetadataStore {

    override fun observeForUser(userId: String): Flow<UserSyncMetadata> {
        val syncedKey = lastSyncedKey(userId)
        val errorKey = lastErrorKey(userId)
        return context.syncMetadataDataStore.data.map { prefs ->
            UserSyncMetadata(
                lastSyncedAt = prefs[syncedKey],
                lastError = prefs[errorKey]
            )
        }
    }

    override suspend fun recordSuccess(userId: String, syncedAtMillis: Long) {
        val syncedKey = lastSyncedKey(userId)
        val errorKey = lastErrorKey(userId)
        context.syncMetadataDataStore.edit { prefs ->
            prefs[syncedKey] = syncedAtMillis
            prefs.remove(errorKey)
        }
    }

    override suspend fun recordFailure(userId: String, errorMessage: String) {
        val errorKey = lastErrorKey(userId)
        context.syncMetadataDataStore.edit { prefs ->
            prefs[errorKey] = errorMessage
        }
    }

    override suspend fun clearError(userId: String) {
        val errorKey = lastErrorKey(userId)
        context.syncMetadataDataStore.edit { prefs ->
            prefs.remove(errorKey)
        }
    }

    private fun lastSyncedKey(userId: String) = longPreferencesKey("last_synced_at_$userId")
    private fun lastErrorKey(userId: String) = stringPreferencesKey("last_sync_error_$userId")
}
