package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HangarModule
import com.example.data.MissionRun
import com.example.data.PilotProfile
import com.example.data.PilotRepository
import com.example.data.SectorId
import com.example.data.ShipId
import com.example.data.StarfighterSpec
import com.example.game.RunResultSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
  private val repository: PilotRepository,
  private val currentUserId: String,
  defaultCallsign: String?,
) : ViewModel() {

  private val _selectedSector = MutableStateFlow(SectorId.OUTER_RIM)
  val selectedSector: StateFlow<SectorId> = _selectedSector.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  val profileState: StateFlow<UiState<PilotProfile>> =
    repository
      .observeProfile(currentUserId)
      .map<PilotProfile?, UiState<PilotProfile>> { profile ->
        if (profile != null) UiState.Success(profile) else UiState.Loading
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing pilot profile", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load pilot profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val runsState: StateFlow<UiState<List<MissionRun>>> =
    repository
      .observeRuns(currentUserId)
      .map<List<MissionRun>, UiState<List<MissionRun>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing mission runs", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load mission runs"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  init {
    viewModelScope.launch {
      val result = repository.ensureProfileExists(currentUserId, defaultCallsign)
      result.onFailure { e ->
        _feedbackMessage.value = e.localizedMessage ?: "Unable to initialize pilot profile"
      }
    }
  }

  fun selectSector(sectorId: SectorId) {
    _selectedSector.value = sectorId
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun retryProfileInit(defaultCallsign: String?) {
    viewModelScope.launch {
      val result = repository.ensureProfileExists(currentUserId, defaultCallsign)
      result.onFailure { e ->
        _feedbackMessage.value = e.localizedMessage ?: "Unable to connect to cloud profile"
      }
    }
  }

  fun recordRun(summary: RunResultSummary) {
    val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
    viewModelScope.launch {
      _isMutating.value = true
      val result =
        repository.recordRun(
          userId = currentUserId,
          currentProfile = currentProfile,
          shipId = summary.ship.shipId,
          sectorId = summary.sector.sectorId,
          score = summary.score,
          waveReached = summary.waveReached,
          kills = summary.kills,
          creditsEarned = summary.creditsEarned,
          durationSeconds = summary.durationSeconds,
          victory = summary.victory,
          weaponsSummary = summary.weaponsSummary,
        )
      _isMutating.value = false
      result
        .onSuccess {
          _feedbackMessage.value =
            "Sortie logged: +${summary.creditsEarned} Salvage Credits synced."
        }
        .onFailure { e ->
          _feedbackMessage.value = e.localizedMessage ?: "Failed to sync mission record"
        }
    }
  }

  fun upgradeModule(module: HangarModule) {
    val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
    val level = currentProfile.levelFor(module)
    if (level >= module.maxLevel) {
      _feedbackMessage.value = "${module.title} is already maxed."
      return
    }
    val cost = module.costForNextLevel(level)
    if (currentProfile.credits < cost) {
      _feedbackMessage.value = "Need $cost Credits to upgrade ${module.title}."
      return
    }
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.upgradeModule(currentUserId, currentProfile, module)
      _isMutating.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "${module.title} upgraded to Lv.${level + 1}"
        }
        .onFailure { e ->
          _feedbackMessage.value = e.localizedMessage ?: "Upgrade failed"
        }
    }
  }

  fun selectOrUnlockShip(spec: StarfighterSpec) {
    val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
    val unlocked = currentProfile.unlockedShips.contains(spec.shipId.id)
    if (!unlocked && currentProfile.credits < spec.unlockCost) {
      _feedbackMessage.value = "Need ${spec.unlockCost} Credits to unlock ${spec.name}."
      return
    }
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.selectOrUnlockShip(currentUserId, currentProfile, spec)
      _isMutating.value = false
      result
        .onSuccess {
          _feedbackMessage.value =
            if (unlocked) "${spec.name} set as active interceptor."
            else "${spec.name} unlocked and equipped!"
        }
        .onFailure { e ->
          _feedbackMessage.value = e.localizedMessage ?: "Failed to update starfighter"
        }
    }
  }

  fun updatePreferences(
    callsign: String,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    screenShakeEnabled: Boolean,
  ) {
    val trimmed = callsign.trim()
    if (trimmed.isEmpty() || trimmed.length > 24) {
      _feedbackMessage.value = "Callsign must be 1–24 characters."
      return
    }
    viewModelScope.launch {
      _isMutating.value = true
      val result =
        repository.updatePreferences(
          userId = currentUserId,
          callsign = trimmed,
          soundEnabled = soundEnabled,
          hapticsEnabled = hapticsEnabled,
          screenShakeEnabled = screenShakeEnabled,
        )
      _isMutating.value = false
      result
        .onSuccess { _feedbackMessage.value = "Pilot preferences saved." }
        .onFailure { e ->
          _feedbackMessage.value = e.localizedMessage ?: "Failed to save preferences"
        }
    }
  }

  fun deleteRun(runId: String) {
    viewModelScope.launch {
      val result = repository.deleteRun(currentUserId, runId)
      result.onFailure { e ->
        _feedbackMessage.value = e.localizedMessage ?: "Failed to delete mission record"
      }
    }
  }

  private companion object {
    const val TAG = "MainViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
