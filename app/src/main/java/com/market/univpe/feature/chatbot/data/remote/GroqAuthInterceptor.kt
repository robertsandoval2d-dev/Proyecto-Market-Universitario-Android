package com.market.univpe.feature.chatbot.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class GroqAuthInterceptor(
    private val apiKeyProvider: () -> String
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val key = apiKeyProvider().trim()
        val request = if (key.isNotEmpty()) {
            original.newBuilder()
                .header("Authorization", "Bearer $key")
                .header("Content-Type", "application/json")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}
