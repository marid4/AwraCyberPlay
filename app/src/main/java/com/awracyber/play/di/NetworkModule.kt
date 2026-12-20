package com.awracyber.play.di

import com.awracyber.play.data.remote.joox.JooxDataSource
import com.awracyber.play.data.remote.joox.JooxScraperDataSource
import com.awracyber.play.data.remote.youtube.YouTubeDataSource
import com.awracyber.play.data.remote.youtube.YouTubeScraperDataSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkBindModule {
    @Binds
    @Singleton
    abstract fun bindYouTubeDataSource(impl: YouTubeScraperDataSource): YouTubeDataSource

    @Binds
    @Singleton
    abstract fun bindJooxDataSource(impl: JooxScraperDataSource): JooxDataSource
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkProvideModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val dispatcher = Dispatcher().apply {
            maxRequests = 48
            maxRequestsPerHost = 16
        }
        return OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
}
