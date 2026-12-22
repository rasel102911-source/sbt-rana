package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud persistence repository backed by the app's single named Firestore database.
 *
 * Every read/write strictly scopes to `/users/{userId}` and mirrors the exact field sets
 * and bounds validated in `firestore.rules`.
 */
class RiyaCloudRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        firestore = FirebaseFirestore.getInstance(
            context.getString(R.string.firestore_database_id),
        ),
        auth = Firebase.auth,
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User not signed in")

    private fun userDocRef(uid: String) =
        firestore.collection(COLLECTION_USERS).document(uid)

    private fun memoriesRef(uid: String) =
        userDocRef(uid).collection(COLLECTION_MEMORIES)

    private fun routinesRef(uid: String) =
        userDocRef(uid).collection(COLLECTION_ROUTINES)

    fun observeProfile(uid: String): Flow<UserProfile?> =
        userDocRef(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    fun observeMemories(uid: String, limit: Long = 50L): Flow<List<CloudMemory>> =
        memoriesRef(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudMemory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
            }

    fun observeRoutines(uid: String): Flow<List<CloudRoutine>> =
        routinesRef(uid)
            .orderBy("scheduleHour", Query.Direction.ASCENDING)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudRoutine::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
            }

    suspend fun ensureAndUpdateProfile(
        displayName: String,
        preferredAddress: String,
        voicePitch: Float,
        speechRate: Float,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_USERS)
            return Result.failure(e)
        }
        val path = "$COLLECTION_USERS/$uid"
        val cleanName = displayName.trim().ifEmpty { "SBT Rana" }.take(80)
        val cleanAddress = preferredAddress.trim().ifEmpty { "রানা ভাই" }.take(40)
        val clampedPitch = voicePitch.toDouble().coerceIn(0.85, 1.45)
        val clampedRate = speechRate.toDouble().coerceIn(0.70, 1.25)

        return try {
            val docRef = userDocRef(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createData = mapOf(
                    "displayName" to cleanName,
                    "preferredAddress" to cleanAddress,
                    "voicePitch" to clampedPitch,
                    "speechRate" to clampedRate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createData).await()
            } else {
                val updateData = mapOf(
                    "displayName" to cleanName,
                    "preferredAddress" to cleanAddress,
                    "voicePitch" to clampedPitch,
                    "speechRate" to clampedRate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateData).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceSettings(
        displayName: String,
        preferredAddress: String,
        voicePitch: Float,
        speechRate: Float,
    ): Result<Unit> = ensureAndUpdateProfile(
        displayName = displayName,
        preferredAddress = preferredAddress,
        voicePitch = voicePitch,
        speechRate = speechRate,
    )

    suspend fun addMemory(
        memoryId: String,
        role: String,
        content: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, COLLECTION_MEMORIES)
            return Result.failure(e)
        }
        val safeId = memoryId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifEmpty { "mem_${System.currentTimeMillis()}" }
            .take(128)
        val safeRole = if (role == CloudMemory.ROLE_RIYA) CloudMemory.ROLE_RIYA else CloudMemory.ROLE_USER
        val safeContent = content.trim().take(2000)
        if (safeContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Memory content cannot be blank"))
        }
        val path = "$COLLECTION_USERS/$uid/$COLLECTION_MEMORIES/$safeId"
        return try {
            val payload = mapOf(
                "role" to safeRole,
                "content" to safeContent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            memoriesRef(uid).document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_MEMORIES)
            return Result.failure(e)
        }
        val path = "$COLLECTION_USERS/$uid/$COLLECTION_MEMORIES/$memoryId"
        return try {
            memoriesRef(uid).document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_MEMORIES)
            return Result.failure(e)
        }
        val path = "$COLLECTION_USERS/$uid/$COLLECTION_MEMORIES"
        return try {
            val docs = memoriesRef(uid).limit(200).get().await().documents
            if (docs.isNotEmpty()) {
                val batch = firestore.batch()
                docs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRoutine(
        routineId: String,
        title: String,
        scheduleHour: Int,
        scheduleMinute: Int,
        enabled: Boolean,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_ROUTINES)
            return Result.failure(e)
        }
        val safeId = routineId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifEmpty { "routine_${System.currentTimeMillis()}" }
            .take(128)
        val safeTitle = title.trim().ifEmpty { "Riya Routine" }.take(100)
        val safeHour = scheduleHour.coerceIn(0, 23).toLong()
        val safeMinute = scheduleMinute.coerceIn(0, 59).toLong()
        val path = "$COLLECTION_USERS/$uid/$COLLECTION_ROUTINES/$safeId"

        return try {
            val docRef = routinesRef(uid).document(safeId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createData = mapOf(
                    "title" to safeTitle,
                    "scheduleHour" to safeHour,
                    "scheduleMinute" to safeMinute,
                    "enabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createData).await()
            } else {
                val updateData = mapOf(
                    "title" to safeTitle,
                    "scheduleHour" to safeHour,
                    "scheduleMinute" to safeMinute,
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateData).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(routineId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_ROUTINES)
            return Result.failure(e)
        }
        val path = "$COLLECTION_USERS/$uid/$COLLECTION_ROUTINES/$routineId"
        return try {
            routinesRef(uid).document(routineId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_MEMORIES = "memories"
        const val COLLECTION_ROUTINES = "routines"
    }
}
