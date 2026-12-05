package com.market.univpe.feature.chatbot.data.repositories

import android.util.Log
import com.google.gson.Gson
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.datasources.GroqCallResult
import com.market.univpe.feature.chatbot.data.datasources.GroqRemoteDataSource
import com.market.univpe.feature.chatbot.data.mappers.toDomain
import com.market.univpe.feature.chatbot.data.mappers.toWireMap
import com.market.univpe.feature.chatbot.data.remote.GroqConfig
import com.market.univpe.feature.chatbot.data.remote.GroqPrompts
import com.market.univpe.feature.chatbot.data.remote.dto.BotActionDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqMessageDto
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatbotRepositoryImpl @Inject constructor(
    private val remoteDataSource: GroqRemoteDataSource,
    private val gson: Gson
) : ChatbotRepository {

    override fun isAvailable(): Boolean = GroqConfig.apiKey().isNotBlank()

    override suspend fun sendMessage(
        history: List<ChatTurn>,
        userText: String,
        draft: ProductDraft?
    ): Result<BotReply> {
        if (!isAvailable()) {
            return Result.failure(ChatbotException(ChatbotError.NotConfigured))
        }

        val messages = buildMessages(history = history, userText = userText, draft = draft)

        return try {
            val callResult = executeWithModelFallback(messages)
            val reply = parseReply(callResult)
            Log.d(
                TAG,
                "Chatbot reply intent=${reply.intent} tokens=${reply.totalTokens ?: -1}"
            )
            Result.success(reply)
        } catch (e: ChatbotException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error in ChatbotRepositoryImpl: ${e.javaClass.simpleName}")
            Result.failure(ChatbotException(ChatbotError.Unknown, e))
        }
    }

    private suspend fun executeWithModelFallback(
        messages: List<GroqMessageDto>
    ): GroqCallResult {
        return try {
            requestWithEmptyContentRetry(
                model = GroqConfig.MODEL,
                messages = messages
            )
        } catch (e: ChatbotException) {
            val err = e.error
            val canFallback = GroqConfig.FALLBACK_ENABLED &&
                GroqConfig.FALLBACK_MODEL.isNotBlank() &&
                GroqConfig.FALLBACK_MODEL != GroqConfig.MODEL &&
                err is ChatbotError.RateLimited &&
                err.isDaily

            if (canFallback) {
                Log.w(TAG, "Daily limit reached on primary model; falling back to ${GroqConfig.FALLBACK_MODEL}")
                requestWithEmptyContentRetry(
                    model = GroqConfig.FALLBACK_MODEL,
                    messages = messages
                )
            } else {
                throw e
            }
        }
    }

    private suspend fun requestWithEmptyContentRetry(
        model: String,
        messages: List<GroqMessageDto>
    ): GroqCallResult {
        val first = remoteDataSource.requestCompletion(
            model = model,
            messages = messages,
            maxCompletionTokens = GroqConfig.MAX_COMPLETION_TOKENS
        )
        if (first.content.isNotBlank()) {
            val canParse = runCatching { parseReply(first) }.isSuccess
            if (canParse) {
                return first
            }
            if (first.finishReason.equals("length", ignoreCase = true)) {
                Log.w(TAG, "Parsing failed with finish_reason=length; retrying once with expanded token budget")
                val second = remoteDataSource.requestCompletion(
                    model = model,
                    messages = messages,
                    maxCompletionTokens = GroqConfig.RETRY_MAX_COMPLETION_TOKENS
                )
                return second
            }
            return first
        }

        // Si el modelo de razonamiento consumió max_completion_tokens sin emitir contenido,
        // se realiza un único reintento ampliando el presupuesto de salida.
        if (first.finishReason.equals("length", ignoreCase = true)) {
            Log.w(TAG, "Empty content with finish_reason=length; retrying once with expanded token budget")
            val second = remoteDataSource.requestCompletion(
                model = model,
                messages = messages,
                maxCompletionTokens = GroqConfig.RETRY_MAX_COMPLETION_TOKENS
            )
            return second
        }

        throw ChatbotException(ChatbotError.BadResponse)
    }

    private fun buildMessages(
        history: List<ChatTurn>,
        userText: String,
        draft: ProductDraft?
    ): List<GroqMessageDto> {
        val result = ArrayList<GroqMessageDto>(history.size + 2)
        result.add(
            GroqMessageDto(
                role = "system",
                content = GroqPrompts.SYSTEM_PROMPT.trim()
            )
        )

        history.forEach { turn ->
            result.add(
                GroqMessageDto(
                    role = when (turn.role) {
                        ChatRole.USER -> "user"
                        ChatRole.ASSISTANT -> "assistant"
                    },
                    content = turn.text
                )
            )
        }

        val finalUserContent = buildUserPayload(userText = userText, draft = draft)
        result.add(
            GroqMessageDto(
                role = "user",
                content = finalUserContent
            )
        )
        return result
    }

    private fun buildUserPayload(userText: String, draft: ProductDraft?): String {
        val cleanText = userText.trim()
        if (draft == null || draft.isEmpty()) return cleanText
        val compactDraftJson = gson.toJson(draft.toWireMap())
        return "$cleanText\nBORRADOR:$compactDraftJson"
    }

    private fun parseReply(callResult: GroqCallResult): BotReply {
        val raw = callResult.content.trim()
        if (raw.isEmpty()) {
            throw ChatbotException(ChatbotError.BadResponse)
        }

        val extractedJson = extractJsonObject(raw)
        if (extractedJson != null) {
            val parsedDto = runCatching {
                gson.fromJson(extractedJson, BotActionDto::class.java)
            }.getOrNull()

            if (parsedDto != null) {
                val mapped = parsedDto.toDomain(callResult.response)
                if (mapped.text.isNotEmpty() || mapped.draftPatch != null || mapped.query != null) {
                    return mapped
                }
            }
        }

        // Fallback tolerante: si no es JSON válido pero hay texto plano no vacío, tratar como CHAT
        val plainText = stripCodeFences(raw).trim()
        if (plainText.isNotEmpty() && !plainText.startsWith("{")) {
            return BotReply(
                intent = BotIntent.CHAT,
                text = plainText,
                query = null,
                draftPatch = null,
                totalTokens = callResult.response.usage?.totalTokens
            )
        }

        throw ChatbotException(ChatbotError.BadResponse)
    }

    private fun extractJsonObject(raw: String): String? {
        val unfenced = stripCodeFences(raw).trim()
        val start = unfenced.indexOf('{')
        val end = unfenced.lastIndexOf('}')
        if (start == -1 || end == -1 || end <= start) return null
        return unfenced.substring(start, end + 1)
    }

    private fun stripCodeFences(text: String): String {
        return text
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    companion object {
        private const val TAG = "ChatbotRepositoryImpl"
    }
}
