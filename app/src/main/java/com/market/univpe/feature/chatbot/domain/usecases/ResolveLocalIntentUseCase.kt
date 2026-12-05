package com.market.univpe.feature.chatbot.domain.usecases

import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LocalIntent {
    data class Search(val query: String) : LocalIntent
    data object ActiveOrders : LocalIntent
    data object HowToOrder : LocalIntent
    data object SafePoints : LocalIntent
    data class PublishStart(val initialText: String) : LocalIntent
    data class DraftDescription(val notes: String) : LocalIntent
}

@Singleton
class ResolveLocalIntentUseCase @Inject constructor() {

    private val activeOrdersRegex = Regex(
        "^(ver\\s+)?(mis\\s+pedidos(\\s+activos)?|pedidos\\s+activos|estado\\s+de\\s+mi(s)?\\s+pedido(s)?|mis\\s+ordenes)$"
    )
    private val howToOrderRegex = Regex(
        ".*como\\s+(hago|hacer|realizo|realizar|compro|comprar|pido|pedir)\\s+(una\\s+|un\\s+)?(orden|pedido|compra|producto).*"
    )
    private val safePointsRegex = Regex(
        ".*(punto(s)?\\s+(seguro(s)?|de\\s+encuentro)|donde\\s+(me\\s+)?encuentro|lugares\\s+de\\s+entrega).*"
    )

    operator fun invoke(rawInput: String): LocalIntent? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val normalized = normalize(trimmed)

        // 1. Prefijo de búsqueda desde chip: "Quiero buscar: <query>"
        if (normalized.startsWith(SEARCH_PREFIX_NORMALIZED)) {
            val rawQuery = extractAfterColon(trimmed)
            if (rawQuery.length in 1..60) {
                return LocalIntent.Search(rawQuery)
            }
            return null
        }

        // 2. Prefijo de publicación desde chip: "Quiero publicar: <texto>"
        if (normalized.startsWith(PUBLISH_PREFIX_NORMALIZED)) {
            val rest = extractAfterColon(trimmed)
            return LocalIntent.PublishStart(rest)
        }

        // 3. Prefijo de descripción: "Descripción: <notas>"
        if (normalized.startsWith("descripcion:")) {
            val rest = extractAfterColon(trimmed)
            if (rest.isNotEmpty()) {
                return LocalIntent.DraftDescription(rest)
            }
        }

        // 4. Consultas deterministas de pedidos activos
        if (activeOrdersRegex.matches(normalized)) {
            return LocalIntent.ActiveOrders
        }

        // 5. Preguntas sobre el flujo de orden
        if (howToOrderRegex.matches(normalized)) {
            return LocalIntent.HowToOrder
        }

        // 6. Puntos seguros de entrega en campus
        if (safePointsRegex.matches(normalized)) {
            return LocalIntent.SafePoints
        }

        return null
    }

    private fun extractAfterColon(original: String): String {
        val colonIndex = original.indexOf(':')
        return if (colonIndex != -1 && colonIndex + 1 < original.length) {
            original.substring(colonIndex + 1).trim()
        } else {
            ""
        }
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(DIACRITICS_REGEX, "")
            .replace(PUNCTUATION_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    companion object {
        const val DESCRIPTION_PREFIX = "Descripción: "
        private const val SEARCH_PREFIX_NORMALIZED = "quiero buscar"
        private const val PUBLISH_PREFIX_NORMALIZED = "quiero publicar"
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val PUNCTUATION_REGEX = Regex("[¿?¡!.,;]+")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
    }
}
