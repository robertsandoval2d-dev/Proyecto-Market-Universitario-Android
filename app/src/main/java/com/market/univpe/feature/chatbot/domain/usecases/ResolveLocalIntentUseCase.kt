package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LocalIntent {
    data class Search(val query: String) : LocalIntent

    /** "Quiero buscar:" sin término: se responde localmente, sin gastar cuota. */
    data object SearchPrompt : LocalIntent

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

        // 1. "Quiero buscar[:] <query>" (el prefijo debe ser la palabra completa)
        SEARCH_PREFIX_REGEX.find(trimmed)?.let { match ->
            val query = limitQuery(match.groupValues[1].trim())
            return if (query.isEmpty()) LocalIntent.SearchPrompt else LocalIntent.Search(query)
        }

        // 2. "Quiero publicar[:] <texto>": se conserva TODO el texto posterior al prefijo
        PUBLISH_PREFIX_REGEX.find(trimmed)?.let { match ->
            return LocalIntent.PublishStart(match.groupValues[1].trim())
        }

        // 3. "Descripción: <notas>"
        DESCRIPTION_PREFIX_REGEX.find(trimmed)?.let { match ->
            val notes = match.groupValues[1].trim()
            if (notes.isNotEmpty()) return LocalIntent.DraftDescription(notes)
        }

        val normalized = normalize(trimmed)

        // 4. Consultas deterministas de pedidos activos
        if (activeOrdersRegex.matches(normalized)) return LocalIntent.ActiveOrders

        // 5. Preguntas sobre el flujo de orden
        if (howToOrderRegex.matches(normalized)) return LocalIntent.HowToOrder

        // 6. Puntos seguros de entrega en campus
        if (safePointsRegex.matches(normalized)) return LocalIntent.SafePoints

        return null
    }

    /** Recorta consultas largas en vez de enviarlas al LLM: la búsqueda local no necesita más. */
    private fun limitQuery(query: String): String {
        val max = ChatbotPolicy.SEARCH_QUERY_MAX_CHARS
        if (query.length <= max) return query
        val cut = query.take(max)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace >= max / 2) cut.substring(0, lastSpace) else cut).trim()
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

        // (?i) sin distinguir mayúsculas, (?s) el punto abarca saltos de línea.
        private val SEARCH_PREFIX_REGEX =
            Regex("(?is)^quiero\\s+buscar\\b\\s*[:,\\-–—]?\\s*(.*)$")
        private val PUBLISH_PREFIX_REGEX =
            Regex("(?is)^quiero\\s+publicar\\b\\s*[:,\\-–—]?\\s*(.*)$")
        private val DESCRIPTION_PREFIX_REGEX =
            Regex("(?is)^descripci[oó]n\\s*:\\s*(.*)$")

        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val PUNCTUATION_REGEX = Regex("[¿?¡!.,;]+")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
    }
}
