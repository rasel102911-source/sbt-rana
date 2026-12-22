package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.firebase.configureAppCheck
import com.example.data.cloud.CloudMemory
import com.example.data.cloud.RiyaCloudRepository
import com.example.ui.ArchitectureViewModel
import com.example.ui.RiyaAppShell
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutGoogleAccount
import com.example.ui.cloud.CloudSyncViewModel
import com.example.ui.cloud.CloudUiState
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.onboarding.OnboardingViewModel
import com.example.ui.theme.RiyaTheme
import com.example.voice.notification.RiyaNotificationHelper
import com.example.voice.service.VoiceEngineController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Single-activity entry point for Riya (রিয়া).
 *
 * Initializes Firebase App Check before Compose/ViewModels, gates cloud sync
 * behind Google Sign-In via Credential Manager (`key(uid)`), routes first-launch
 * users through permission onboarding, then presents [RiyaAppShell].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var voiceEngineController: VoiceEngineController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleAutoStartIntent(intent)

        setContent {
            RiyaTheme {
                AppContent(
                    onOpenIntent = { target -> safeLaunchIntent(target) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAutoStartIntent(intent)
    }

    private fun handleAutoStartIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(RiyaNotificationHelper.EXTRA_AUTO_START_VOICE, false) == true) {
            intent.removeExtra(RiyaNotificationHelper.EXTRA_AUTO_START_VOICE)
            voiceEngineController.startStandbyService()
        }
    }

    private fun safeLaunchIntent(intent: Intent) {
        runCatching { startActivity(intent) }
    }
}

@Composable
private fun AppContent(
    onOpenIntent: (Intent) -> Unit,
) {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onSignedIn = { currentUser = auth.currentUser },
        )
    } else {
        key(user.uid) {
            SignedInAppShell(
                currentUser = user,
                onOpenIntent = onOpenIntent,
            )
        }
    }
}

@Composable
private fun SignedInAppShell(
    currentUser: FirebaseUser,
    onOpenIntent: (Intent) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudRepository = remember(context.applicationContext) {
        RiyaCloudRepository(context.applicationContext)
    }
    val cloudSyncViewModel: CloudSyncViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                CloudSyncViewModel(
                    repository = cloudRepository,
                    currentUserId = currentUser.uid,
                    displayName = currentUser.displayName ?: "SBT Rana",
                )
            }
        },
    )

    val architectureViewModel: ArchitectureViewModel = hiltViewModel()
    val uiState by architectureViewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudSyncViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(currentUser.uid, uiState.isPreferencesLoaded) {
        if (uiState.isPreferencesLoaded) {
            cloudSyncViewModel.syncProfile(
                voicePitch = uiState.voicePitch,
                speechRate = uiState.speechRate,
            )
        }
    }

    val cloudStatusText = when (val state = cloudState) {
        is CloudUiState.Loading -> "Connecting to cloud…"
        is CloudUiState.Success ->
            "Cloud synced · ${state.memories.size} memories · ${state.routines.size} routines"
        is CloudUiState.Error -> "Sync paused: ${state.message.take(48)}"
    }

    if (uiState.showOnboardingOverlay) {
        val onboardingViewModel: OnboardingViewModel = hiltViewModel()
        val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()

        OnboardingScreen(
            uiState = onboardingState,
            onNext = onboardingViewModel::nextStep,
            onBack = onboardingViewModel::previousStep,
            onRefreshCapabilities = onboardingViewModel::refreshCapabilities,
            onToggleBootPrompt = onboardingViewModel::setAutoPromptAfterBoot,
            onToggleDutyCycle = onboardingViewModel::setBatteryDutyCycleEnabled,
            onFinish = { startNow ->
                onboardingViewModel.finishOnboarding(
                    startServiceNow = startNow,
                    onFinished = architectureViewModel::closeOnboarding,
                )
            },
            onOpenIntent = onOpenIntent,
            accessibilityIntent = onboardingViewModel::accessibilityIntent,
            deviceAdminIntent = onboardingViewModel::deviceAdminIntent,
            batteryOptimizationIntent = onboardingViewModel::batteryOptimizationIntent,
            onSkipAll = if (uiState.hasCompletedOnboarding) {
                architectureViewModel::closeOnboarding
            } else {
                null
            },
        )
    } else {
        RiyaAppShell(
            uiState = uiState,
            onStartService = architectureViewModel::startStandbyService,
            onStopService = architectureViewModel::stopStandbyService,
            onToggleKillSwitch = architectureViewModel::toggleKillSwitch,
            onTriggerWakeTest = architectureViewModel::triggerManualWakeTest,
            onRefreshTiers = architectureViewModel::refreshPrivilegeStatus,
            onSubmitCommand = { command ->
                architectureViewModel.submitCommand(command)
                cloudSyncViewModel.syncMemory(
                    memoryId = "mem_${System.currentTimeMillis()}",
                    role = CloudMemory.ROLE_USER,
                    content = command,
                )
            },
            onConfirmPending = architectureViewModel::confirmPendingAction,
            onCancelPending = architectureViewModel::cancelPendingAction,
            onSpeakGreeting = architectureViewModel::speakGreeting,
            onStopTts = architectureViewModel::stopTts,
            onToggleTorch = architectureViewModel::toggleTorch,
            onReadScreen = architectureViewModel::readActiveScreen,
            onCameraFrameCaptured = architectureViewModel::analyzeCameraFrame,
            onClearMemories = {
                architectureViewModel.clearMemories()
                cloudSyncViewModel.clearCloudMemories()
            },
            onSaveVaultSecret = architectureViewModel::saveVaultSecret,
            onDeleteVaultSecret = architectureViewModel::deleteVaultSecret,
            onScheduleReminder = architectureViewModel::scheduleQuickReminder,
            onPitchChange = { pitch ->
                architectureViewModel.updateVoicePitch(pitch)
                cloudSyncViewModel.syncProfile(
                    voicePitch = pitch,
                    speechRate = uiState.speechRate,
                )
            },
            onRateChange = { rate ->
                architectureViewModel.updateSpeechRate(rate)
                cloudSyncViewModel.syncProfile(
                    voicePitch = uiState.voicePitch,
                    speechRate = rate,
                )
            },
            onApplyVoicePreset = { pitch, rate ->
                architectureViewModel.applyVoicePreset(pitch, rate)
                cloudSyncViewModel.syncProfile(
                    voicePitch = pitch,
                    speechRate = rate,
                )
            },
            onSelectVoice = architectureViewModel::selectVoice,
            onPreviewVoice = architectureViewModel::previewFemaleVoice,
            onToggleMorningRoutine = { enabled, hour ->
                architectureViewModel.toggleMorningRoutine(enabled, hour)
                cloudSyncViewModel.syncRoutine(
                    routineId = "morning",
                    title = "সুপ্রভাত ব্রিফিং",
                    scheduleHour = hour,
                    enabled = enabled,
                )
            },
            onToggleNightRoutine = { enabled, hour ->
                architectureViewModel.toggleNightRoutine(enabled, hour)
                cloudSyncViewModel.syncRoutine(
                    routineId = "night",
                    title = "শুভ রাত্রি রিমাইন্ডার",
                    scheduleHour = hour,
                    enabled = enabled,
                )
            },
            onToggleHydrationRoutine = { enabled ->
                architectureViewModel.toggleHydrationRoutine(enabled)
                cloudSyncViewModel.syncRoutine(
                    routineId = "hydration",
                    title = "পানি ও ব্রেক চেক-ইন",
                    scheduleHour = 10,
                    enabled = enabled,
                )
            },
            onOpenOnboarding = architectureViewModel::openOnboarding,
            onOpenIntent = onOpenIntent,
            accessibilityIntent = architectureViewModel::accessibilityIntent,
            deviceAdminIntent = architectureViewModel::deviceAdminIntent,
            batteryOptimizationIntent = architectureViewModel::batteryOptimizationIntent,
            appSettingsIntent = architectureViewModel::appSettingsIntent,
            signedInEmail = currentUser.email,
            cloudSyncStatus = cloudStatusText,
            onSignOut = {
                scope.launch {
                    signOutGoogleAccount(context)
                }
            },
        )
    }
}
