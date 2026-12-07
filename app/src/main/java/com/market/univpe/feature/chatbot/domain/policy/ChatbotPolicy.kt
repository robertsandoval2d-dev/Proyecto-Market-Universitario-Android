package com.market.univpe.feature.chatbot.domain.policy

/**
 * Constantes de la política del chatbot. El dominio NO depende de otras features:
 * la paridad con `CreateProductUseCase` se verifica en `ChatbotPolicyConsistencyTest`.
 */
object ChatbotPolicy {
    const val INPUT_MAX_CHARS = 200

    /** Cada turno = un mensaje de usuario + una respuesta del asistente. */
    const val HISTORY_MAX_TURNS = 3
    const val HISTORY_MAX_CHARS_PER_MESSAGE = 240
    const val SESSION_MAX_MESSAGES = 60

    const val SEARCH_MAX_CARDS = 3
    const val SEARCH_QUERY_MAX_CHARS = 60
    const val ORDERS_MAX_CARDS = 5
    const val ORDERS_CACHE_TTL_MS = 20_000L
    const val PIN_VISIBLE_TTL_MS = 120_000L

    /** Tope de documentos leídos por búsqueda (consulta acotada, una sola lectura). */
    const val CATALOG_QUERY_LIMIT = 120
    const val CATALOG_TIMEOUT_MS = 5_000L
    const val ORDERS_TIMEOUT_MS = 6_000L

    const val MAX_LINES = 3
    const val MAX_BULLETS = 5
    const val MAX_LINES_OUT_OF_SCOPE = 2
    const val MAX_LINE_CHARS = 160
    const val MAX_BULLET_CHARS = 90

    /** >= MAX_LINES*MAX_LINE_CHARS + saltos y >= MAX_BULLETS*MAX_BULLET_CHARS + saltos. */
    const val MAX_REPLY_CHARS = 500

    /** Límites blandos del cliente; el backend es la fuente de verdad. */
    const val LLM_CALLS_PER_MINUTE = 6
    const val LLM_CALLS_PER_DAY = 30

    val DRAFT_NAME_LENGTH = 3..60
    val DRAFT_DESCRIPTION_LENGTH = 10..280
    const val PRICE_MIN = 0.10
    const val PRICE_MAX = 5000.0
    const val STOCK_MAX = 1000
    val STOCK_RANGE = 1..STOCK_MAX
}
