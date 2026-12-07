package com.market.univpe.feature.chatbot.data.remote.dto

import com.google.gson.annotations.SerializedName

// ---------- Request ----------

data class ChatbotProxyRequestDto(
    @SerializedName("clientRequestId")
    val clientRequestId: String,
    @SerializedName("message")
    val message: String,
    @SerializedName("history")
    val history: List<ChatTurnDto>,
    @SerializedName("draft")
    val draft: BotDraftDto? = null
)

data class ChatTurnDto(
    @SerializedName("role")
    val role: String,
    @SerializedName("text")
    val text: String
)

// ---------- Response ----------

data class ChatbotProxyResponseDto(
    @SerializedName("intent")
    val intent: String? = null,
    @SerializedName("reply")
    val reply: String? = null,
    @SerializedName("query")
    val query: String? = null,
    @SerializedName("draft")
    val draft: BotDraftDto? = null
)

/** Mismo objeto en la petición (estado actual) y en la respuesta (parche). */
data class BotDraftDto(
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("description")
    val description: String? = null,
    @SerializedName("price")
    val price: Double? = null,
    @SerializedName("category")
    val category: String? = null,
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("stock")
    val stock: Int? = null,
    @SerializedName("clearFields")
    val clearFields: List<String>? = null
)

// ---------- Error (HTTP != 2xx) ----------

data class ChatbotProxyErrorEnvelopeDto(
    @SerializedName("error")
    val error: ChatbotProxyErrorDto? = null
)

data class ChatbotProxyErrorDto(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("retryAfterSeconds")
    val retryAfterSeconds: Int? = null
)
