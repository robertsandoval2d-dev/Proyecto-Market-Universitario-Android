package com.market.univpe.feature.chatbot.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GroqChatRequestDto(
    @SerializedName("model")
    val model: String,
    @SerializedName("messages")
    val messages: List<GroqMessageDto>,
    @SerializedName("temperature")
    val temperature: Double,
    @SerializedName("max_completion_tokens")
    val maxCompletionTokens: Int,
    @SerializedName("reasoning_effort")
    val reasoningEffort: String,
    @SerializedName("include_reasoning")
    val includeReasoning: Boolean,
    @SerializedName("response_format")
    val responseFormat: GroqResponseFormatDto
)

data class GroqMessageDto(
    @SerializedName("role")
    val role: String,
    @SerializedName("content")
    val content: String
)

data class GroqResponseFormatDto(
    @SerializedName("type")
    val type: String,
    @SerializedName("json_schema")
    val jsonSchema: GroqJsonSchemaPayloadDto? = null
)

data class GroqJsonSchemaPayloadDto(
    @SerializedName("name")
    val name: String,
    @SerializedName("strict")
    val strict: Boolean,
    @SerializedName("schema")
    val schema: Map<String, Any>
)
