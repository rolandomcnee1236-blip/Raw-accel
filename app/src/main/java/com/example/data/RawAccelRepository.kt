package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RawAccelPresets
import com.example.model.RawAccelProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.rawAccelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "raw_accel_prefs"
)

data class PersistedRawAccelData(
    val activeProfile: RawAccelProfile = RawAccelPresets.presets.first(),
    val savedProfiles: List<RawAccelProfile> = emptyList(),
    val bypassEnabled: Boolean = false,
    val maxGraphSpeed: Double = 60.0,
    val showInchesPerSec: Boolean = false,
    val showGainOverlay: Boolean = true
)

class RawAccelRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile_json")
        val SAVED_PROFILES = stringPreferencesKey("saved_profiles_json")
        val BYPASS_ENABLED = booleanPreferencesKey("bypass_enabled")
        val MAX_GRAPH_SPEED = doublePreferencesKey("max_graph_speed")
        val SHOW_IPS = booleanPreferencesKey("show_ips")
        val SHOW_GAIN_OVERLAY = booleanPreferencesKey("show_gain_overlay")
    }

    val persistedDataFlow: Flow<PersistedRawAccelData> = context.rawAccelDataStore.data.map { prefs ->
        val activeJson = prefs[Keys.ACTIVE_PROFILE]
        val activeProfile = if (!activeJson.isNullOrBlank()) {
            runCatching {
                RawAccelJsonSerializer.jsonObjectToProfile(JSONObject(activeJson))
            }.getOrElse { RawAccelPresets.presets.first() }
        } else {
            RawAccelPresets.presets.first()
        }

        val savedJson = prefs[Keys.SAVED_PROFILES].orEmpty()
        val savedProfiles = RawAccelJsonSerializer.decodeProfileList(savedJson)

        PersistedRawAccelData(
            activeProfile = activeProfile,
            savedProfiles = savedProfiles,
            bypassEnabled = prefs[Keys.BYPASS_ENABLED] ?: false,
            maxGraphSpeed = prefs[Keys.MAX_GRAPH_SPEED] ?: 60.0,
            showInchesPerSec = prefs[Keys.SHOW_IPS] ?: false,
            showGainOverlay = prefs[Keys.SHOW_GAIN_OVERLAY] ?: true
        )
    }

    suspend fun saveActiveProfile(profile: RawAccelProfile) {
        val encoded = RawAccelJsonSerializer.profileToJsonObject(profile).toString()
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROFILE] = encoded
        }
    }

    suspend fun saveCustomProfiles(profiles: List<RawAccelProfile>) {
        val encoded = RawAccelJsonSerializer.encodeProfileList(profiles)
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.SAVED_PROFILES] = encoded
        }
    }

    suspend fun setBypassEnabled(bypass: Boolean) {
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.BYPASS_ENABLED] = bypass
        }
    }

    suspend fun setMaxGraphSpeed(maxSpeed: Double) {
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.MAX_GRAPH_SPEED] = maxSpeed
        }
    }

    suspend fun setShowInchesPerSec(showIps: Boolean) {
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.SHOW_IPS] = showIps
        }
    }

    suspend fun setShowGainOverlay(showGain: Boolean) {
        context.rawAccelDataStore.edit { prefs ->
            prefs[Keys.SHOW_GAIN_OVERLAY] = showGain
        }
    }
}
