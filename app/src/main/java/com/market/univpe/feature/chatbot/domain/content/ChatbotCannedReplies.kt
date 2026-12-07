package com.market.univpe.feature.chatbot.domain.content

/**
 * Textos de la conversación que se guardan como datos en la sesión (no son recursos de UI).
 * Los textos de interfaz (títulos, botones, banners) viven en `res/values/strings_chatbot.xml`.
 */
object ChatbotCannedReplies {

    const val WELCOME =
        "¡Hola! Soy el asistente de Market UNIVPE. Elige una opción o escríbeme."

    // Texto que se muestra como mensaje del usuario al pulsar un chip.
    const val USER_ACTIVE_ORDERS = "Mis pedidos activos"
    const val USER_HOW_TO_ORDER = "¿Cómo hacer una orden?"

    val HOW_TO_ORDER: String = listOf(
        "• Abre el producto y toca «Solicitar Pedido» (cantidad y nota).",
        "• El vendedor acepta tu pedido.",
        "• Coordinen por chat o notas de voz y fijen un punto dentro del campus UNMSM.",
        "• Encuéntrense y revisa el producto.",
        "• Entrega tu PIN de 4 dígitos al vendedor para cerrar la entrega."
    ).joinToString("\n")

    const val NO_BUSINESS =
        "Para publicar necesitas crear tu negocio primero.\nToca el botón para ir a Mi Negocio."

    const val BUSINESS_SUSPENDED =
        "Tu negocio está suspendido actualmente y no puede publicar.\nRevisa el estado en Mi Negocio o contacta a soporte."

    const val ELIGIBILITY_FAILED =
        "No pude verificar el estado de tu negocio. Intenta de nuevo."

    const val PUBLISH_START =
        "Cuéntame qué vendes: nombre, precio y stock (o indica si es un servicio)."

    const val ASK_DESCRIPTION_IDEAS =
        "Anotado. Ahora dame datos clave o una idea rápida (estado, edición, detalles) y redacto una buena descripción por ti."

    const val DRAFT_COMPLETE =
        "Ya tengo todos los datos listos. Puedes abrir el formulario para revisarlos y publicar."

    const val ASK_MORE_DETAILS =
        "¿Qué otros detalles tiene tu producto o servicio?"

    const val DRAFT_INCOMPLETE =
        "Completa los datos del producto antes de abrir el formulario."

    const val SEARCH_PROMPT =
        "¿Qué producto deseas buscar? Escríbelo y lo reviso en el catálogo."

    const val NO_ACTIVE_ORDERS =
        "No tienes pedidos activos en este momento."

    const val ACTIVE_ORDERS_HEADER =
        "Estos son tus pedidos activos:"

    const val ORDERS_LOAD_FAILED =
        "No pude cargar tus pedidos activos en este momento. Revisa la pestaña Pedidos o intenta de nuevo."

    const val ORDERS_TIMEOUT =
        "Tus pedidos tardaron demasiado en cargar. Intenta de nuevo."

    const val SEARCH_RESULTS_HEADER =
        "Esto encontré en el catálogo:"

    fun noSearchResults(query: String): String =
        "No encontré productos para «$query»."

    const val CATALOG_UNAVAILABLE =
        "No pude cargar el catálogo en este momento. Intenta de nuevo."

    const val CATALOG_TIMEOUT =
        "El catálogo tardó demasiado en responder. Intenta de nuevo."

    const val OUT_OF_SCOPE_FALLBACK =
        "Solo puedo ayudarte con compras, ventas, pedidos y publicaciones en Market UNIVPE.\n¿Qué deseas hacer en la app?"

    const val OFFLINE =
        "Sin conexión. Los botones de búsqueda y pedidos siguen disponibles cuando vuelvas a conectarte."

    const val DAILY_QUOTA_EXCEEDED =
        "Llegaste al límite de consultas de hoy; los botones y búsquedas siguen funcionando."

    fun shortRateLimit(seconds: Int): String =
        "Muchas consultas seguidas. Intenta en ${seconds.coerceAtLeast(1)} s."

    const val ASSISTANT_UNAVAILABLE =
        "El asistente no está disponible por ahora. Usa los botones."

    const val SESSION_EXPIRED =
        "Tu sesión expiró. Vuelve a iniciar sesión para usar el asistente."

    const val ACCOUNT_RESTRICTED =
        "Tu cuenta no puede usar el asistente en este momento."

    const val APP_CHECK_FAILED =
        "No pude verificar la integridad de la app. Actualiza Google Play Services e intenta de nuevo."

    const val OVERLOADED =
        "El asistente está saturado. Intenta de nuevo o usa los botones."

    const val TIMEOUT =
        "Tardó demasiado en responder. Intenta de nuevo."

    const val BAD_RESPONSE =
        "No pude entender la respuesta. Intenta reformular tu mensaje."

    const val REQUEST_TOO_LARGE =
        "Tu mensaje es muy largo; resúmelo en pocas palabras."

    const val GENERIC_ERROR =
        "Ocurrió un problema al consultar el asistente. Intenta de nuevo."

    fun safeMeetingPoints(pointNames: List<String>): String {
        val formatted = if (pointNames.isEmpty()) {
            "Biblioteca Central, Comedor Universitario y Puertas del campus UNMSM"
        } else {
            pointNames.joinToString(", ")
        }
        return "Puntos seguros en el campus UNMSM: $formatted.\nPuedes fijar el punto exacto desde el chat del pedido."
    }
}
