package com.example.usercredentials.di

import com.example.usercredentials.data.RegisterApi
import com.example.usercredentials.data.UserCredentialsRepoImpl
import com.example.usercredentials.domain.UserCredentialsRepo
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class RegisterBindings {

    @Binds
    abstract fun bindUserCredentialsRepo(impl: UserCredentialsRepoImpl): UserCredentialsRepo
}

@Module
@InstallIn(SingletonComponent::class)
object RegisterModule {

    /* Own client, the app's one is set up for TMDB. */
    @Provides
    @Singleton
    fun provideRegisterApi(): RegisterApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
            .build()

        return Retrofit.Builder()
            .baseUrl(RegisterApi.BASE_URL)
            .client(client)
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(RegisterApi::class.java)
    }
}
