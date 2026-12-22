package com.example.data.vault

import com.example.core.model.PrivilegeTier
import com.example.core.model.RiskLevel
import com.example.data.db.AuditLogDao
import com.example.data.db.AuditLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room + Android Keystore AES-GCM backed audit vault implementation.
 * Action summaries are encrypted at rest and decrypted only when observed in memory.
 */
@Singleton
class RoomAuditVaultRepository @Inject constructor(
    private val auditLogDao: AuditLogDao,
    private val cryptoHelper: KeystoreCryptoHelper,
) : AuditVaultRepository {

    private val _killSwitchActive = MutableStateFlow(false)
    override val isKillSwitchActive: Flow<Boolean> = _killSwitchActive.asStateFlow()

    override fun observeAuditLog(): Flow<List<AuditRecord>> =
        auditLogDao.observeRecent(limit = 40).map { list ->
            list.map { entity ->
                AuditRecord(
                    id = entity.id,
                    actionName = entity.actionName,
                    summaryBnEn = cryptoHelper.decrypt(entity.encryptedSummary),
                    tier = runCatching { PrivilegeTier.valueOf(entity.tierName) }.getOrDefault(PrivilegeTier.NORMAL),
                    riskLevel = runCatching { RiskLevel.valueOf(entity.riskLevelName) }.getOrDefault(RiskLevel.LOW),
                    wasConfirmed = entity.wasConfirmed,
                    succeeded = entity.succeeded,
                    timestampMs = entity.timestampMs,
                )
            }
        }

    override suspend fun setKillSwitch(paused: Boolean) {
        _killSwitchActive.value = paused
    }

    override suspend fun appendRecord(record: AuditRecord) {
        auditLogDao.insert(
            AuditLogEntity(
                actionName = record.actionName,
                encryptedSummary = cryptoHelper.encrypt(record.summaryBnEn),
                tierName = record.tier.name,
                riskLevelName = record.riskLevel.name,
                wasConfirmed = record.wasConfirmed,
                succeeded = record.succeeded,
                timestampMs = record.timestampMs,
            ),
        )
    }
}
