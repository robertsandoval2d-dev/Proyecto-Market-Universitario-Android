package com.market.univpe.feature.chatbot.data.remote

import com.market.univpe.feature.chatbot.data.remote.dto.GroqChatRequestDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqChatResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface GroqApiService {

    @POST("chat/completions")
    suspend fun createChatCompletion(
        @Body request: GroqChatRequestDto
    ): Response<GroqChatResponseDto>
}
