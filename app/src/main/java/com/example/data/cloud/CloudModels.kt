package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Cloud-synced profile & voice persona preferences under `/users/{userId}`.
 *
 * Parity notes:
 * - No `is`-prefixed Boolean properties.
 * - `@DocumentId val id` is never written to Firestore maps.
 * - `createdAt` is immutable on updates; always read with `ServerTimestampBehavior.ESTIMATE`.
 */
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val preferredAddress: String = "রানা ভাই",
    val voicePitch: Double = 1.18,
    val speechRate: Double = 0.94,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Cloud-synced conversation memory item under `/users/{userId}/memories/{memoryId}`.
 */
@Keep
@IgnoreExtraProperties
data class CloudMemory(
    @DocumentId val id: String = "",
    val role: String = ROLE_USER,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_RIYA = "riya"
    }
}

/**
 * Cloud-synced daily routine entry under `/users/{userId}/routines/{routineId}`.
 */
@Keep
@IgnoreExtraProperties
data class CloudRoutine(
    @DocumentId val id: String = "",
    val title: String = "",
    val scheduleHour: Long = 8L,
    val scheduleMinute: Long = 0L,
    val enabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
