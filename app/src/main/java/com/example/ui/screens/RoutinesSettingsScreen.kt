package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ArchitectureUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaAmber
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid
import com.example.ui.theme.RiyaRose
import java.util.Locale

data class FemaleVoicePreset(
    val id: String,
    val label: String,
    val pitch: Float,
    val rate: Float,
)

private val voicePresets = listOf(
    FemaleVoicePreset("sweet", "Sweet", pitch = 1.24f, rate = 0.94f),
    FemaleVoicePreset("soft", "Soft", pitch = 1.18f, rate = 0.90f),
    FemaleVoicePreset("natural", "Natural", pitch = 1.12f, rate = 0.98f),
)

private val morningHours = listOf(6, 7, 8, 9)
private val nightHours = listOf(21, 22, 23)

@Composable
fun RoutinesSettingsScreen(
    uiState: ArchitectureUiState,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onApplyPreset: (pitch: Float, rate: Float) -> Unit,
    onSelectVoice: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onToggleMorningRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleNightRoutine: (enabled: Boolean, hour: Int) -> Unit,
    onToggleHydrationRoutine: (enabled: Boolean) -> Unit,
    signedInEmail: String? = null,
    cloudSyncStatus: String = "Synced",
    onSignOut: (() -> Unit)? = null,
) {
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Voice & Routines",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "মেয়ে কণ্ঠের টিউনিং, দৈনিক রুটিন এবং মাইক সেন্সর",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoSansBengaliFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Female Voice Studio
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RiyaOrchid.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RecordVoiceOver,
                                    contentDescription = "Female voice settings",
                                    tint = RiyaOrchid,
                                )
                                Column {
                                    Text(
                                        text = "Female Voice Studio",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = uiState.ttsVoiceLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = RiyaCyan,
                                    )
                                }
                            }
                        }

                        // Voice presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            voicePresets.forEach { preset ->
                                val selected = kotlin.math.abs(uiState.voicePitch - preset.pitch) < 0.03f &&
                                    kotlin.math.abs(uiState.speechRate - preset.rate) < 0.03f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onApplyPreset(preset.pitch, preset.rate) },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RiyaOrchid.copy(alpha = 0.25f),
                                        selectedLabelColor = RiyaOrchid,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_preset_${preset.id}"),
                                )
                            }
                        }

                        // Pitch slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Feminine Pitch (কণ্ঠের মিষ্টতা)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", uiState.voicePitch),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = RiyaOrchid,
                                )
                            }
                            Slider(
                                value = uiState.voicePitch,
                                onValueChange = onPitchChange,
                                valueRange = 0.85f..1.45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = RiyaOrchid,
                                    activeTrackColor = RiyaOrchid,
                                ),
                                modifier = Modifier.testTag("voice_pitch_slider"),
                            )
                        }

                        // Rate slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Speaking Speed (গতি)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", uiState.speechRate),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = RiyaCyan,
                                )
                            }
                            Slider(
                                value = uiState.speechRate,
                                onValueChange = onRateChange,
                                valueRange = 0.70f..1.25f,
                                colors = SliderDefaults.colors(
                                    thumbColor = RiyaCyan,
                                    activeTrackColor = RiyaCyan,
                                ),
                                modifier = Modifier.testTag("voice_rate_slider"),
                            )
                        }

                        // Installed TTS Voice Picker (if device provides multiple voices)
                        if (uiState.availableVoices.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "INSTALLED VOICES (♀ আগে নির্বাচিত)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = uiState.preferredVoiceName == null,
                                        onClick = { onSelectVoice(null) },
                                        label = { Text("Auto ♀") },
                                    )
                                    uiState.availableVoices.forEach { voice ->
                                        FilterChip(
                                            selected = uiState.preferredVoiceName == voice.id,
                                            onClick = { onSelectVoice(voice.id) },
                                            label = {
                                                Text(
                                                    text = voice.displayName,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = NotoSansBengaliFontFamily,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onPreviewVoice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("preview_female_voice_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RiyaOrchid,
                                contentColor = RiyaObsidian,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Test female voice",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "শুনুন — রিয়ার মেয়ে কণ্ঠ পরীক্ষা করুন",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = NotoSansBengaliFontFamily,
                                ),
                            )
                        }
                    }
                }
            }

            // 2. Daily Routines (WorkManager)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.28f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Daily Routines (WorkManager)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        RoutineToggleBlock(
                            icon = Icons.Outlined.WbSunny,
                            tint = RiyaAmber,
                            title = "সুপ্রভাত ব্রিফিং",
                            subtitle = "প্রতিদিন সকালে রিয়ার শুভেচ্ছা ও রিমাইন্ডার",
                            enabled = uiState.morningRoutineEnabled,
                            onToggle = { onToggleMorningRoutine(it, uiState.morningRoutineHour) },
                            hours = morningHours,
                            selectedHour = uiState.morningRoutineHour,
                            onHourSelected = { onToggleMorningRoutine(true, it) },
                            formatHour = { "${it}:00 AM" },
                            testTag = "routine_morning_switch",
                        )

                        RoutineToggleBlock(
                            icon = Icons.Outlined.NightsStay,
                            tint = RiyaOrchid,
                            title = "শুভ রাত্রি রিমাইন্ডার",
                            subtitle = "রাতে বিশ্রাম ও অ্যালার্ম মনে করিয়ে দেবে",
                            enabled = uiState.nightRoutineEnabled,
                            onToggle = { onToggleNightRoutine(it, uiState.nightRoutineHour) },
                            hours = nightHours,
                            selectedHour = uiState.nightRoutineHour,
                            onHourSelected = { onToggleNightRoutine(true, it) },
                            formatHour = { "${it - 12}:00 PM" },
                            testTag = "routine_night_switch",
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WaterDrop,
                                    contentDescription = "Hydration check-in",
                                    tint = RiyaCyan,
                                )
                                Column {
                                    Text(
                                        text = "পানি ও ব্রেক চেক-ইন",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansBengaliFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "প্রতি ২ ঘণ্টা পর হালকা নোটিফিকেশন",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengaliFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.hydrationNudgeEnabled,
                                onCheckedChange = onToggleHydrationRoutine,
                                colors = SwitchDefaults.colors(checkedTrackColor = RiyaCyan),
                                modifier = Modifier.testTag("routine_hydration_switch"),
                            )
                        }
                    }
                }
            }

            // 3. Mic VAD Energy & Tier 4 Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = "Microphone energy level",
                                tint = RiyaEmerald,
                            )
                            Text(
                                text = "Live Mic VAD (16kHz PCM)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(uiState.micEnergyLevel.coerceIn(0.03f, 1f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(RiyaEmerald, RiyaCyan, RiyaOrchid)),
                                    ),
                            )
                        }

                        Text(
                            text = "Porcupine / Sherpa-ONNX / TFLite মডেল অ্যাডাপ্টার প্রস্তুত। Standby চালু করলে আসল মাইক এনার্জি এখানে দেখাবে।",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengaliFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = "Tier 4 privileged status",
                                tint = if (uiState.capabilityReport.suBinaryDetected || uiState.capabilityReport.shizukuInstalled) {
                                    RiyaAmber
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Column {
                                Text(
                                    text = "Tier 4 Runner (Allowlisted & Gated)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val privNote = when {
                                    uiState.capabilityReport.suBinaryDetected -> "Root (su) detected · Confirmation Gate active"
                                    uiState.capabilityReport.shizukuInstalled -> "Shizuku installed · binder grant optional"
                                    else -> "Standard unrooted phone · safe intent fallback active"
                                }
                                Text(
                                    text = privNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Cloud Account & Sign Out
            if (onSignOut != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, RiyaEmerald.copy(alpha = 0.3f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = "Cloud sync account",
                                    tint = RiyaEmerald,
                                )
                                Column {
                                    Text(
                                        text = "Google Cloud Sync",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = signedInEmail ?: "Signed in with Google",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = cloudSyncStatus,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = RiyaEmerald,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                border = BorderStroke(1.dp, RiyaRose.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("google_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = "Sign out",
                                    tint = RiyaRose,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sign Out",
                                    color = RiyaRose,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun RoutineToggleBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    hours: List<Int>,
    selectedHour: Int,
    onHourSelected: (Int) -> Unit,
    formatHour: (Int) -> String,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = tint)
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansBengaliFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengaliFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = tint),
                modifier = Modifier.testTag(testTag),
            )
        }
        if (enabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                hours.forEach { h ->
                    Surface(
                        onClick = { onHourSelected(h) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedHour == h) tint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selectedHour == h) tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatHour(h),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedHour == h) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
