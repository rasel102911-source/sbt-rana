package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.RiskLevel
import com.example.data.memory.MemoryEntry
import com.example.data.vault.AuditRecord
import com.example.data.vault.VaultSecretMeta
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaAmber
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaEmeraldContainer
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid
import com.example.ui.theme.RiyaRose
import com.example.ui.theme.RiyaRoseContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogSection { AUDIT, MEMORY, VAULT }

@Composable
fun ActionLogScreen(
    auditLogs: List<AuditRecord>,
    memories: List<MemoryEntry>,
    vaultSecrets: List<VaultSecretMeta>,
    onClearMemories: () -> Unit,
    onSaveSecret: (alias: String, secret: String) -> Unit,
    onDeleteSecret: (alias: String) -> Unit,
) {
    var activeSection by remember { mutableStateOf(LogSection.AUDIT) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var newAlias by remember { mutableStateOf("") }
    var newSecret by remember { mutableStateOf("") }

    val filteredAudit = remember(auditLogs, searchQuery) {
        if (searchQuery.isBlank()) auditLogs else {
            auditLogs.filter {
                it.actionName.contains(searchQuery, ignoreCase = true) ||
                    it.summaryBnEn.contains(searchQuery, ignoreCase = true)
            }
        }
    }
    val filteredMemories = remember(memories, searchQuery) {
        if (searchQuery.isBlank()) memories else {
            memories.filter {
                it.content.contains(searchQuery, ignoreCase = true) ||
                    it.role.contains(searchQuery, ignoreCase = true)
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Vault & Action Log",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = RiyaEmerald, modifier = Modifier.size(13.dp))
                            Text(
                                text = "AES-256-GCM Keystore Encrypted",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RiyaEmerald,
                            )
                        }
                    }

                    if (activeSection == LogSection.MEMORY && memories.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_memory_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Clear conversation memory",
                                tint = RiyaRose,
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeSection == LogSection.AUDIT,
                        onClick = { activeSection = LogSection.AUDIT },
                        leadingIcon = {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Audit Log (${auditLogs.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = RiyaCyan,
                            selectedLeadingIconColor = RiyaCyan,
                        ),
                        modifier = Modifier.testTag("tab_audit_log"),
                    )
                    FilterChip(
                        selected = activeSection == LogSection.MEMORY,
                        onClick = { activeSection = LogSection.MEMORY },
                        leadingIcon = {
                            Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Memory (${memories.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = RiyaOrchid,
                            selectedLeadingIconColor = RiyaOrchid,
                        ),
                        modifier = Modifier.testTag("tab_memory_db"),
                    )
                    FilterChip(
                        selected = activeSection == LogSection.VAULT,
                        onClick = { activeSection = LogSection.VAULT },
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Vault (${vaultSecrets.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RiyaEmeraldContainer,
                            selectedLabelColor = RiyaEmerald,
                            selectedLeadingIconColor = RiyaEmerald,
                        ),
                        modifier = Modifier.testTag("tab_key_vault"),
                    )
                }
            }

            if (activeSection != LogSection.VAULT) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("log_search_field"),
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        placeholder = { Text("Search encrypted logs or memory...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RiyaCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        ),
                    )
                }
            }

            when (activeSection) {
                LogSection.AUDIT -> {
                    if (filteredAudit.isEmpty()) {
                        item {
                            EmptyVaultState(
                                icon = Icons.Outlined.History,
                                title = "No audit records yet",
                                subtitle = "Every command executed or cancelled by রানা ভাই is logged here encrypted with AndroidKeyStore.",
                            )
                        }
                    } else {
                        items(items = filteredAudit, key = { it.id }) { record ->
                            AuditRecordCard(record = record)
                        }
                    }
                }
                LogSection.MEMORY -> {
                    if (filteredMemories.isEmpty()) {
                        item {
                            EmptyVaultState(
                                icon = Icons.Outlined.Memory,
                                title = "Memory vault is empty",
                                subtitle = "Conversations with রিয়া are stored locally in Room DB to preserve context across sessions.",
                            )
                        }
                    } else {
                        items(items = filteredMemories, key = { it.id }) { entry ->
                            MemoryEntryCard(entry = entry)
                        }
                    }
                }
                LogSection.VAULT -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, RiyaEmerald.copy(alpha = 0.4f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Store optional external tool key (AES-256-GCM)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                OutlinedTextField(
                                    value = newAlias,
                                    onValueChange = { newAlias = it },
                                    modifier = Modifier.fillMaxWidth().testTag("vault_alias_input"),
                                    label = { Text("Key Alias (e.g. WEATHER_KEY)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                OutlinedTextField(
                                    value = newSecret,
                                    onValueChange = { newSecret = it },
                                    modifier = Modifier.fillMaxWidth().testTag("vault_secret_input"),
                                    label = { Text("Secret Value") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Button(
                                    onClick = {
                                        if (newAlias.isNotBlank() && newSecret.isNotBlank()) {
                                            onSaveSecret(newAlias, newSecret)
                                            newAlias = ""
                                            newSecret = ""
                                        }
                                    },
                                    enabled = newAlias.isNotBlank() && newSecret.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().testTag("vault_save_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RiyaEmerald,
                                        contentColor = RiyaObsidian,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Encrypt & Save to Vault")
                                }
                            }
                        }
                    }

                    if (vaultSecrets.isEmpty()) {
                        item {
                            EmptyVaultState(
                                icon = Icons.Outlined.Lock,
                                title = "No encrypted keys saved",
                                subtitle = "Optional third-party tool keys stay encrypted locally using AndroidKeyStore. Plaintext is never displayed.",
                            )
                        }
                    } else {
                        items(items = vaultSecrets, key = { it.alias }) { meta ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = meta.alias,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = RiyaEmerald,
                                        )
                                        Text(
                                            text = meta.maskedPreview,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSecret(meta.alias) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${meta.alias}",
                                            tint = RiyaRose,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Clear Conversation Memory?") },
            text = {
                Text(
                    "This deletes all local Room conversation entries. Your encrypted audit log remains intact.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearMemories()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiyaRose, contentColor = RiyaObsidian),
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun AuditRecordCard(record: AuditRecord) {
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(record.timestampMs))
    val riskColor = when (record.riskLevel) {
        RiskLevel.CRITICAL -> RiyaRose
        RiskLevel.HIGH -> RiyaAmber
        else -> RiyaCyan
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${record.actionName} · T${record.tier.tierNumber} · $timeStr",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = riskColor,
                )
                Surface(
                    color = if (record.succeeded) RiyaEmeraldContainer else RiyaRoseContainer,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = if (record.wasConfirmed) "CONFIRMED" else if (record.succeeded) "OK" else "BLOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (record.succeeded) RiyaEmerald else RiyaRose,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = record.summaryBnEn,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MemoryEntryCard(entry: MemoryEntry) {
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs))
    val isUser = entry.role == "user"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, (if (isUser) RiyaCyan else RiyaOrchid).copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${if (isUser) "RANA ভাই" else "RIYA রিয়া"} · $timeStr",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (isUser) RiyaCyan else RiyaOrchid,
            )
            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansBengaliFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EmptyVaultState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = RiyaCyan, modifier = Modifier.size(32.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
