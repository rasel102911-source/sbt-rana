package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.ConfirmationGateDialog
import com.example.ui.screens.ActionLogScreen
import com.example.ui.screens.HealthDashboardScreen
import com.example.ui.screens.RoutinesSettingsScreen
import com.example.ui.screens.VoiceHomeScreen
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian

enum class RiyaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    VOICE("Voice", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_voice"),
    ROUTINES("Routines", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_routines"),
    HEALTH("Health", Icons.Filled.HealthAndSafety, Icons.Outlined.HealthAndSafety, "nav_health"),
    LOG("Log", Icons.Filled.History, Icons.Outlined.History, "nav_log"),
}

/**
 * Adaptive minimalist shell for Riya (রিয়া).
 *
 * Uses bottom [NavigationBar] on compact phones and [NavigationRail] on
 * tablets/expanded screens (>= 600.dp). No floating bubble or overlay is used.
 */
@Composable
fun RiyaAppShell(
    uiState: ArchitectureUiState,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onToggleKillSwitch: () -> Unit,
    onTriggerWakeTest: () -> Unit,
    onRefreshTiers: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onConfirmPending: (String) -> Unit,
    onCancelPending: (String) -> Unit,
    onSpeakGreeting: () -> Unit,
    onStopTts: () -> Unit,
    onToggleTorch: () -> Unit,
    onReadScreen: () -> Unit,
    onCameraFrameCaptured: (ByteArray) -> Unit,
    onClearMemories: () -> Unit,
    onSaveVaultSecret: (alias: String, secret: String) -> Unit,
    onDeleteVaultSecret: (alias: String) -> Unit,
    onScheduleReminder: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onApplyVoicePreset: (pitch: Float, rate: Float) -> Unit,
    onSelectVoice: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onToggleMorningRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleNightRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleHydrationRoutine: (enabled: Boolean) -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenIntent: (Intent) -> Unit,
    accessibilityIntent: () -> Intent,
    deviceAdminIntent: () -> Intent,
    batteryOptimizationIntent: () -> Intent,
    appSettingsIntent: () -> Intent,
    signedInEmail: String? = null,
    cloudSyncStatus: String = "Synced",
    onSignOut: (() -> Unit)? = null,
) {
    var activeTab by rememberSaveable { mutableStateOf(RiyaTab.VOICE) }

    BackHandler(enabled = activeTab != RiyaTab.VOICE) {
        activeTab = RiyaTab.VOICE
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = RiyaObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(containerColor = RiyaMidnight) {
                        RiyaTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RiyaObsidian,
                                    selectedTextColor = RiyaCyan,
                                    indicatorColor = RiyaCyan,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        RiyaTabContent(
                            activeTab = activeTab,
                            uiState = uiState,
                            onStartService = onStartService,
                            onStopService = onStopService,
                            onToggleKillSwitch = onToggleKillSwitch,
                            onTriggerWakeTest = onTriggerWakeTest,
                            onRefreshTiers = onRefreshTiers,
                            onSubmitCommand = onSubmitCommand,
                            onSpeakGreeting = onSpeakGreeting,
                            onStopTts = onStopTts,
                            onToggleTorch = onToggleTorch,
                            onReadScreen = onReadScreen,
                            onCameraFrameCaptured = onCameraFrameCaptured,
                            onClearMemories = onClearMemories,
                            onSaveVaultSecret = onSaveVaultSecret,
                            onDeleteVaultSecret = onDeleteVaultSecret,
                            onScheduleReminder = onScheduleReminder,
                            onPitchChange = onPitchChange,
                            onRateChange = onRateChange,
                            onApplyVoicePreset = onApplyVoicePreset,
                            onSelectVoice = onSelectVoice,
                            onPreviewVoice = onPreviewVoice,
                            onToggleMorningRoutine = onToggleMorningRoutine,
                            onToggleNightRoutine = onToggleNightRoutine,
                            onToggleHydrationRoutine = onToggleHydrationRoutine,
                            onOpenOnboarding = onOpenOnboarding,
                            onOpenIntent = onOpenIntent,
                            accessibilityIntent = accessibilityIntent,
                            deviceAdminIntent = deviceAdminIntent,
                            batteryOptimizationIntent = batteryOptimizationIntent,
                            appSettingsIntent = appSettingsIntent,
                            signedInEmail = signedInEmail,
                            cloudSyncStatus = cloudSyncStatus,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = RiyaObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = RiyaMidnight,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        RiyaTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RiyaObsidian,
                                    selectedTextColor = RiyaCyan,
                                    indicatorColor = RiyaCyan,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    RiyaTabContent(
                        activeTab = activeTab,
                        uiState = uiState,
                        onStartService = onStartService,
                        onStopService = onStopService,
                        onToggleKillSwitch = onToggleKillSwitch,
                        onTriggerWakeTest = onTriggerWakeTest,
                        onRefreshTiers = onRefreshTiers,
                        onSubmitCommand = onSubmitCommand,
                        onSpeakGreeting = onSpeakGreeting,
                        onStopTts = onStopTts,
                        onToggleTorch = onToggleTorch,
                        onReadScreen = onReadScreen,
                        onCameraFrameCaptured = onCameraFrameCaptured,
                        onClearMemories = onClearMemories,
                        onSaveVaultSecret = onSaveVaultSecret,
                        onDeleteVaultSecret = onDeleteVaultSecret,
                        onScheduleReminder = onScheduleReminder,
                        onPitchChange = onPitchChange,
                        onRateChange = onRateChange,
                        onApplyVoicePreset = onApplyVoicePreset,
                        onSelectVoice = onSelectVoice,
                        onPreviewVoice = onPreviewVoice,
                        onToggleMorningRoutine = onToggleMorningRoutine,
                        onToggleNightRoutine = onToggleNightRoutine,
                        onToggleHydrationRoutine = onToggleHydrationRoutine,
                        onOpenOnboarding = onOpenOnboarding,
                        onOpenIntent = onOpenIntent,
                        accessibilityIntent = accessibilityIntent,
                        deviceAdminIntent = deviceAdminIntent,
                        batteryOptimizationIntent = batteryOptimizationIntent,
                        appSettingsIntent = appSettingsIntent,
                        signedInEmail = signedInEmail,
                        cloudSyncStatus = cloudSyncStatus,
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }

    // Global Confirmation Gate modal protecting high-impact actions across all tabs.
    uiState.executionSnapshot.pendingConfirmation?.let { pendingRequest ->
        ConfirmationGateDialog(
            request = pendingRequest,
            onConfirm = onConfirmPending,
            onCancel = onCancelPending,
        )
    }
}

@Composable
private fun RiyaTabContent(
    activeTab: RiyaTab,
    uiState: ArchitectureUiState,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onToggleKillSwitch: () -> Unit,
    onTriggerWakeTest: () -> Unit,
    onRefreshTiers: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onSpeakGreeting: () -> Unit,
    onStopTts: () -> Unit,
    onToggleTorch: () -> Unit,
    onReadScreen: () -> Unit,
    onCameraFrameCaptured: (ByteArray) -> Unit,
    onClearMemories: () -> Unit,
    onSaveVaultSecret: (alias: String, secret: String) -> Unit,
    onDeleteVaultSecret: (alias: String) -> Unit,
    onScheduleReminder: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onApplyVoicePreset: (pitch: Float, rate: Float) -> Unit,
    onSelectVoice: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onToggleMorningRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleNightRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleHydrationRoutine: (enabled: Boolean) -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenIntent: (Intent) -> Unit,
    accessibilityIntent: () -> Intent,
    deviceAdminIntent: () -> Intent,
    batteryOptimizationIntent: () -> Intent,
    appSettingsIntent: () -> Intent,
    signedInEmail: String?,
    cloudSyncStatus: String,
    onSignOut: (() -> Unit)?,
) {
    when (activeTab) {
        RiyaTab.VOICE -> VoiceHomeScreen(
            uiState = uiState,
            onStartService = onStartService,
            onStopService = onStopService,
            onToggleKillSwitch = onToggleKillSwitch,
            onTriggerWakeTest = onTriggerWakeTest,
            onSubmitCommand = onSubmitCommand,
            onSpeakGreeting = onSpeakGreeting,
            onStopTts = onStopTts,
            onToggleTorch = onToggleTorch,
            onReadScreen = onReadScreen,
            onCameraFrameCaptured = onCameraFrameCaptured,
            onOpenOnboarding = onOpenOnboarding,
            onScheduleReminder = onScheduleReminder,
        )
        RiyaTab.ROUTINES -> RoutinesSettingsScreen(
            uiState = uiState,
            onPitchChange = onPitchChange,
            onRateChange = onRateChange,
            onApplyPreset = onApplyVoicePreset,
            onSelectVoice = onSelectVoice,
            onPreviewVoice = onPreviewVoice,
            onToggleMorningRoutine = onToggleMorningRoutine,
            onToggleNightRoutine = onToggleNightRoutine,
            onToggleHydrationRoutine = onToggleHydrationRoutine,
            signedInEmail = signedInEmail,
            cloudSyncStatus = cloudSyncStatus,
            onSignOut = onSignOut,
        )
        RiyaTab.HEALTH -> HealthDashboardScreen(
            uiState = uiState,
            onRefreshTiers = onRefreshTiers,
            onOpenOnboarding = onOpenOnboarding,
            onOpenIntent = onOpenIntent,
            accessibilityIntent = accessibilityIntent,
            deviceAdminIntent = deviceAdminIntent,
            batteryOptimizationIntent = batteryOptimizationIntent,
            appSettingsIntent = appSettingsIntent,
        )
        RiyaTab.LOG -> ActionLogScreen(
            auditLogs = uiState.recentAuditLogs,
            memories = uiState.recentMemories,
            vaultSecrets = uiState.vaultSecrets,
            onClearMemories = onClearMemories,
            onSaveSecret = onSaveVaultSecret,
            onDeleteSecret = onDeleteVaultSecret,
        )
    }
}
