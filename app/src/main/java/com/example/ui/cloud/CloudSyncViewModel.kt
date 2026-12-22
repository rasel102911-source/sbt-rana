package com.example.ui.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudMemory
import com.example.data.cloud.CloudRoutine
import com.example.data.cloud.OperationType
import com.example.data.cloud.RiyaCloudRepository
import com.example.data.cloud.UserProfile
import com.example.data.cloud.handleFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState {
    data object Loading : CloudUiState
    data class Success(
        val profile: UserProfile?,
        val memories: List<CloudMemory>,
        val routines: List<CloudRoutine>,
    ) : CloudUiState

    data class Error(val message: String) : CloudUiState
}

/**
 * User-scoped ViewModel keyed by Firebase Auth `uid` inside Compose (`viewModel(key = uid)`).
 * Automatically disposes Firestore snapshot listeners when the user signs out or switches accounts.
 */
class CloudSyncViewModel(
    private val repository: RiyaCloudRepository,
    private val currentUserId: String,
    private val displayName: String,
) : ViewModel() {

    val uiState: StateFlow<CloudUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeMemories(currentUserId),
        repository.observeRoutines(currentUserId),
    ) { profile, memories, routines ->
        CloudUiState.Success(
            profile = profile,
            memories = memories,
            routines = routines,
        ) as CloudUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError != null) {
                handleFirestoreError(
                    firestoreError,
                    OperationType.LIST,
                    "${RiyaCloudRepository.COLLECTION_USERS}/$currentUserId",
                )
                emit(CloudUiState.Error(firestoreError.message ?: "Cloud sync permission error"))
            } else if (error is CancellationException) {
                throw error
            } else {
                emit(CloudUiState.Error(error.message ?: "Cloud sync unavailable"))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CloudUiState.Loading,
        )

    fun syncProfile(
        voicePitch: Float,
        speechRate: Float,
        preferredAddress: String = "রানা ভাই",
    ) {
        viewModelScope.launch {
            repository.updateVoiceSettings(
                displayName = displayName.ifBlank { "SBT Rana" },
                preferredAddress = preferredAddress,
                voicePitch = voicePitch,
                speechRate = speechRate,
            )
        }
    }

    fun syncMemory(memoryId: String, role: String, content: String) {
        viewModelScope.launch {
            repository.addMemory(
                memoryId = memoryId,
                role = role,
                content = content,
            )
        }
    }

    fun clearCloudMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
        }
    }

    fun syncRoutine(
        routineId: String,
        title: String,
        scheduleHour: Int,
        scheduleMinute: Int = 0,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            repository.upsertRoutine(
                routineId = routineId,
                title = title,
                scheduleHour = scheduleHour,
                scheduleMinute = scheduleMinute,
                enabled = enabled,
            )
        }
    }
}
