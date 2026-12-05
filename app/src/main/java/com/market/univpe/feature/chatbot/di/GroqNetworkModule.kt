package com.market.univpe.feature.chatbot.di

import com.google.gson.Gson
import com.market.univpe.feature.chatbot.data.remote.GroqApiService
import com.market.univpe.feature.chatbot.data.remote.GroqAuthInterceptor
import com.market.univpe.feature.chatbot.data.remote.GroqConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GroqOkHttp

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GroqRetrofit

@Module
@InstallIn(SingletonComponent::class)
object GroqNetworkModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    @Provides
    @Singleton
    fun provideGroqAuthInterceptor(): GroqAuthInterceptor {
        return GroqAuthInterceptor(apiKeyProvider = { GroqConfig.apiKey() })
    }

    @Provides
    @Singleton
    @GroqOkHttp
    fun provideGroqOkHttpClient(
        baseOkHttpClient: OkHttpClient,
        authInterceptor: GroqAuthInterceptor
    ): OkHttpClient {
        return baseOkHttpClient.newBuilder()
            .addInterceptor(authInterceptor)
            .connectTimeout(GroqConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(GroqConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(GroqConfig.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @GroqRetrofit
    fun provideGroqRetrofit(
        @GroqOkHttp okHttpClient: OkHttpClient,
        gsonConverterFactory: GsonConverterFactory
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(GroqConfig.baseUrl())
            .client(okHttpClient)
            .addConverterFactory(gsonConverterFactory)
            .build()
    }

    @Provides
    @Singleton
    fun provideGroqApiService(
        @GroqRetrofit retrofit: Retrofit
    ): GroqApiService {
        return retrofit.create(GroqApiService::class.java)
    }
}
