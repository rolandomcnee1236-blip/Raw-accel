package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RawAccelJsonSerializer
import com.example.data.RawAccelRepository
import com.example.engine.CompiledCurve
import com.example.engine.RawAccelEngine
import com.example.engine.RawAccelMotionProcessor
import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.LutPoint
import com.example.model.RawAccelPresets
import com.example.model.RawAccelProfile
import com.example.model.TelemetrySample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RawAccelUiState(
    val activeProfile: RawAccelProfile = RawAccelPresets.presets.first(),
    val compiledCurve: CompiledCurve = RawAccelEngine.compile(RawAccelPresets.presets.first()),
    val savedProfiles: List<RawAccelProfile> = emptyList(),
    val presets: List<RawAccelProfile> = RawAccelPresets.presets,
    val bypassEnabled: Boolean = false,
    val maxGraphSpeed: Double = 60.0,
    val showInchesPerSec: Boolean = false,
    val showGainOverlay: Boolean = true,
    val hardwareMouseDetected: Boolean = false,
    val hardwareMouseName: String? = null,
    val statusBanner: String? = null,
    val isLoaded: Boolean = false
)

class RawAccelViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RawAccelRepository(application.applicationContext)
    private val motionProcessor = RawAccelMotionProcessor()

    private val _uiState = MutableStateFlow(RawAccelUiState())
    val uiState: StateFlow<RawAccelUiState> = _uiState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySample())
    val telemetry: StateFlow<TelemetrySample> = _telemetry.asStateFlow()

    init {
        viewModelScope.launch {
            repository.persistedDataFlow.collect { data ->
                _uiState.update { current ->
                    current.copy(
                        activeProfile = data.activeProfile,
                        compiledCurve = RawAccelEngine.compile(
                            data.activeProfile,
                            maxCachedSpeed = maxOf(140.0, data.maxGraphSpeed * 1.5)
                        ),
                        savedProfiles = data.savedProfiles,
                        bypassEnabled = data.bypassEnabled,
                        maxGraphSpeed = data.maxGraphSpeed,
                        showInchesPerSec = data.showInchesPerSec,
                        showGainOverlay = data.showGainOverlay,
                        isLoaded = true
                    )
                }
            }
        }
    }

    fun onMotionInput(
        rawDx: Double,
        rawDy: Double,
        dtMs: Double,
        sourceLabel: String
    ): TelemetrySample {
        val state = _uiState.value
        val sample = motionProcessor.processDelta(
            rawDx = rawDx,
            rawDy = rawDy,
            dtMs = dtMs,
            curve = state.compiledCurve,
            bypassEnabled = state.bypassEnabled,
            sourceLabel = sourceLabel,
            timestampMs = System.currentTimeMillis()
        )
        _telemetry.value = sample
        return sample
    }

    fun clearTelemetryIdle() {
        _telemetry.value = TelemetrySample(sourceLabel = "IDLE")
    }

    fun setHardwareMouseInfo(detected: Boolean, deviceName: String?) {
        _uiState.update {
            it.copy(
                hardwareMouseDetected = detected,
                hardwareMouseName = deviceName
            )
        }
    }

    fun updateActiveProfile(transform: (RawAccelProfile) -> RawAccelProfile) {
        val updated = transform(_uiState.value.activeProfile)
        applyAndPersistProfile(updated)
    }

    fun selectAccelMode(mode: AccelMode) {
        updateActiveProfile { current ->
            val defaultLut = if (current.lutPoints.size >= 2) current.lutPoints else RawAccelProfile().lutPoints
            current.copy(mode = mode, lutPoints = defaultLut)
        }
    }

    fun resetModeToDefaults() {
        val current = _uiState.value.activeProfile
        val presetMatch = RawAccelPresets.presets.firstOrNull { it.mode == current.mode }
            ?: RawAccelProfile(mode = current.mode)
        applyAndPersistProfile(
            presetMatch.copy(
                id = current.id,
                name = current.name,
                description = current.description
            )
        )
        showStatus("Reset ${current.mode.shortLabel} parameters to default")
    }

    fun loadProfile(profile: RawAccelProfile) {
        applyAndPersistProfile(profile)
        showStatus("Loaded \"${profile.name}\"")
    }

    fun saveCurrentProfileAs(name: String, description: String) {
        val trimmedName = name.trim().ifBlank { "Custom Curve" }
        val current = _uiState.value.activeProfile.copy(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            name = trimmedName,
            description = description.trim().ifBlank {
                "${_uiState.value.activeProfile.mode.displayName} profile"
            }
        )
        val updatedList = listOf(current) + _uiState.value.savedProfiles
        applyAndPersistProfile(current)
        viewModelScope.launch {
            repository.saveCustomProfiles(updatedList)
        }
        showStatus("Saved \"$trimmedName\"")
    }

    fun deleteSavedProfile(profileId: String) {
        val updatedList = _uiState.value.savedProfiles.filterNot { it.id == profileId }
        viewModelScope.launch {
            repository.saveCustomProfiles(updatedList)
        }
        showStatus("Profile deleted")
    }

    fun addLutPoint(x: Double, y: Double) {
        updateActiveProfile { profile ->
            val clampedX = x.coerceIn(0.0, _uiState.value.maxGraphSpeed)
            val clampedY = y.coerceIn(0.1, 6.0)
            val next = (profile.lutPoints + LutPoint(clampedX, clampedY)).sortedBy { it.x }
            profile.copy(lutPoints = next)
        }
    }

    fun updateLutPoint(index: Int, x: Double, y: Double) {
        updateActiveProfile { profile ->
            if (index !in profile.lutPoints.indices) return@updateActiveProfile profile
            val mutable = profile.lutPoints.toMutableList()
            mutable[index] = LutPoint(
                x = x.coerceIn(0.0, _uiState.value.maxGraphSpeed * 1.5),
                y = y.coerceIn(0.1, 6.0)
            )
            profile.copy(lutPoints = mutable.sortedBy { it.x })
        }
    }

    fun removeLutPoint(index: Int) {
        updateActiveProfile { profile ->
            if (profile.lutPoints.size <= 2 || index !in profile.lutPoints.indices) {
                return@updateActiveProfile profile
            }
            val mutable = profile.lutPoints.toMutableList()
            mutable.removeAt(index)
            profile.copy(lutPoints = mutable)
        }
    }

    fun toggleBypass() {
        val next = !_uiState.value.bypassEnabled
        _uiState.update { it.copy(bypassEnabled = next) }
        viewModelScope.launch {
            repository.setBypassEnabled(next)
        }
    }

    fun setMaxGraphSpeed(maxSpeed: Double) {
        _uiState.update {
            it.copy(
                maxGraphSpeed = maxSpeed,
                compiledCurve = RawAccelEngine.compile(
                    it.activeProfile,
                    maxCachedSpeed = maxOf(140.0, maxSpeed * 1.5)
                )
            )
        }
        viewModelScope.launch {
            repository.setMaxGraphSpeed(maxSpeed)
        }
    }

    fun toggleInchesPerSec() {
        val next = !_uiState.value.showInchesPerSec
        _uiState.update { it.copy(showInchesPerSec = next) }
        viewModelScope.launch {
            repository.setShowInchesPerSec(next)
        }
    }

    fun toggleGainOverlay() {
        val next = !_uiState.value.showGainOverlay
        _uiState.update { it.copy(showGainOverlay = next) }
        viewModelScope.launch {
            repository.setShowGainOverlay(next)
        }
    }

    fun exportActiveProfileJson(): String {
        return RawAccelJsonSerializer.toPcSettingsJson(_uiState.value.activeProfile)
    }

    fun importSettingsJson(jsonText: String): Boolean {
        val result = RawAccelJsonSerializer.parseProfileFromPcJson(jsonText)
        return result.fold(
            onSuccess = { imported ->
                val saved = listOf(imported) + _uiState.value.savedProfiles
                applyAndPersistProfile(imported)
                viewModelScope.launch {
                    repository.saveCustomProfiles(saved)
                }
                showStatus("Imported \"${imported.name}\"")
                true
            },
            onFailure = { err ->
                showStatus("Import failed: ${err.message ?: "Invalid JSON"}")
                false
            }
        )
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showStatus(msg: String) {
        _uiState.update { it.copy(statusBanner = msg) }
    }

    private fun applyAndPersistProfile(profile: RawAccelProfile) {
        val compiled = RawAccelEngine.compile(
            profile,
            maxCachedSpeed = maxOf(140.0, _uiState.value.maxGraphSpeed * 1.5)
        )
        _uiState.update {
            it.copy(
                activeProfile = profile,
                compiledCurve = compiled
            )
        }
        viewModelScope.launch {
            repository.saveActiveProfile(profile)
        }
    }
}
