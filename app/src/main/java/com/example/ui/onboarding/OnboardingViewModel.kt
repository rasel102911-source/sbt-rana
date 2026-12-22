package com.example.ui.onboarding

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.capability.CapabilityReport
import com.example.capability.PrivilegeManager
import com.example.data.preferences.RiyaPreferencesRepository
import com.example.voice.service.VoiceEngineController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingStep(val index: Int) {
    WELCOME(0),
    MICROPHONE(1),
    NOTIFICATIONS(2),
    CAMERA(3),
    ELEVATION_TIERS(4),
    FINISH(5),
}

data class OnboardingUiState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val capabilityReport: CapabilityReport = CapabilityReport(),
    val autoPromptAfterBoot: Boolean = true,
    val batteryDutyCycleEnabled: Boolean = true,
) {
    val totalSteps: Int = OnboardingStep.entries.size
    val progressFraction: Float get() = (currentStep.index + 1).toFloat() / totalSteps.toFloat()
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val privilegeManager: PrivilegeManager,
    private val preferencesRepository: RiyaPreferencesRepository,
    private val voiceEngineController: VoiceEngineController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(capabilityReport = privilegeManager.refresh()),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun refreshCapabilities() {
        _uiState.update { it.copy(capabilityReport = privilegeManager.refresh()) }
    }

    fun nextStep() {
        val entries = OnboardingStep.entries
        val nextIndex = (_uiState.value.currentStep.index + 1).coerceAtMost(entries.lastIndex)
        _uiState.update { it.copy(currentStep = entries[nextIndex]) }
    }

    fun previousStep() {
        val entries = OnboardingStep.entries
        val prevIndex = (_uiState.value.currentStep.index - 1).coerceAtLeast(0)
        _uiState.update { it.copy(currentStep = entries[prevIndex]) }
    }

    fun setAutoPromptAfterBoot(enabled: Boolean) {
        _uiState.update { it.copy(autoPromptAfterBoot = enabled) }
        viewModelScope.launch {
            preferencesRepository.setAutoPromptAfterBoot(enabled)
        }
    }

    fun setBatteryDutyCycleEnabled(enabled: Boolean) {
        _uiState.update { it.copy(batteryDutyCycleEnabled = enabled) }
        viewModelScope.launch {
            preferencesRepository.setBatteryDutyCycleEnabled(enabled)
        }
    }

    fun finishOnboarding(startServiceNow: Boolean, onFinished: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            preferencesRepository.setAutoPromptAfterBoot(_uiState.value.autoPromptAfterBoot)
            preferencesRepository.setBatteryDutyCycleEnabled(_uiState.value.batteryDutyCycleEnabled)
            if (startServiceNow) {
                voiceEngineController.startStandbyService()
            }
            onFinished()
        }
    }

    fun accessibilityIntent(): Intent = privilegeManager.createAccessibilitySettingsIntent()
    fun deviceAdminIntent(): Intent = privilegeManager.createDeviceAdminIntent()
    fun batteryOptimizationIntent(): Intent = privilegeManager.createBatteryOptimizationSettingsIntent()
    fun appSettingsIntent(): Intent = privilegeManager.createAppDetailsSettingsIntent()
}
