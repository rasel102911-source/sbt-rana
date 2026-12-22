package com.example.ui.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaEmeraldContainer
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onRefreshCapabilities: () -> Unit,
    onToggleBootPrompt: (Boolean) -> Unit,
    onToggleDutyCycle: (Boolean) -> Unit,
    onFinish: (startServiceNow: Boolean) -> Unit,
    onOpenIntent: (Intent) -> Unit,
    accessibilityIntent: () -> Intent,
    deviceAdminIntent: () -> Intent,
    batteryOptimizationIntent: () -> Intent,
    onSkipAll: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh OS permission statuses automatically whenever user returns from Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshCapabilities()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = uiState.currentStep.index > 0) {
        onBack()
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRefreshCapabilities()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRefreshCapabilities()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRefreshCapabilities()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(RiyaMidnight, RiyaObsidian, RiyaObsidian),
                    ),
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                // Top step header + progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (uiState.currentStep.index > 0) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("onboarding_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Previous step",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Text(
                        text = "STEP ${uiState.currentStep.index + 1} OF ${uiState.totalSteps}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RiyaCyan,
                    )

                    if (onSkipAll != null && uiState.currentStep != OnboardingStep.FINISH) {
                        TextButton(
                            onClick = onSkipAll,
                            modifier = Modifier.testTag("onboarding_skip_all_button"),
                        ) {
                            Text(
                                text = "Close",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { uiState.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = RiyaCyan,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Animated step body
                AnimatedContent(
                    targetState = uiState.currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "onboarding_step",
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when (step) {
                            OnboardingStep.WELCOME -> WelcomeStepContent()

                            OnboardingStep.MICROPHONE -> PermissionStepCard(
                                icon = Icons.Outlined.Mic,
                                title = stringResource(R.string.onboarding_mic_title),
                                subtitleBn = stringResource(R.string.onboarding_mic_bn),
                                rationale = stringResource(R.string.onboarding_mic_why),
                                isGranted = uiState.capabilityReport.normal.microphoneGranted,
                                badgeLabel = "REQUIRED FOR WAKE",
                                grantButtonLabel = "Allow Microphone",
                                onGrantClick = {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                testTag = "grant_mic_button",
                            )

                            OnboardingStep.NOTIFICATIONS -> PermissionStepCard(
                                icon = Icons.Outlined.NotificationsActive,
                                title = stringResource(R.string.onboarding_notif_title),
                                subtitleBn = stringResource(R.string.onboarding_notif_bn),
                                rationale = stringResource(R.string.onboarding_notif_why),
                                isGranted = uiState.capabilityReport.normal.notificationsGranted,
                                badgeLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    "ANDROID 13+"
                                } else {
                                    "AUTO-GRANTED"
                                },
                                grantButtonLabel = "Allow Notifications",
                                onGrantClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onRefreshCapabilities()
                                    }
                                },
                                testTag = "grant_notif_button",
                            )

                            OnboardingStep.CAMERA -> PermissionStepCard(
                                icon = Icons.Outlined.CameraAlt,
                                title = stringResource(R.string.onboarding_cam_title),
                                subtitleBn = stringResource(R.string.onboarding_cam_bn),
                                rationale = stringResource(R.string.onboarding_cam_why),
                                isGranted = uiState.capabilityReport.normal.cameraGranted,
                                badgeLabel = "OPTIONAL",
                                grantButtonLabel = "Allow Camera",
                                onGrantClick = {
                                    cameraLauncher.launch(Manifest.permission.CAMERA)
                                },
                                testTag = "grant_camera_button",
                            )

                            OnboardingStep.ELEVATION_TIERS -> ElevationTiersStepContent(
                                report = uiState.capabilityReport,
                                onOpenAccessibility = { onOpenIntent(accessibilityIntent()) },
                                onOpenDeviceAdmin = { onOpenIntent(deviceAdminIntent()) },
                                onOpenBattery = { onOpenIntent(batteryOptimizationIntent()) },
                            )

                            OnboardingStep.FINISH -> FinishStepContent(
                                report = uiState.capabilityReport,
                                autoPromptAfterBoot = uiState.autoPromptAfterBoot,
                                batteryDutyCycleEnabled = uiState.batteryDutyCycleEnabled,
                                onToggleBootPrompt = onToggleBootPrompt,
                                onToggleDutyCycle = onToggleDutyCycle,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom action footer
                when (uiState.currentStep) {
                    OnboardingStep.FINISH -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onFinish(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("finish_start_riya_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RiyaCyan,
                                    contentColor = RiyaObsidian,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.capabilityReport.normal.microphoneGranted) {
                                        "Start Riya Standby"
                                    } else {
                                        "Finish in Standby-Lite Mode"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            TextButton(
                                onClick = { onFinish(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finish_without_service_button"),
                            ) {
                                Text(
                                    text = "Finish without starting service",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onNext,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_next_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RiyaCyan,
                                contentColor = RiyaObsidian,
                            ),
                        ) {
                            Text(
                                text = if (uiState.currentStep == OnboardingStep.WELCOME) {
                                    "Begin Setup"
                                } else {
                                    "Continue"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStepContent() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Spa,
                    contentDescription = "Riya crest",
                    tint = RiyaCyan,
                    modifier = Modifier.size(36.dp),
                )
            }

            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = NotoSansBengaliFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = stringResource(R.string.onboarding_welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "What Riya respects:",
                        style = MaterialTheme.typography.titleSmall,
                        color = RiyaEmerald,
                    )
                    Text(
                        text = "• Explicit Confirmation Gate before destructive actions\n• Persistent notification with instant Pause / Stop\n• Automatic pause during calls & low-battery duty cycling\n• Zero floating bubbles or hidden background bypasses",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    title: String,
    subtitleBn: String,
    rationale: String,
    isGranted: Boolean,
    badgeLabel: String,
    grantButtonLabel: String,
    onGrantClick: () -> Unit,
    testTag: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isGranted) RiyaEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGranted) RiyaEmeraldContainer else MaterialTheme.colorScheme.primaryContainer,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isGranted) Icons.Outlined.CheckCircle else icon,
                        contentDescription = title,
                        tint = if (isGranted) RiyaEmerald else RiyaCyan,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Surface(
                    color = if (isGranted) RiyaEmeraldContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = if (isGranted) "GRANTED" else badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGranted) RiyaEmerald else RiyaOrchid,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitleBn,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = NotoSansBengaliFontFamily),
                color = RiyaCyan,
            )
            Text(
                text = rationale,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (!isGranted) {
                OutlinedButton(
                    onClick = onGrantClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(testTag),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RiyaCyan),
                ) {
                    Text(
                        text = grantButtonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = RiyaCyan,
                    )
                }
            } else {
                Text(
                    text = "✓ Permission active — ready to continue.",
                    style = MaterialTheme.typography.labelLarge,
                    color = RiyaEmerald,
                )
            }
        }
    }
}

@Composable
private fun ElevationTiersStepContent(
    report: com.example.capability.CapabilityReport,
    onOpenAccessibility: () -> Unit,
    onOpenDeviceAdmin: () -> Unit,
    onOpenBattery: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.onboarding_tiers_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.onboarding_tiers_bn),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = NotoSansBengaliFontFamily),
            color = RiyaCyan,
        )
        Text(
            text = stringResource(R.string.onboarding_tiers_why),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ElevationActionCard(
            icon = Icons.Outlined.AccessibilityNew,
            title = "Tier 2 · AccessibilityService",
            detail = "Optional screen reading & click actions on explicit command.",
            isEnabled = report.accessibilityEnabled,
            actionLabel = "Open Settings",
            onClick = onOpenAccessibility,
        )
        ElevationActionCard(
            icon = Icons.Outlined.AdminPanelSettings,
            title = "Tier 3 · Device Admin",
            detail = "Optional screen lock policy. Device Owner still requires ADB provisioning.",
            isEnabled = report.deviceAdminActive || report.deviceOwnerActive,
            actionLabel = "Activate",
            onClick = onOpenDeviceAdmin,
        )
        ElevationActionCard(
            icon = Icons.Outlined.BatterySaver,
            title = "Battery Optimization Exemption",
            detail = "Helps keep wake standby reliable on aggressive OEM power managers.",
            isEnabled = report.normal.ignoringBatteryOptimizations,
            actionLabel = "Review",
            onClick = onOpenBattery,
        )
    }
}

@Composable
private fun ElevationActionCard(
    icon: ImageVector,
    title: String,
    detail: String,
    isEnabled: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (isEnabled) RiyaEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isEnabled) Icons.Outlined.CheckCircle else icon,
                contentDescription = title,
                tint = if (isEnabled) RiyaEmerald else RiyaOrchid,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isEnabled) RiyaEmerald else RiyaCyan),
            ) {
                Text(
                    text = if (isEnabled) "Active" else actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isEnabled) RiyaEmerald else RiyaCyan,
                )
            }
        }
    }
}

@Composable
private fun FinishStepContent(
    report: com.example.capability.CapabilityReport,
    autoPromptAfterBoot: Boolean,
    batteryDutyCycleEnabled: Boolean,
    onToggleBootPrompt: (Boolean) -> Unit,
    onToggleDutyCycle: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RiyaEmerald.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = RiyaEmerald,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = stringResource(R.string.onboarding_finish_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.onboarding_finish_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Mic: ${if (report.normal.microphoneGranted) "Ready" else "Skipped"} · " +
                        "Notifications: ${if (report.normal.notificationsGranted) "Ready" else "Skipped"} · " +
                        "Camera: ${if (report.normal.cameraGranted) "Ready" else "Optional"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RiyaCyan,
                )
            }
        }

        PreferenceToggleCard(
            title = "Post-reboot resume prompt",
            subtitle = "After phone restart, show a one-tap notification (Android 14+ safe).",
            checked = autoPromptAfterBoot,
            onCheckedChange = onToggleBootPrompt,
        )
        PreferenceToggleCard(
            title = "Battery-aware duty cycling",
            subtitle = "Slow wake-word polling below 20% battery or during Power Saver.",
            checked = batteryDutyCycleEnabled,
            onCheckedChange = onToggleDutyCycle,
        )
    }
}

@Composable
private fun PreferenceToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = RiyaObsidian,
                    checkedTrackColor = RiyaCyan,
                ),
            )
        }
    }
}
