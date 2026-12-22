package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.db.AuditLogDao
import com.example.data.db.MemoryDao
import com.example.data.db.RiyaDatabase
import com.example.data.memory.MemoryRepository
import com.example.data.memory.RoomMemoryRepository
import com.example.data.vault.AuditVaultRepository
import com.example.data.vault.RoomAuditVaultRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRiyaDatabase(
        @ApplicationContext context: Context,
    ): RiyaDatabase = Room.databaseBuilder(
        context,
        RiyaDatabase::class.java,
        "riya_local.db",
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    @Provides
    fun provideMemoryDao(db: RiyaDatabase): MemoryDao = db.memoryDao()

    @Provides
    fun provideAuditLogDao(db: RiyaDatabase): AuditLogDao = db.auditLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

    @Binds
    @Singleton
    abstract fun bindMemoryRepository(
        impl: RoomMemoryRepository,
    ): MemoryRepository

    @Binds
    @Singleton
    abstract fun bindAuditVaultRepository(
        impl: RoomAuditVaultRepository,
    ): AuditVaultRepository
}
