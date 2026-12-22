package com.example.di

import com.example.brain.executor.DefaultToolHandler
import com.example.brain.executor.ToolHandler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt bindings for Phase 3 command planning & tool execution.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BrainModule {

    @Binds
    @Singleton
    abstract fun bindToolHandler(
        impl: DefaultToolHandler,
    ): ToolHandler
}
