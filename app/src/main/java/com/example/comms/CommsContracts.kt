package com.example.comms

/**
 * Phase 1 contract for Confirmation-Gated communications & scheduled reminders.
 * Implemented in Phase 4 via Call/SMS intents, AlarmManager, and WorkManager.
 */
data class ReminderSpec(
    val id: String,
    val title: String,
    val triggerAtEpochMs: Long,
    val spokenMessageBn: String,
)

interface CommsController {
    suspend fun prepareDialIntent(phoneNumber: String): Boolean
    suspend fun scheduleReminder(spec: ReminderSpec): Boolean
}
