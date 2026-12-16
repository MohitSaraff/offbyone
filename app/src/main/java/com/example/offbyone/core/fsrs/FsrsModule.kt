package com.example.offbyone.core.fsrs

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FsrsModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()
}
