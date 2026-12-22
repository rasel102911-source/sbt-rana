package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.brain.executor.ExecutionSnapshot
import com.example.brain.executor.ToolExecutionResult
import com.example.brain.executor.ToolExecutionStatus
import com.example.brain.schema.PlanSource
import com.example.brain.schema.ToolSchemaRegistry
import com.example.core.model.ConfirmationRequest
import com.example.core.model.RiskLevel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaAmber
import com.example.ui.theme.RiyaAmberContainer
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaEmeraldContainer
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid
import com.example.ui.theme.RiyaRose
import com.example.ui.theme.RiyaRoseContainer

private val sampleCommands = listOf(
    "Hey Riya",
    "Hey Riya, টর্চ জ্বালাও।",
    "open YouTube and set volume to 70%",
    "ব্যাটারি কত?",
    "ফোন রিবুট করো",
    "চুপ করো",
)

@Composable
fun CommandConsoleCard(
    snapshot: ExecutionSnapshot,
    onSubmitCommand: (String) -> Unit,
) {
    var inputText by remember { mutableStateOf("") }
    var showSchema by remember { mutableStateOf(false) }
    val schemaPreview = remember { ToolSchemaRegistry.buildPrettySchemaString() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.30f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = RiyaCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Command Planner & Fallback",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                snapshot.lastPlan?.let { plan ->
                    val (bg, fg) = when (plan.source) {
                        PlanSource.OFFLINE_RULE -> RiyaEmeraldContainer to RiyaEmerald
                        PlanSource.AI_PLACEHOLDER -> RiyaAmberContainer to RiyaAmber
                        PlanSource.AI_CLOUD -> MaterialTheme.colorScheme.primaryContainer to RiyaCyan
                    }
                    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = plan.source.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Input bar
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
                            text = "বাংলা বা English কমান্ড লিখুন...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RiyaCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSubmitCommand(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !snapshot.isBusy,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("run_command_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RiyaCyan,
                        contentColor = RiyaObsidian,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Run command",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Quick bilingual sample chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sampleCommands.forEach { sample ->
                    AssistChip(
                        onClick = { onSubmitCommand(sample) },
                        label = {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                                maxLines = 1,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    )
                }
            }

            // Spoken reply preview
            AnimatedVisibility(visible = !snapshot.spokenOutputBn.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RiyaCyan.copy(alpha = 0.3f)),
                ) {
                    Text(
                        text = snapshot.spokenOutputBn.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoSansBengaliFontFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Step-by-step execution results
            if (snapshot.completedResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.completedResults.forEach { result ->
                        ExecutionResultRow(result = result)
                    }
                }
            }

            // Collapsible JSON schema inspector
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
                    text = if (showSchema) "Hide Tool JSON Schema" else "Inspect Tool JSON Schema",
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = RiyaObsidian,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = schemaPreview,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = RiyaCyan,
                        modifier = Modifier
                            .padding(12.dp)
                            .horizontalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExecutionResultRow(result: ToolExecutionResult) {
    val (statusBg, statusFg) = when (result.status) {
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${result.step.toolName.wireName} · T${result.step.toolName.requiredTier.tierNumber} · ${result.step.toolName.riskLevel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = RiyaCyan,
                )
                Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = result.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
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
fun ConfirmationGateDialog(
    request: ConfirmationRequest,
    onConfirm: (String) -> Unit,
    onCancel: (String) -> Unit,
) {
    val riskColor = when (request.riskLevel) {
        RiskLevel.CRITICAL -> RiyaRose
        RiskLevel.HIGH -> RiyaAmber
        else -> RiyaCyan
    }

    AlertDialog(
        onDismissRequest = { onCancel(request.id) },
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Confirmation required",
                tint = riskColor,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = "Confirm ${request.actionTitle}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = request.promptBn,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansBengaliFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "RISK: ${request.riskLevel} · TIER ${request.requiredTier.tierNumber} (${request.requiredTier.title})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = riskColor,
                        )
                        Text(
                            text = "Dry-run preview: ${request.dryRunPreview}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(request.id) },
                modifier = Modifier.testTag("confirm_gate_approve_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = riskColor,
                    contentColor = RiyaObsidian,
                ),
            ) {
                Text("Confirm Action")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onCancel(request.id) },
                modifier = Modifier.testTag("confirm_gate_cancel_button"),
            ) {
                Text("Cancel")
            }
        },
    )
}
