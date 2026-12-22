package com.example.core.model

/**
 * Finite state machine for Riya's voice and command lifecycle.
 */
sealed interface AssistantState {
    data object Idle : AssistantState
    data object Standby : AssistantState
    data object Listening : AssistantState
    data class Thinking(val command: String) : AssistantState
    data class Speaking(val utterance: String) : AssistantState
    data class AwaitingConfirmation(val request: ConfirmationRequest) : AssistantState
    data object Paused : AssistantState
    data class Error(val message: String) : AssistantState
}

/**
 * High-impact or destructive actions MUST pass through a Confirmation Gate
 * before execution (e.g., reboot, shutdown, uninstall, calls/SMS, account actions).
 */
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
}

data class ConfirmationRequest(
    val id: String,
    val actionTitle: String,
    val promptBn: String,
    val riskLevel: RiskLevel,
    val requiredTier: PrivilegeTier,
    val dryRunPreview: String,
)
