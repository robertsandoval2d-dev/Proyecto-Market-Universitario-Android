package com.market.univpe.feature.chatbot.data.remote

import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyRequestDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface ChatbotProxyApiService {

    @POST(ChatbotProxyConfig.CHAT_ROUTE)
    suspend fun sendMessage(
        @Header("Authorization") authorization: String,
        @Header("X-Firebase-AppCheck") appCheckToken: String,
        @Body request: ChatbotProxyRequestDto
    ): Response<ChatbotProxyResponseDto>
}
