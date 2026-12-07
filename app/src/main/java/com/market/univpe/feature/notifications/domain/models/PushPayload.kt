package com.market.univpe.feature.notifications.domain.models

/**
 * Contrato del payload "data" que envían las Cloud Functions.
 * Las claves deben coincidir EXACTAMENTE con las de functions/src.
 */
data class PushPayload(
    val type: PushType,
    val title: String,
    val body: String,
    val orderId: String?,
    /** Chat: quién escribió. Opcional (pushes antiguos no lo traen). */
    val senderName: String? = null,
    /** Chat: título de la conversación (el producto). Opcional. */
    val conversationTitle: String? = null
) {
    companion object {
        const val KEY_TYPE = "type"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_ORDER_ID = "orderId"
        const val KEY_SENDER_NAME = "senderName"
        const val KEY_CONVERSATION_TITLE = "conversationTitle"

        fun fromData(data: Map<String, String>): PushPayload? {
            val title = data[KEY_TITLE] ?: return null
            return PushPayload(
                type = PushType.fromValue(data[KEY_TYPE]),
                title = title,
                body = data[KEY_BODY].orEmpty(),
                orderId = data[KEY_ORDER_ID]?.takeIf { it.isNotBlank() },
                senderName = data[KEY_SENDER_NAME]?.takeIf { it.isNotBlank() },
                conversationTitle = data[KEY_CONVERSATION_TITLE]?.takeIf { it.isNotBlank() }
            )
        }
    }
}

enum class PushType(val value: String) {
    CHAT_MESSAGE("chat_message"),
    ORDER_REQUEST("order_request"),
    GENERIC("generic");

    companion object {
        fun fromValue(value: String?): PushType = entries.firstOrNull { it.value == value } ?: GENERIC
    }
}
