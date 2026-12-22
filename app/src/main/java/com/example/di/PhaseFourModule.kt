package com.example.di

import com.example.comms.AndroidCommsController
import com.example.comms.CommsController
import com.example.vision.PlaceholderVisionAnalyzer
import com.example.vision.VisionAnalyzer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PhaseFourModule {

    @Binds
    @Singleton
    abstract fun bindVisionAnalyzer(
        impl: PlaceholderVisionAnalyzer,
    ): VisionAnalyzer

    @Binds
    @Singleton
    abstract fun bindCommsController(
        impl: AndroidCommsController,
    ): CommsController
}
