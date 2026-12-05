package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.chatbot.domain.models.BotIntent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResponseSanitizer @Inject constructor() {

    private val bulletRegex = Regex("^([-•*]|\\d+[.)])\\s+.*")
    private val headingRegex = Regex("^#{1,6}\\s*")

    fun sanitize(rawText: String, intent: BotIntent): String {
        if (rawText.isBlank()) return ""

        val cleaned = stripMarkdown(rawText)
        val nonEmptyLines = cleaned
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (nonEmptyLines.isEmpty()) return ""

        val bulletCount = nonEmptyLines.count { bulletRegex.matches(it) }
        val isBulletList = bulletCount >= 3

        val maxLines = when {
            intent == BotIntent.OUT_OF_SCOPE -> ChatbotPolicy.MAX_LINES_OUT_OF_SCOPE
            isBulletList -> ChatbotPolicy.MAX_BULLETS
            else -> ChatbotPolicy.MAX_LINES
        }

        val boundedLines = nonEmptyLines
            .take(maxLines)
            .map { truncateAtBoundary(it, ChatbotPolicy.MAX_LINE_CHARS) }

        val joined = boundedLines.joinToString("\n")
        return truncateAtBoundary(joined, ChatbotPolicy.MAX_REPLY_CHARS)
    }

    private fun stripMarkdown(text: String): String {
        return text
            .replace("```", "")
            .replace("`", "")
            .replace("**", "")
            .replace("__", "")
            .lines()
            .joinToString("\n") { line ->
                line.replace(headingRegex, "")
            }
    }

    private fun truncateAtBoundary(text: String, maxChars: Int): String {
        if (text.length <= maxChars) return text
        if (maxChars <= 1) return text.take(maxChars)

        val candidate = text.substring(0, maxChars - 1)
        val lastSentenceEnd = maxOf(
            candidate.lastIndexOf('.'),
            candidate.lastIndexOf('!'),
            candidate.lastIndexOf('?')
        )
        if (lastSentenceEnd >= (maxChars * 0.55).toInt()) {
            return candidate.substring(0, lastSentenceEnd + 1).trimEnd()
        }

        val lastSpace = candidate.lastIndexOf(' ')
        return if (lastSpace >= (maxChars * 0.5).toInt()) {
            candidate.substring(0, lastSpace).trimEnd() + "…"
        } else {
            candidate.trimEnd() + "…"
        }
    }
}
