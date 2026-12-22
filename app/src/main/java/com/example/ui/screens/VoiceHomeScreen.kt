package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.brain.executor.ToolExecutionResult
import com.example.brain.executor.ToolExecutionStatus
import com.example.brain.schema.PlanSource
import com.example.core.config.RiyaPersona
import com.example.core.persona.CompanionNudge
import com.example.ui.ArchitectureUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaAmber
import com.example.ui.theme.RiyaAmberContainer
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaEmeraldContainer
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid
import com.example.ui.theme.RiyaRose
import com.example.ui.theme.RiyaRoseContainer
import com.example.voice.wakeword.WakeWordState
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.sin

private val voiceQuickPrompts = listOf(
    "Hey Riya",
    "টর্চ জ্বালাও",
    "open YouTube and set volume to 70%",
    "ব্যাটারি কত?",
    "ফোন রিবুট করো",
    "চুপ করো",
)

@Composable
fun VoiceHomeScreen(
    uiState: ArchitectureUiState,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onToggleKillSwitch: () -> Unit,
    onTriggerWakeTest: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onSpeakGreeting: () -> Unit,
    onStopTts: () -> Unit,
    onToggleTorch: () -> Unit,
    onReadScreen: () -> Unit,
    onCameraFrameCaptured: (ByteArray) -> Unit,
    onOpenOnboarding: () -> Unit,
    onScheduleReminder: () -> Unit = {},
) {
    var inputText by remember { mutableStateOf("") }

    // Zero-permission Android Speech Recognizer intent supporting Bangla & English code-switching
    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSubmitCommand(spoken)
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            val out = ByteArrayOutputStream()
            it.compress(Bitmap.CompressFormat.JPEG, 75, out)
            onCameraFrameCaptured(out.toByteArray())
        }
    }

    val isSpeaking = uiState.isTtsSpeaking
    val isListening = uiState.wakeWordState is WakeWordState.Listening
    val isPaused = uiState.wakeWordState is WakeWordState.PausedByUser ||
        uiState.wakeWordState is WakeWordState.PausedForCall

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RiyaMidnight, RiyaObsidian, RiyaObsidian),
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                MinimalVoiceHeader(
                    uiState = uiState,
                    onOpenOnboarding = onOpenOnboarding,
                )
            }

            item {
                VoiceHeroStage(
                    isSpeaking = isSpeaking,
                    isListening = isListening,
                    isPaused = isPaused,
                    isServiceRunning = uiState.isServiceRunning,
                    micEnergyLevel = uiState.micEnergyLevel,
                    wakeState = uiState.wakeWordState,
                    spokenOutput = uiState.executionSnapshot.spokenOutputBn ?: uiState.lastReply,
                    planSource = uiState.executionSnapshot.lastPlan?.source,
                    onOrbTap = {
                        when {
                            isSpeaking -> onStopTts()
                            isPaused -> onToggleKillSwitch()
                            else -> onTriggerWakeTest()
                        }
                    },
                )
            }

            // Contextual Bangla companion greeting & proactive nudge with quick reminder
            uiState.companionNudge?.let { nudge ->
                item {
                    CompanionNudgeCard(
                        nudge = nudge,
                        isLowBattery = uiState.batteryPercent in 1..20 || uiState.isPowerSaveMode,
                        onScheduleReminder = onScheduleReminder,
                    )
                }
            }

            // Primary Voice / Text Command Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_input_field"),
                        placeholder = {
                            Text(
                                text = "বলুন বা লিখুন (বাংলা / EN)...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = NotoSansBengaliFontFamily,
                                ),
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RiyaCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val sttIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                        )
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, RiyaPersona.WAKE_ACK_BN)
                                    }
                                    runCatching { sttLauncher.launch(sttIntent) }
                                },
                                modifier = Modifier.testTag("voice_mic_input_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Speak command",
                                    tint = RiyaCyan,
                                )
                            }
                        },
                    )
                    Button(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onSubmitCommand(inputText)
                                inputText = ""
                            }
                        },
                        enabled = inputText.isNotBlank() && !uiState.executionSnapshot.isBusy,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("run_command_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RiyaCyan,
                            contentColor = RiyaObsidian,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send command",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Quick Bilingual Prompts
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    voiceQuickPrompts.forEach { sample ->
                        AssistChip(
                            onClick = { onSubmitCommand(sample) },
                            label = {
                                Text(
                                    text = sample,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = NotoSansBengaliFontFamily,
                                    ),
                                    maxLines = 1,
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        )
                    }
                }
            }

            // Primary Kill Switch & Standby Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = if (uiState.isServiceRunning) onStopService else onStartService,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_service_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isServiceRunning) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                RiyaCyan
                            },
                            contentColor = if (uiState.isServiceRunning) RiyaRose else RiyaObsidian,
                        ),
                        border = if (uiState.isServiceRunning) {
                            BorderStroke(1.dp, RiyaRose.copy(alpha = 0.45f))
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.isServiceRunning) {
                                Icons.Outlined.StopCircle
                            } else {
                                Icons.Outlined.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isServiceRunning) "Stop Standby" else "Start Standby",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Button(
                        onClick = onToggleKillSwitch,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kill_switch_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isPausedByUser) RiyaEmerald else RiyaRose,
                            contentColor = RiyaObsidian,
                        ),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.isPausedByUser) {
                                Icons.Outlined.PlayArrow
                            } else {
                                Icons.Outlined.PauseCircle
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isPausedByUser) "Resume Riya" else "Pause Riya",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Minimalist Hardware / Vision / TTS Quick Tile Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        icon = if (uiState.isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        label = if (uiState.isTorchOn) "Torch ON" else "Torch",
                        tint = if (uiState.isTorchOn) RiyaAmber else RiyaCyan,
                        onClick = onToggleTorch,
                        testTag = "quick_torch_button",
                    )
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        icon = if (isSpeaking) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                        label = if (isSpeaking) "Stop TTS" else "Speak",
                        tint = if (isSpeaking) RiyaRose else RiyaOrchid,
                        onClick = if (isSpeaking) onStopTts else onSpeakGreeting,
                        testTag = "tts_test_button",
                    )
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.CameraAlt,
                        label = "Vision",
                        tint = RiyaCyan,
                        onClick = { cameraPreviewLauncher.launch(null) },
                        testTag = "capture_vision_button",
                    )
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Visibility,
                        label = "Screen",
                        tint = RiyaOrchid,
                        onClick = onReadScreen,
                        testTag = "read_screen_button",
                    )
                }
            }

            // Vision output chip if populated
            item {
                AnimatedVisibility(visible = !uiState.visionStatusText.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RiyaOrchid.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = uiState.visionStatusText.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoSansBengaliFontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Step-by-step execution trace
            if (uiState.executionSnapshot.completedResults.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "LAST EXECUTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        uiState.executionSnapshot.completedResults.forEach { result ->
                            StepResultRow(result = result)
                        }
                    }
                }
            }

            // Subtle placeholder AI notice
            if (!uiState.isCloudAiEnabled) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = RiyaAmberContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RiyaAmber.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Cloud AI notice",
                                tint = RiyaAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.ai_placeholder_notice),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun MinimalVoiceHeader(
    uiState: ArchitectureUiState,
    onOpenOnboarding: () -> Unit,
) {
    val (label, color, bg) = when {
        uiState.isTtsSpeaking -> Triple("SPEAKING", RiyaOrchid, MaterialTheme.colorScheme.secondaryContainer)
        uiState.wakeWordState is WakeWordState.PausedByUser -> Triple("PAUSED", RiyaAmber, RiyaAmberContainer)
        uiState.wakeWordState is WakeWordState.PausedForCall -> Triple("IN CALL", RiyaAmber, RiyaAmberContainer)
        uiState.wakeWordState is WakeWordState.Listening -> Triple("STANDBY", RiyaEmerald, RiyaEmeraldContainer)
        uiState.isServiceRunning -> Triple("ACTIVE", RiyaCyan, MaterialTheme.colorScheme.primaryContainer)
        else -> Triple("READY", RiyaCyan, MaterialTheme.colorScheme.primaryContainer)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = RiyaPersona.ASSISTANT_NAME_EN,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = RiyaPersona.ASSISTANT_NAME_BN,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = NotoSansBengaliFontFamily,
                    ),
                    color = RiyaCyan,
                )
            }
            Text(
                text = "For ${RiyaPersona.OWNER_NAME_EN} (${RiyaPersona.OWNER_ADDRESS_BN})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            onClick = onOpenOnboarding,
            color = bg,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("status_pill_onboarding"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun VoiceHeroStage(
    isSpeaking: Boolean,
    isListening: Boolean,
    isPaused: Boolean,
    isServiceRunning: Boolean,
    micEnergyLevel: Float,
    wakeState: WakeWordState,
    spokenOutput: String?,
    planSource: PlanSource?,
    onOrbTap: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "riya_wave")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isSpeaking -> 1100
                    isListening -> 2400
                    else -> 4200
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )

    val accent = when {
        isPaused -> RiyaAmber
        isSpeaking -> RiyaOrchid
        isListening -> RiyaEmerald
        else -> RiyaCyan
    }

    val statusHeadline = when {
        isSpeaking -> RiyaPersona.WAKE_ACK_BN
        wakeState is WakeWordState.PausedByUser -> RiyaPersona.PAUSED_BANNER_BN
        wakeState is WakeWordState.PausedForCall -> "কল চলছে — রিয়া বিরতিতে আছে"
        wakeState is WakeWordState.Listening -> "শুনছি রানা ভাই — \"Hey Riya\""
        wakeState is WakeWordState.MicPermissionMissing -> "মাইক্রোফোন অনুমতি প্রয়োজন"
        else -> "রিয়া প্রস্তুত, রানা ভাই"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Interactive Resonance Orb
            Surface(
                onClick = onOrbTap,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(136.dp)
                    .testTag("riya_resonance_orb"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.29f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.50f * pulse,
                            ),
                            radius = size.minDimension * 0.50f * pulse,
                            center = center,
                        )
                        drawCircle(
                            color = accent.copy(alpha = if (isPaused) 0.28f else 0.55f),
                            radius = r * (1.28f * pulse),
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(accent, if (isPaused) RiyaRose else RiyaOrchid),
                                start = Offset(center.x - r, center.y - r),
                                end = Offset(center.x + r, center.y + r),
                            ),
                            radius = r * (if (isPaused) 0.90f else (0.94f + (pulse - 0.90f) * 0.3f)),
                            center = center,
                        )
                    }
                    Icon(
                        imageVector = when {
                            isPaused -> Icons.Outlined.PauseCircle
                            isSpeaking || isListening -> Icons.Outlined.GraphicEq
                            else -> Icons.Outlined.Mic
                        },
                        contentDescription = "Tap to wake or pause Riya",
                        tint = RiyaObsidian,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Multi-band Live Voice Waveform Visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 16.dp),
            ) {
                val barCount = 28
                val gap = size.width / barCount
                val barWidth = (gap * 0.48f).coerceAtLeast(3.dp.toPx())
                val centerY = size.height / 2f

                for (i in 0 until barCount) {
                    val normPos = (i.toFloat() / (barCount - 1)) * 2f - 1f
                    val envelope = (1f - normPos * normPos).coerceAtLeast(0.12f)
                    val amp = when {
                        isPaused -> 0.12f
                        isSpeaking -> (0.28f + 0.72f * abs(sin(wavePhase * 1.4f + i * 0.55f))) * envelope
                        isListening -> ((0.20f + 0.42f * micEnergyLevel) + (0.38f + 0.30f * micEnergyLevel) * abs(sin(wavePhase + i * 0.42f))) * envelope
                        isServiceRunning -> (0.16f + 0.25f * abs(sin(wavePhase * 0.7f + i * 0.35f))) * envelope
                        else -> 0.14f + 0.08f * abs(sin(wavePhase * 0.5f + i * 0.3f))
                    }.coerceIn(0.10f, 1.0f)
                    val barHeight = (size.height * amp).coerceAtLeast(4.dp.toPx())
                    val x = i * gap + (gap - barWidth) / 2f
                    drawRoundRect(
                        color = accent.copy(alpha = (0.35f + 0.65f * amp).coerceIn(0f, 1f)),
                        topLeft = Offset(x, centerY - barHeight / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusHeadline,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = NotoSansBengaliFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            AnimatedVisibility(visible = !spokenOutput.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = spokenOutput.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoSansBengaliFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    planSource?.let { src ->
                        Text(
                            text = src.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (src == PlanSource.OFFLINE_RULE) RiyaEmerald else RiyaAmber,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(68.dp)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StepResultRow(result: ToolExecutionResult) {
    val (bg, fg) = when (result.status) {
        ToolExecutionStatus.SUCCEEDED -> RiyaEmeraldContainer to RiyaEmerald
        ToolExecutionStatus.BLOCKED_PRIVILEGE -> RiyaRoseContainer to RiyaRose
        ToolExecutionStatus.DEFERRED_TO_PHASE_4 -> MaterialTheme.colorScheme.secondaryContainer to RiyaOrchid
        ToolExecutionStatus.CANCELLED -> RiyaAmberContainer to RiyaAmber
        ToolExecutionStatus.FAILED -> RiyaRoseContainer to RiyaRose
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${result.step.toolName.wireName} · T${result.step.toolName.requiredTier.tierNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = RiyaCyan,
                )
                Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = result.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = result.messageBnEn,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompanionNudgeCard(
    nudge: CompanionNudge,
    isLowBattery: Boolean,
    onScheduleReminder: () -> Unit,
) {
    val accent = if (isLowBattery) RiyaAmber else RiyaOrchid
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("companion_nudge_card"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = nudge.greetingBn,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = NotoSansBengaliFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = nudge.nudgeBn,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = NotoSansBengaliFontFamily,
                    ),
                    color = if (isLowBattery) RiyaAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onScheduleReminder,
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_reminder_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AlarmAdd,
                        contentDescription = "Set 1-hour reminder",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "1h",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
            }
        }
    }
}
