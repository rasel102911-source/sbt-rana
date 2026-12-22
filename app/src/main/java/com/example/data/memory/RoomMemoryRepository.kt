package com.example.data.memory

import com.example.data.db.MemoryDao
import com.example.data.db.MemoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomMemoryRepository @Inject constructor(
    private val memoryDao: MemoryDao,
) : MemoryRepository {

    override fun observeRecentMemories(limit: Int): Flow<List<MemoryEntry>> =
        memoryDao.observeRecent(limit).map { entities ->
            entities.map { entity ->
                MemoryEntry(
                    id = entity.id,
                    role = entity.role,
                    content = entity.content,
                    timestampMs = entity.timestampMs,
                )
            }
        }

    override suspend fun saveEntry(entry: MemoryEntry) {
        memoryDao.insert(
            MemoryEntity(
                id = entry.id,
                role = entry.role,
                content = entry.content,
                timestampMs = entry.timestampMs,
            ),
        )
    }

    override suspend fun clearAll() {
        memoryDao.clearAll()
    }
}
