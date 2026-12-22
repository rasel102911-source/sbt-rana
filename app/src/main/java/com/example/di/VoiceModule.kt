package com.example.di

import com.example.voice.wakeword.LocalWakeWordEngine
import com.example.voice.wakeword.WakeWordEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt bindings for Phase 2 voice & wake-word engine interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class VoiceModule {

    @Binds
    @Singleton
    abstract fun bindWakeWordEngine(
        impl: LocalWakeWordEngine,
    ): WakeWordEngine
}
