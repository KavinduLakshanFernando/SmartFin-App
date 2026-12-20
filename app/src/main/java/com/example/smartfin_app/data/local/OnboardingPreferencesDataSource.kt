package com.example.smartfin_app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.smartFinDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smartfin_preferences"
)

@Singleton
class OnboardingPreferencesDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")

    fun isOnboardingCompleted(): Flow<Boolean> {
        return context.smartFinDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences[onboardingCompletedKey] ?: false
            }
    }

    suspend fun setOnboardingCompleted() {
        context.smartFinDataStore.edit { preferences ->
            preferences[onboardingCompletedKey] = true
        }
    }
}
