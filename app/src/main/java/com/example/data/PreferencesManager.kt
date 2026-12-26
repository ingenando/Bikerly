package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "bikerly_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val KEY_BIKE_PHOTO = stringPreferencesKey("bike_photo_path")
        private val KEY_ACTIVE_BIKE = intPreferencesKey("active_bike_id")
    }

    val onboardingComplete: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_COMPLETE] ?: false
    }

    val bikePhotoPath: Flow<String?> = context.dataStore.data.map { it[KEY_BIKE_PHOTO] }
    val activeBikeId: Flow<Int> = context.dataStore.data.map { it[KEY_ACTIVE_BIKE] ?: 1 }

    suspend fun setBikePhotoPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) prefs.remove(KEY_BIKE_PHOTO) else prefs[KEY_BIKE_PHOTO] = path
        }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETE] = complete
        }
    }
    suspend fun setActiveBikeId(id: Int) {
        context.dataStore.edit { prefs -> prefs[KEY_ACTIVE_BIKE] = id }
    }
}
