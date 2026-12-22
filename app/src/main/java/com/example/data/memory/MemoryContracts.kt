package com.example.data.memory

import kotlinx.coroutines.flow.Flow

/**
 * Phase 1 contract for Riya's Room-backed conversational & preference memory.
 * Implemented in Phase 4 with Room entities, DAOs, and summary pruning.
 */
data class MemoryEntry(
    val id: Long = 0L,
    val role: String, // "user" | "riya" | "summary"
    val content: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

interface MemoryRepository {
    fun observeRecentMemories(limit: Int = 20): Flow<List<MemoryEntry>>
    suspend fun saveEntry(entry: MemoryEntry)
    suspend fun clearAll()
}
