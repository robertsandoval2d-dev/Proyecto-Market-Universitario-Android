package com.market.univpe.feature.chatbot.data.remote

import com.market.univpe.BuildConfig

object GroqConfig {
    const val MODEL = "openai/gpt-oss-20b"
    const val FALLBACK_MODEL = "openai/gpt-oss-120b"
    const val FALLBACK_ENABLED = true

    const val TEMPERATURE = 0.3
    const val MAX_COMPLETION_TOKENS = 800
    const val RETRY_MAX_COMPLETION_TOKENS = 1200
    const val REASONING_EFFORT = "low"
    const val INCLUDE_REASONING = false

    const val CONNECT_TIMEOUT_SECONDS = 10L
    const val READ_TIMEOUT_SECONDS = 25L
    const val CALL_TIMEOUT_SECONDS = 30L

    const val DEFAULT_BASE_URL = "https://api.groq.com/openai/v1/"

    val DEFAULT_STRUCTURED_MODE: StructuredMode = StructuredMode.JSON_SCHEMA_STRICT

    fun baseUrl(): String {
        val configured = BuildConfig.GROQ_BASE_URL.trim()
        return if (configured.isBlank()) {
            DEFAULT_BASE_URL
        } else if (configured.endsWith("/")) {
            configured
        } else {
            "$configured/"
        }
    }

    fun apiKey(): String = BuildConfig.GROQ_API_KEY.trim()

    enum class StructuredMode {
        JSON_SCHEMA_STRICT,
        JSON_SCHEMA_BEST_EFFORT,
        JSON_OBJECT
    }
}
