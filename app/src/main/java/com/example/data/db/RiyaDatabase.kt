package com.example.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "riya_memory")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String, // "user" | "riya" | "summary"
    val content: String,
    val timestampMs: Long,
)

@Entity(tableName = "riya_audit_log")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actionName: String,
    val encryptedSummary: String,
    val tierName: String,
    val riskLevelName: String,
    val wasConfirmed: Boolean,
    val succeeded: Boolean,
    val timestampMs: Long,
)

@Dao
interface MemoryDao {
    @Query("SELECT * FROM riya_memory ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity)

    @Query("DELETE FROM riya_memory")
    suspend fun clearAll()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM riya_audit_log ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AuditLogEntity)

    @Query("DELETE FROM riya_audit_log")
    suspend fun clearAll()
}

@Database(
    entities = [MemoryEntity::class, AuditLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RiyaDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun auditLogDao(): AuditLogDao
}
