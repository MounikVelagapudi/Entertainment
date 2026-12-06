package com.example.entertainment.core.ai.di

import com.example.entertainment.core.ai.data.FirebaseAiTextGenerator
import com.example.entertainment.core.ai.domain.AiTextGenerator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/* Cloud only for now. The on-device path goes behind a routing AiTextGenerator bound here. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {

    @Binds
    @Singleton
    abstract fun bindAiTextGenerator(impl: FirebaseAiTextGenerator): AiTextGenerator
}
