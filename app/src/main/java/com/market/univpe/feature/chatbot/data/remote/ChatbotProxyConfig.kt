package com.market.univpe.feature.chatbot.data.remote

import com.market.univpe.BuildConfig

object ChatbotProxyConfig {
    /** Ruta relativa a `CHATBOT_PROXY_BASE_URL` (constante: se usa en la anotación Retrofit). */
    const val CHAT_ROUTE = "v1/chatbot/messages"

    const val CONNECT_TIMEOUT_SECONDS = 10L
    const val READ_TIMEOUT_SECONDS = 40L

    /** El proxy puede reintentar/usar modelo de respaldo internamente; margen sobre su presupuesto. */
    const val CALL_TIMEOUT_SECONDS = 45L

    /** Base URL válida pero inalcanzable, solo para poder construir Retrofit si no hay configuración. */
    const val PLACEHOLDER_BASE_URL = "https://chatbot-proxy.invalid/"

    fun configuredBaseUrl(): String {
        val configured = BuildConfig.CHATBOT_PROXY_BASE_URL.trim()
        return when {
            configured.isEmpty() -> ""
            configured.endsWith("/") -> configured
            else -> "$configured/"
        }
    }

    fun isConfigured(): Boolean = configuredBaseUrl().isNotEmpty()

    fun retrofitBaseUrl(): String = configuredBaseUrl().ifEmpty { PLACEHOLDER_BASE_URL }
}
