package com.example.data.vault

import com.example.core.model.PrivilegeTier
import com.example.core.model.RiskLevel
import kotlinx.coroutines.flow.Flow

/**
 * Phase 1 contract for Riya's Audit Log, Undo Metadata & Privacy Vault.
 * Phase 4 backs this with Android Keystore (AES-GCM) + Room / DataStore.
 */
data class AuditRecord(
    val id: Long = 0L,
    val actionName: String,
    val summaryBnEn: String,
    val tier: PrivilegeTier,
    val riskLevel: RiskLevel,
    val wasConfirmed: Boolean,
    val succeeded: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
)

interface AuditVaultRepository {
    val isKillSwitchActive: Flow<Boolean>
    fun observeAuditLog(): Flow<List<AuditRecord>>
    suspend fun setKillSwitch(paused: Boolean)
    suspend fun appendRecord(record: AuditRecord)
}
