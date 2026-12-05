package com.market.univpe.feature.chatbot.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GroqErrorEnvelopeDto(
    @SerializedName("error")
    val error: GroqErrorDetailDto? = null
)

data class GroqErrorDetailDto(
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("code")
    val code: String? = null
)
