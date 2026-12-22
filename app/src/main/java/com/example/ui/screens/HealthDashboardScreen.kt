package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.brain.schema.ToolSchemaRegistry
import com.example.core.model.PrivilegeTier
import com.example.core.model.PrivilegeTierHealth
import com.example.core.model.TierStatus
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

@Composable
fun HealthDashboardScreen(
    uiState: ArchitectureUiState,
    onRefreshTiers: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenIntent: (Intent) -> Unit,
    accessibilityIntent: () -> Intent,
    deviceAdminIntent: () -> Intent,
    batteryOptimizationIntent: () -> Intent,
    appSettingsIntent: () -> Intent,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshTiers()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showSchema by remember { mutableStateOf(false) }
    val schemaPreview = remember { ToolSchemaRegistry.buildPrettySchemaString() }

    val normal = uiState.capabilityReport.normal
    val readinessItems = listOf(
        normal.microphoneGranted,
        normal.notificationsGranted,
        normal.cameraGranted,
        normal.ignoringBatteryOptimizations,
        uiState.capabilityReport.accessibilityEnabled,
        uiState.capabilityReport.deviceAdminActive || uiState.capabilityReport.deviceOwnerActive,
    )
    val grantedCount = readinessItems.count { it }
    val readinessFraction = grantedCount.toFloat() / readinessItems.size.toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RiyaMidnight, RiyaObsidian, RiyaObsidian))),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Permission Health",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Transparent OS privilege tiers & telemetry",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onRefreshTiers,
                        modifier = Modifier.testTag("refresh_tiers_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh status",
                            tint = RiyaCyan,
                        )
                    }
                }
            }

            item {
                ReadinessSummaryCard(
                    grantedCount = grantedCount,
                    totalCount = readinessItems.size,
                    fraction = readinessFraction,
                    onOpenOnboarding = onOpenOnboarding,
                )
            }

            item {
                val batteryText = if (uiState.batteryPercent >= 0) "${uiState.batteryPercent}%" else "—"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryMiniCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.BatteryStd,
                        label = "Battery",
                        value = "$batteryText · ${uiState.dutyCycleMode.label}",
                        tint = if (uiState.isPowerSaveMode || uiState.batteryPercent in 1..20) RiyaAmber else RiyaEmerald,
                    )
                    TelemetryMiniCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.PhoneInTalk,
                        label = "Audio",
                        value = uiState.audioEnvironment.audioModeLabel,
                        tint = if (uiState.audioEnvironment.isCallOrVoipActive) RiyaAmber else RiyaCyan,
                    )
                    TelemetryMiniCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.RecordVoiceOver,
                        label = "TTS",
                        value = if (uiState.ttsVoiceLabel.contains("Bangla")) "Bangla" else "Fallback",
                        tint = RiyaOrchid,
                    )
                }
            }

            items(
                items = uiState.capabilityReport.tierHealthList,
                key = { it.tier.name },
            ) { health ->
                val actionPair: Pair<String, () -> Unit> = when (health.tier) {
                    PrivilegeTier.NORMAL -> "Permissions" to { onOpenIntent(appSettingsIntent()) }
                    PrivilegeTier.ACCESSIBILITY -> "Accessibility" to { onOpenIntent(accessibilityIntent()) }
                    PrivilegeTier.DEVICE_ADMIN -> "Device Admin" to { onOpenIntent(deviceAdminIntent()) }
                    PrivilegeTier.PRIVILEGED -> "Battery Opt" to { onOpenIntent(batteryOptimizationIntent()) }
                }
                HealthTierCard(
                    health = health,
                    actionLabel = actionPair.first,
                    onActionClick = actionPair.second,
                )
            }

            item {
                SafetyPolicyCard()
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        TextButton(
                            onClick = { showSchema = !showSchema },
                            modifier = Modifier.testTag("toggle_schema_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                tint = RiyaOrchid,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showSchema) "Hide Tool JSON Schema" else "Inspect LLM Tool JSON Schema",
                                style = MaterialTheme.typography.labelLarge,
                                color = RiyaOrchid,
                            )
                            Icon(
                                imageVector = if (showSchema) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = RiyaOrchid,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AnimatedVisibility(visible = showSchema) {
                            Text(
                                text = schemaPreview,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = RiyaCyan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .horizontalScroll(rememberScrollState()),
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
private fun ReadinessSummaryCard(
    grantedCount: Int,
    totalCount: Int,
    fraction: Float,
    onOpenOnboarding: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    drawArc(
                        color = RiyaObsidian,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(RiyaCyan, RiyaEmerald, RiyaOrchid, RiyaCyan)),
                        startAngle = -90f,
                        sweepAngle = 360f * fraction.coerceIn(0.08f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "$grantedCount/$totalCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "OS Capability Readiness",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Optional tiers are never bypassed silently. Review or re-run onboarding anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpenOnboarding,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.testTag("open_onboarding_button"),
                ) {
                    Text("Open Setup Wizard", color = RiyaCyan, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun HealthTierCard(
    health: PrivilegeTierHealth,
    actionLabel: String,
    onActionClick: () -> Unit,
) {
    val (statusLabel, statusColor, statusBg) = when (health.status) {
        TierStatus.GRANTED -> Triple("ACTIVE", RiyaEmerald, RiyaEmeraldContainer)
        TierStatus.PARTIAL -> Triple("PARTIAL", RiyaAmber, RiyaAmberContainer)
        TierStatus.NOT_GRANTED -> Triple("OFF", RiyaRose, RiyaRoseContainer)
        TierStatus.UNAVAILABLE -> Triple("OPTIONAL", RiyaOrchid, MaterialTheme.colorScheme.secondaryContainer)
    }

    val tierIcon = when (health.tier) {
        PrivilegeTier.NORMAL -> Icons.Outlined.CheckCircle
        PrivilegeTier.ACCESSIBILITY -> Icons.Outlined.Security
        PrivilegeTier.DEVICE_ADMIN -> Icons.Outlined.AdminPanelSettings
        PrivilegeTier.PRIVILEGED -> Icons.Outlined.Lock
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = tierIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(19.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "T${health.tier.tierNumber} · ${health.tier.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(color = statusBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${health.tier.subtitleBn} — ${health.detail}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                        color = RiyaCyan,
                    )
                    Text(
                        text = health.tier.grantRequirement,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.55f)),
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = RiyaCyan)
                }
            }
        }
    }
}

@Composable
private fun SafetyPolicyCard() {
    val gates = listOf(
        "No floating overlay / SYSTEM_ALERT_WINDOW requested",
        "Scoped <queries> instead of broad QUERY_ALL_PACKAGES",
        "Confirmation Gate enforced before destructive actions",
        "Hardware-backed AndroidKeyStore AES-256-GCM vault",
        "Android 14+ safe BOOT_COMPLETED resume alert",
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RiyaEmerald.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = Icons.Outlined.Shield, contentDescription = null, tint = RiyaEmerald, modifier = Modifier.size(18.dp))
                Text(text = "Policy & Safety Gates", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            gates.forEach { text ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, tint = RiyaEmerald, modifier = Modifier.size(15.dp))
                    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
