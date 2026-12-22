package com.example.ui

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.device.DeviceControlManager
import com.example.brain.AiRepository
import com.example.brain.executor.CommandExecutor
import com.example.brain.executor.ExecutionSnapshot
import com.example.capability.CapabilityReport
import com.example.capability.PrivilegeManager
import com.example.comms.AndroidCommsController
import com.example.comms.ReminderSpec
import com.example.core.config.RiyaPersona
import com.example.core.persona.CompanionGreetingEngine
import com.example.core.persona.CompanionNudge
import com.example.data.memory.MemoryEntry
import com.example.data.memory.MemoryRepository
import com.example.data.preferences.RiyaPreferencesRepository
import com.example.data.vault.ApiVaultStore
import com.example.data.vault.AuditRecord
import com.example.data.vault.AuditVaultRepository
import com.example.data.vault.VaultSecretMeta
import com.example.routine.RiyaRoutineScheduler
import com.example.vision.PlaceholderVisionAnalyzer
import com.example.voice.audio.AudioEnvironmentSnapshot
import com.example.voice.audio.AudioFocusCoordinator
import com.example.voice.service.VoiceEngineController
import com.example.voice.tts.RiyaTtsEngine
import com.example.voice.tts.RiyaVoiceOption
import com.example.voice.wakeword.DutyCycleMode
import com.example.voice.wakeword.WakeWordState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubsystemModuleInfo(
    val packagePath: String,
    val title: String,
    val summary: String,
    val phaseBadge: String,
    val isReady: Boolean,
)

data class ArchitectureUiState(
    val isCloudAiEnabled: Boolean = false,
    val hasCompletedOnboarding: Boolean = true,
    val showOnboardingOverlay: Boolean = false,
    val isPreferencesLoaded: Boolean = false,
    val isServiceRunning: Boolean = false,
    val wakeWordState: WakeWordState = WakeWordState.Stopped,
    val dutyCycleMode: DutyCycleMode = DutyCycleMode.PAUSED,
    val batteryPercent: Int = -1,
    val isPowerSaveMode: Boolean = false,
    val micEnergyLevel: Float = 0f,
    val audioEnvironment: AudioEnvironmentSnapshot = AudioEnvironmentSnapshot(),
    val serviceError: String? = null,
    val lastReply: String? = null,
    val executionSnapshot: ExecutionSnapshot = ExecutionSnapshot(),
    val ttsVoiceLabel: String = "Initializing…",
    val isTtsSpeaking: Boolean = false,
    val availableVoices: List<RiyaVoiceOption> = emptyList(),
    val voicePitch: Float = RiyaPersona.DEFAULT_FEMALE_PITCH,
    val speechRate: Float = RiyaPersona.DEFAULT_FEMALE_RATE,
    val preferredVoiceName: String? = null,
    val morningRoutineEnabled: Boolean = false,
    val morningRoutineHour: Int = 8,
    val nightRoutineEnabled: Boolean = false,
    val nightRoutineHour: Int = 22,
    val hydrationNudgeEnabled: Boolean = false,
    val isTorchOn: Boolean = false,
    val memoryCount: Int = 0,
    val recentMemories: List<MemoryEntry> = emptyList(),
    val recentAuditLogs: List<AuditRecord> = emptyList(),
    val vaultSecrets: List<VaultSecretMeta> = emptyList(),
    val companionNudge: CompanionNudge? = null,
    val visionStatusText: String? = null,
    val capabilityReport: CapabilityReport = CapabilityReport(),
    val subsystems: List<SubsystemModuleInfo> = defaultSubsystems(),
) {
    val isPausedByUser: Boolean get() = wakeWordState is WakeWordState.PausedByUser
}

private fun defaultSubsystems(): List<SubsystemModuleInfo> = listOf(
    SubsystemModuleInfo(
        packagePath = "core/ · di/",
        title = "Foundation, Persona & Hilt DI",
        summary = "Dispatchers, ApplicationScope, PrivilegeTier models, Confirmation Gate schema.",
        phaseBadge = "P1 LIVE",
        isReady = true,
    ),
    SubsystemModuleInfo(
        packagePath = "capability/ · voice/ · onboarding",
        title = "Privilege Manager, Onboarding & Wake Engine",
        summary = "4-tier inspector, DataStore onboarding wizard, mic|specialUse FGS, AudioFocus & battery duty cycle.",
        phaseBadge = "P2 LIVE",
        isReady = true,
    ),
    SubsystemModuleInfo(
        packagePath = "brain/",
        title = "Tool Schema, Multi-Step Executor & Offline Fallback",
        summary = "Canonical JSON Schema, Bangla/English chained intent parser, Confirmation Gate executor.",
        phaseBadge = "P3 LIVE",
        isReady = true,
    ),
    SubsystemModuleInfo(
        packagePath = "automation/ · vision/ · comms/",
        title = "Device, Accessibility, Vision & TTS Queue",
        summary = "Torch/volume/brightness/apps, screen reader, vision pipeline, bilingual TTS barge-in, safe dial/SMS.",
        phaseBadge = "P4 LIVE",
        isReady = true,
    ),
    SubsystemModuleInfo(
        packagePath = "data/db · data/memory · data/vault",
        title = "Room Memory DB & Encrypted Audit Vault",
        summary = "Room conversation memory + AndroidKeyStore AES-256-GCM encrypted audit log.",
        phaseBadge = "P4 LIVE",
        isReady = true,
    ),
    SubsystemModuleInfo(
        packagePath = "ui/",
        title = "Minimalist Riya Cockpit UI",
        summary = "Live waveform, permission health dashboard, action log (no floating bubble).",
        phaseBadge = "P5 LIVE",
        isReady = true,
    ),
)

@HiltViewModel
class ArchitectureViewModel @Inject constructor(
    private val aiRepository: AiRepository,
    private val commandExecutor: CommandExecutor,
    private val privilegeManager: PrivilegeManager,
    private val preferencesRepository: RiyaPreferencesRepository,
    private val voiceEngineController: VoiceEngineController,
    private val audioFocusCoordinator: AudioFocusCoordinator,
    private val ttsEngine: RiyaTtsEngine,
    private val deviceControlManager: DeviceControlManager,
    private val memoryRepository: MemoryRepository,
    private val auditVaultRepository: AuditVaultRepository,
    private val apiVaultStore: ApiVaultStore,
    private val companionGreetingEngine: CompanionGreetingEngine,
    private val commsController: AndroidCommsController,
    private val routineScheduler: RiyaRoutineScheduler,
    private val visionAnalyzer: PlaceholderVisionAnalyzer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArchitectureUiState(
            isCloudAiEnabled = aiRepository.isLiveCloudAiEnabled,
            capabilityReport = privilegeManager.refresh(),
            audioEnvironment = audioFocusCoordinator.refreshAudioMode(),
            companionNudge = companionGreetingEngine.buildContextualGreeting(
                batteryPercent = deviceControlManager.readBatterySnapshot().percent,
                isPowerSaveMode = false,
            ),
        ),
    )
    val uiState: StateFlow<ArchitectureUiState> = _uiState.asStateFlow()

    init {
        ttsEngine.warmUp()
        observePreferences()
        observeVoiceEngine()
        observeWakeDetections()
        observeCommandExecutor()
        observePhaseFourStreams()
        observeVaultSecrets()
    }

    private fun observeVaultSecrets() {
        viewModelScope.launch {
            apiVaultStore.storedSecretMeta.collect { list ->
                _uiState.update { it.copy(vaultSecrets = list) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                ttsEngine.applyPreferences(
                    pitch = prefs.voicePitch,
                    rate = prefs.speechRate,
                    preferredVoiceName = prefs.preferredVoiceName,
                )
                _uiState.update { state ->
                    state.copy(
                        hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                        isPreferencesLoaded = true,
                        showOnboardingOverlay = if (!state.isPreferencesLoaded) {
                            !prefs.hasCompletedOnboarding
                        } else {
                            state.showOnboardingOverlay
                        },
                        voicePitch = prefs.voicePitch,
                        speechRate = prefs.speechRate,
                        preferredVoiceName = prefs.preferredVoiceName,
                        morningRoutineEnabled = prefs.morningRoutineEnabled,
                        morningRoutineHour = prefs.morningRoutineHour,
                        nightRoutineEnabled = prefs.nightRoutineEnabled,
                        nightRoutineHour = prefs.nightRoutineHour,
                        hydrationNudgeEnabled = prefs.hydrationNudgeEnabled,
                    )
                }
            }
        }
    }

    private fun observeVoiceEngine() {
        viewModelScope.launch {
            combine(
                voiceEngineController.isServiceRunning,
                voiceEngineController.wakeWordState,
                voiceEngineController.dutyCycleMode,
                voiceEngineController.batteryPercent,
                voiceEngineController.isPowerSaveMode,
            ) { running, wakeState, dutyCycle, battery, powerSave ->
                VoiceTelemetryBundle(running, wakeState, dutyCycle, battery, powerSave)
            }.collect { bundle ->
                _uiState.update { state ->
                    state.copy(
                        isServiceRunning = bundle.running,
                        wakeWordState = bundle.wakeState,
                        dutyCycleMode = bundle.dutyCycle,
                        batteryPercent = bundle.battery,
                        isPowerSaveMode = bundle.powerSave,
                        audioEnvironment = audioFocusCoordinator.refreshAudioMode(),
                        companionNudge = companionGreetingEngine.buildContextualGreeting(
                            batteryPercent = bundle.battery,
                            isPowerSaveMode = bundle.powerSave,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            voiceEngineController.lastError.collect { err ->
                _uiState.update { it.copy(serviceError = err) }
            }
        }
        viewModelScope.launch {
            voiceEngineController.micEnergyLevel.collect { rms ->
                _uiState.update { it.copy(micEnergyLevel = rms) }
            }
        }
    }

    private fun observeWakeDetections() {
        viewModelScope.launch {
            voiceEngineController.wakeDetections.collect { detection ->
                val tag = if (detection.isManualTest) "[Wake Test]" else "[Wake Detected]"
                ttsEngine.enqueue(RiyaPersona.WAKE_ACK_BN)
                _uiState.update { it.copy(lastReply = "$tag ${RiyaPersona.WAKE_ACK_BN}") }
            }
        }
    }

    private fun observeCommandExecutor() {
        viewModelScope.launch {
            commandExecutor.state.collect { snapshot ->
                _uiState.update { it.copy(executionSnapshot = snapshot) }
            }
        }
    }

    private fun observePhaseFourStreams() {
        viewModelScope.launch {
            ttsEngine.activeVoiceLabel.collect { label ->
                _uiState.update { it.copy(ttsVoiceLabel = label) }
            }
        }
        viewModelScope.launch {
            ttsEngine.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isTtsSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            ttsEngine.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
        viewModelScope.launch {
            deviceControlManager.isTorchOn.collect { on ->
                _uiState.update { it.copy(isTorchOn = on) }
            }
        }
        viewModelScope.launch {
            memoryRepository.observeRecentMemories(limit = 50).collect { memories ->
                _uiState.update { it.copy(memoryCount = memories.size, recentMemories = memories) }
            }
        }
        viewModelScope.launch {
            auditVaultRepository.observeAuditLog().collect { records ->
                _uiState.update { it.copy(recentAuditLogs = records) }
            }
        }
    }

    fun refreshPrivilegeStatus() {
        _uiState.update {
            it.copy(
                capabilityReport = privilegeManager.refresh(),
                audioEnvironment = audioFocusCoordinator.refreshAudioMode(),
            )
        }
    }

    fun startStandbyService() {
        refreshPrivilegeStatus()
        voiceEngineController.startStandbyService()
    }

    fun stopStandbyService() {
        voiceEngineController.stopStandby()
    }

    fun toggleKillSwitch() {
        if (_uiState.value.isPausedByUser) {
            ttsEngine.setMuted(false)
            voiceEngineController.resumeStandby()
        } else {
            ttsEngine.stopImmediately()
            voiceEngineController.pauseStandby()
            _uiState.update { it.copy(lastReply = RiyaPersona.STOP_ACK_BN) }
        }
    }

    fun triggerManualWakeTest() {
        if (_uiState.value.isPausedByUser) return
        if (!_uiState.value.isServiceRunning) {
            voiceEngineController.startStandbyService()
        }
        voiceEngineController.triggerManualWakeTest()
    }

    fun testPlaceholderBrain() {
        if (_uiState.value.isPausedByUser) return
        submitCommand("অজানা প্রশ্ন পরীক্ষা")
    }

    fun submitCommand(command: String) {
        viewModelScope.launch {
            commandExecutor.submitCommand(command)
        }
    }

    fun confirmPendingAction(confirmationId: String) {
        viewModelScope.launch {
            commandExecutor.confirmPendingAction(confirmationId)
        }
    }

    fun cancelPendingAction(confirmationId: String) {
        viewModelScope.launch {
            commandExecutor.cancelPendingAction(confirmationId)
        }
    }

    fun speakGreeting() {
        ttsEngine.setMuted(false)
        ttsEngine.enqueue(RiyaPersona.WAKE_ACK_BN)
    }

    fun stopTts() {
        ttsEngine.stopImmediately()
    }

    fun toggleTorch() {
        val next = !_uiState.value.isTorchOn
        val out = deviceControlManager.setTorch(next)
        _uiState.update { it.copy(lastReply = out.messageBnEn) }
    }

    fun readActiveScreen() {
        val result = visionAnalyzer.inspectActiveScreen()
        _uiState.update { it.copy(visionStatusText = result.descriptionBnEn) }
    }

    fun analyzeCameraFrame(jpegBytes: ByteArray) {
        viewModelScope.launch {
            val result = visionAnalyzer.describeScene(jpegBytes, "What is in front of me?")
            _uiState.update { it.copy(visionStatusText = result.descriptionBnEn) }
            ttsEngine.enqueue(result.descriptionBnEn)
        }
    }

    fun clearMemories() {
        viewModelScope.launch {
            memoryRepository.clearAll()
        }
    }

    fun saveVaultSecret(alias: String, secretValue: String) {
        viewModelScope.launch {
            apiVaultStore.saveSecret(alias, secretValue)
        }
    }

    fun deleteVaultSecret(alias: String) {
        viewModelScope.launch {
            apiVaultStore.deleteSecret(alias)
        }
    }

    fun scheduleQuickReminder() {
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + 60L * 60L * 1000L
            val scheduled = commsController.scheduleReminder(
                ReminderSpec(
                    id = "quick_reminder",
                    title = "Riya Reminder — রানা ভাই",
                    triggerAtEpochMs = triggerAt,
                    spokenMessageBn = "রানা ভাই, আপনার রিমাইন্ডারের সময় হয়েছে।",
                ),
            )
            val feedback = if (scheduled) {
                "১ ঘণ্টা পরের জন্য রিমাইন্ডার অ্যালার্ম খুলেছি, রানা ভাই।"
            } else {
                "রিমাইন্ডার অ্যালার্ম খোলা যায়নি — ক্লক অ্যাপ পরীক্ষা করুন।"
            }
            _uiState.update { it.copy(lastReply = feedback) }
        }
    }

    fun updateVoicePitch(pitch: Float) {
        ttsEngine.setPitch(pitch)
        _uiState.update { it.copy(voicePitch = pitch) }
        viewModelScope.launch { preferencesRepository.setVoicePitch(pitch) }
    }

    fun updateSpeechRate(rate: Float) {
        ttsEngine.setSpeechRate(rate)
        _uiState.update { it.copy(speechRate = rate) }
        viewModelScope.launch { preferencesRepository.setSpeechRate(rate) }
    }

    fun applyVoicePreset(pitch: Float, rate: Float) {
        ttsEngine.setPitch(pitch)
        ttsEngine.setSpeechRate(rate)
        _uiState.update { it.copy(voicePitch = pitch, speechRate = rate) }
        viewModelScope.launch {
            preferencesRepository.setVoicePitch(pitch)
            preferencesRepository.setSpeechRate(rate)
        }
        ttsEngine.previewCurrentVoice()
    }

    fun selectVoice(voiceId: String?) {
        ttsEngine.selectVoiceById(voiceId)
        _uiState.update { it.copy(preferredVoiceName = voiceId) }
        viewModelScope.launch { preferencesRepository.setPreferredVoiceName(voiceId) }
    }

    fun previewFemaleVoice() {
        ttsEngine.previewCurrentVoice()
    }

    fun toggleMorningRoutine(enabled: Boolean, hour: Int) {
        routineScheduler.syncMorningRoutine(enabled, hour)
        viewModelScope.launch { preferencesRepository.setMorningRoutine(enabled, hour) }
    }

    fun toggleNightRoutine(enabled: Boolean, hour: Int) {
        routineScheduler.syncNightRoutine(enabled, hour)
        viewModelScope.launch { preferencesRepository.setNightRoutine(enabled, hour) }
    }

    fun toggleHydrationRoutine(enabled: Boolean) {
        routineScheduler.syncHydrationRoutine(enabled)
        viewModelScope.launch { preferencesRepository.setHydrationNudgeEnabled(enabled) }
    }

    fun openOnboarding() {
        refreshPrivilegeStatus()
        _uiState.update { it.copy(showOnboardingOverlay = true) }
    }

    fun closeOnboarding() {
        refreshPrivilegeStatus()
        _uiState.update { it.copy(showOnboardingOverlay = false, hasCompletedOnboarding = true) }
    }

    fun accessibilityIntent(): Intent = privilegeManager.createAccessibilitySettingsIntent()
    fun deviceAdminIntent(): Intent = privilegeManager.createDeviceAdminIntent()
    fun batteryOptimizationIntent(): Intent = privilegeManager.createBatteryOptimizationSettingsIntent()
    fun appSettingsIntent(): Intent = privilegeManager.createAppDetailsSettingsIntent()

    private data class VoiceTelemetryBundle(
        val running: Boolean,
        val wakeState: WakeWordState,
        val dutyCycle: DutyCycleMode,
        val battery: Int,
        val powerSave: Boolean,
    )
}
