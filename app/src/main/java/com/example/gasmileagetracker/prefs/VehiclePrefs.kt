package com.example.gasmileagetracker.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Stores and retrieves the currently selected vehicle ID using Jetpack DataStore.
 */
object VehiclePrefs {

    // ✅ Define the DataStore extension property properly on Context
    private val Context.dataStore by preferencesDataStore(name = "vehicle_prefs")

    private val KEY_CURRENT_VEHICLE = longPreferencesKey("current_vehicle_id")

    /** Save the ID of the currently selected vehicle. */
    suspend fun setCurrent(context: Context, id: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CURRENT_VEHICLE] = id
        }
    }

    /** Observe the current vehicle ID as a Flow<Long?>. */
    fun currentFlow(context: Context): Flow<Long?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_CURRENT_VEHICLE]
        }
}
