package com.example.brain.executor

import com.example.brain.AiRepository
import com.example.brain.schema.ExecutionPlan
import com.example.brain.schema.ToolCall
import com.example.brain.schema.ToolName
import com.example.core.model.ConfirmationRequest
import com.example.data.memory.MemoryEntry
import com.example.data.memory.MemoryRepository
import com.example.data.vault.AuditRecord
import com.example.data.vault.AuditVaultRepository
import com.example.voice.tts.RiyaTtsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ExecutionSnapshot(
    val isBusy: Boolean = false,
    val lastPlan: ExecutionPlan? = null,
    val completedResults: List<ToolExecutionResult> = emptyList(),
    val pendingConfirmation: ConfirmationRequest? = null,
    val spokenOutputBn: String? = null,
)

/**
 * Sequential multi-step command executor with:
 * - Hard Confirmation Gate before high-impact actions
 * - Encrypted Audit Vault logging (Room + AndroidKeyStore AES-GCM)
 * - Conversation Memory persistence (Room)
 * - Bilingual TTS queue output with instant barge-in stop
 */
@Singleton
class CommandExecutor @Inject constructor(
    private val aiRepository: AiRepository,
    private val toolHandler: ToolHandler,
    private val memoryRepository: MemoryRepository,
    private val auditVaultRepository: AuditVaultRepository,
    private val ttsEngine: RiyaTtsEngine,
) {
    private val _state = MutableStateFlow(ExecutionSnapshot())
    val state: StateFlow<ExecutionSnapshot> = _state.asStateFlow()

    private var activePlan: ExecutionPlan? = null
    private var remainingSteps: ArrayDeque<ToolCall> = ArrayDeque()
    private val accumulatedResults = mutableListOf<ToolExecutionResult>()

    suspend fun submitCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        _state.value = ExecutionSnapshot(isBusy = true)
        accumulatedResults.clear()

        memoryRepository.saveEntry(MemoryEntry(role = "user", content = trimmed))

        val plan = aiRepository.planCommands(trimmed)
        activePlan = plan
        remainingSteps = ArrayDeque(plan.steps)

        processQueue(confirmedCurrent = false)
    }

    suspend fun confirmPendingAction(confirmationId: String) {
        val pending = _state.value.pendingConfirmation ?: return
        if (pending.id != confirmationId) return
        processQueue(confirmedCurrent = true)
    }

    suspend fun cancelPendingAction(confirmationId: String) {
        val pending = _state.value.pendingConfirmation ?: return
        if (pending.id != confirmationId) return

        val skippedStep = remainingSteps.removeFirstOrNull()
        if (skippedStep != null) {
            val cancelled = ToolExecutionResult(
                step = skippedStep,
                status = ToolExecutionStatus.CANCELLED,
                messageBnEn = "রানা ভাই বাতিল করেছেন — কোনো কাজ করা হয়নি।",
                confirmedByUser = false,
            )
            accumulatedResults.add(cancelled)
            auditVaultRepository.appendRecord(
                AuditRecord(
                    actionName = skippedStep.toolName.wireName,
                    summaryBnEn = "Cancelled: ${skippedStep.dryRunDetail}",
                    tier = skippedStep.toolName.requiredTier,
                    riskLevel = skippedStep.toolName.riskLevel,
                    wasConfirmed = false,
                    succeeded = false,
                ),
            )
        }
        remainingSteps.clear()
        val reply = "ঠিক আছে রানা ভাই, কাজটি বাতিল করেছি।"
        memoryRepository.saveEntry(MemoryEntry(role = "riya", content = reply))
        ttsEngine.enqueue(reply)
        _state.value = ExecutionSnapshot(
            isBusy = false,
            lastPlan = activePlan,
            completedResults = accumulatedResults.toList(),
            pendingConfirmation = null,
            spokenOutputBn = reply,
        )
    }

    private suspend fun processQueue(confirmedCurrent: Boolean) {
        var allowFirstConfirmed = confirmedCurrent

        while (remainingSteps.isNotEmpty()) {
            val next = remainingSteps.first()
            if (next.toolName.requiresConfirmation && !allowFirstConfirmed) {
                val confirmation = ConfirmationRequest(
                    id = next.id,
                    actionTitle = next.toolName.wireName.replace("_", " ").uppercase(),
                    promptBn = next.humanPreviewBn,
                    riskLevel = next.toolName.riskLevel,
                    requiredTier = next.toolName.requiredTier,
                    dryRunPreview = next.dryRunDetail,
                )
                ttsEngine.enqueue(next.humanPreviewBn)
                _state.value = ExecutionSnapshot(
                    isBusy = false,
                    lastPlan = activePlan,
                    completedResults = accumulatedResults.toList(),
                    pendingConfirmation = confirmation,
                    spokenOutputBn = next.humanPreviewBn,
                )
                return
            }

            remainingSteps.removeFirst()
            val result = toolHandler.execute(next, confirmedByUser = allowFirstConfirmed)
            accumulatedResults.add(result)

            auditVaultRepository.appendRecord(
                AuditRecord(
                    actionName = next.toolName.wireName,
                    summaryBnEn = result.messageBnEn,
                    tier = next.toolName.requiredTier,
                    riskLevel = next.toolName.riskLevel,
                    wasConfirmed = allowFirstConfirmed,
                    succeeded = result.status == ToolExecutionStatus.SUCCEEDED,
                ),
            )
            allowFirstConfirmed = false
        }

        val lastMessage = accumulatedResults.lastOrNull()?.messageBnEn ?: activePlan?.spokenSummaryBn
        val lastTool = accumulatedResults.lastOrNull()?.step?.toolName
        if (!lastMessage.isNullOrBlank()) {
            memoryRepository.saveEntry(MemoryEntry(role = "riya", content = lastMessage))
            if (lastTool != ToolName.STOP_LISTENING) {
                ttsEngine.enqueue(lastMessage)
            }
        }
        _state.value = ExecutionSnapshot(
            isBusy = false,
            lastPlan = activePlan,
            completedResults = accumulatedResults.toList(),
            pendingConfirmation = null,
            spokenOutputBn = lastMessage,
        )
    }
}
