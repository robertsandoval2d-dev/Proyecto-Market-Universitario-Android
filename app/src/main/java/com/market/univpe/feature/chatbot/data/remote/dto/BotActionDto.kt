package com.market.univpe.feature.chatbot.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BotActionDto(
    @SerializedName("intent")
    val intent: String? = null,
    @SerializedName("reply")
    val reply: String? = null,
    @SerializedName("query")
    val query: String? = null,
    @SerializedName("draft")
    val draft: BotDraftPatchDto? = null
)

data class BotDraftPatchDto(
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
    val stock: Int? = null
)
