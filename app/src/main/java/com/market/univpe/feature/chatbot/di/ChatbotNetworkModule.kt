package com.market.univpe.feature.chatbot.di

import com.market.univpe.feature.chatbot.data.remote.ChatbotProxyApiService
import com.market.univpe.feature.chatbot.data.remote.ChatbotProxyConfig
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
annotation class ChatbotOkHttp

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ChatbotRetrofit

/**
 * Cliente HTTP del proxy de Cloud Run. Los tokens (Auth + App Check) se adjuntan en
 * `ChatbotProxyRemoteDataSource`, de forma cancelable, y no en un interceptor bloqueante.
 * Gson y GsonConverterFactory vienen de `NetworkModule` (misma instancia que el resto de la app).
 */
@Module
@InstallIn(SingletonComponent::class)
object ChatbotNetworkModule {

    @Provides
    @Singleton
    @ChatbotOkHttp
    fun provideChatbotOkHttpClient(baseOkHttpClient: OkHttpClient): OkHttpClient {
        return baseOkHttpClient.newBuilder()
            .connectTimeout(ChatbotProxyConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ChatbotProxyConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(ChatbotProxyConfig.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @ChatbotRetrofit
    fun provideChatbotRetrofit(
        @ChatbotOkHttp okHttpClient: OkHttpClient,
        gsonConverterFactory: GsonConverterFactory
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(ChatbotProxyConfig.retrofitBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(gsonConverterFactory)
            .build()
    }

    @Provides
    @Singleton
    fun provideChatbotProxyApiService(
        @ChatbotRetrofit retrofit: Retrofit
    ): ChatbotProxyApiService {
        return retrofit.create(ChatbotProxyApiService::class.java)
    }
}
