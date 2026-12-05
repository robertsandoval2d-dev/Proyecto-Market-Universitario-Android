package com.market.univpe.feature.chatbot.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GroqChatResponseDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("object")
    val objectType: String? = null,
    @SerializedName("model")
    val model: String? = null,
    @SerializedName("choices")
    val choices: List<GroqChoiceDto>? = null,
    @SerializedName("usage")
    val usage: GroqUsageDto? = null
)

data class GroqChoiceDto(
    @SerializedName("index")
    val index: Int? = null,
    @SerializedName("finish_reason")
    val finishReason: String? = null,
    @SerializedName("message")
    val message: GroqChoiceMessageDto? = null
)

data class GroqChoiceMessageDto(
    @SerializedName("role")
    val role: String? = null,
    @SerializedName("content")
    val content: String? = null
)

data class GroqUsageDto(
    @SerializedName("prompt_tokens")
    val promptTokens: Int? = null,
    @SerializedName("completion_tokens")
    val completionTokens: Int? = null,
    @SerializedName("total_tokens")
    val totalTokens: Int? = null
)
