package com.market.univpe.feature.chatbot.data.datasources

import android.util.Log
import com.google.gson.Gson
import com.market.univpe.feature.chatbot.data.remote.GroqApiService
import com.market.univpe.feature.chatbot.data.remote.GroqConfig
import com.market.univpe.feature.chatbot.data.remote.GroqPrompts
import com.market.univpe.feature.chatbot.data.remote.dto.GroqChatRequestDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqChatResponseDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqErrorEnvelopeDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqMessageDto
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.delay
import okhttp3.Headers
import retrofit2.Response
import kotlin.math.ceil

data class GroqCallResult(
    val response: GroqChatResponseDto,
    val content: String,
    val finishReason: String?,
    val remainingRequests: Int?,
    val remainingTokens: Int?
)

@Singleton
class GroqRemoteDataSource @Inject constructor(
    private val apiService: GroqApiService,
    private val gson: Gson
) {
    @Volatile
    private var activeStructuredMode: GroqConfig.StructuredMode = GroqConfig.DEFAULT_STRUCTURED_MODE

    suspend fun requestCompletion(
        model: String,
        messages: List<GroqMessageDto>,
        maxCompletionTokens: Int = GroqConfig.MAX_COMPLETION_TOKENS
    ): GroqCallResult {
        var modeForAttempt = activeStructuredMode
        var degradedSchemaRetried = false
        var shortRateLimitRetried = false
        var serverErrorRetried = false

        while (true) {
            val request = GroqChatRequestDto(
                model = model,
                messages = messages,
                temperature = GroqConfig.TEMPERATURE,
                maxCompletionTokens = maxCompletionTokens,
                reasoningEffort = GroqConfig.REASONING_EFFORT,
                includeReasoning = GroqConfig.INCLUDE_REASONING,
                responseFormat = GroqPrompts.responseFormatFor(modeForAttempt)
            )

            val httpResponse = executeNetworkCall(request)

            if (httpResponse.isSuccessful) {
                val body = httpResponse.body()
                    ?: throw ChatbotException(ChatbotError.BadResponse)

                val firstChoice = body.choices?.firstOrNull()
                val content = firstChoice?.message?.content.orEmpty()
                val finishReason = firstChoice?.finishReason
                val headers = httpResponse.headers()

                return GroqCallResult(
                    response = body,
                    content = content,
                    finishReason = finishReason,
                    remainingRequests = headers.intHeader("x-ratelimit-remaining-requests"),
                    remainingTokens = headers.intHeader("x-ratelimit-remaining-tokens")
                )
            }

            val code = httpResponse.code()
            val errorBodyRaw = runCatching { httpResponse.errorBody()?.string() }.getOrNull()
            val errorDetail = parseErrorDetail(errorBodyRaw)
            val combinedMsg = listOfNotNull(
                errorDetail?.message,
                errorDetail?.code,
                errorDetail?.type,
                errorBodyRaw
            ).joinToString(" ").lowercase()

            when (code) {
                400 -> {
                    val isSchemaIssue = combinedMsg.contains("response_format") ||
                        combinedMsg.contains("json_schema") ||
                        combinedMsg.contains("schema")
                    if (isSchemaIssue && !degradedSchemaRetried) {
                        val nextMode = degradeStructuredMode(modeForAttempt)
                        if (nextMode != null) {
                            degradedSchemaRetried = true
                            modeForAttempt = nextMode
                            activeStructuredMode = nextMode
                            Log.w(TAG, "Degrading Groq structured mode to $nextMode after HTTP 400")
                            continue
                        }
                    }
                    Log.w(TAG, "Groq HTTP 400 (${errorDetail?.code ?: "bad_request"})")
                    throw ChatbotException(ChatbotError.BadResponse)
                }

                401, 403 -> {
                    Log.e(TAG, "Groq auth error HTTP $code")
                    throw ChatbotException(ChatbotError.Unauthorized)
                }

                404 -> {
                    Log.e(TAG, "Groq model unavailable HTTP 404")
                    throw ChatbotException(ChatbotError.ModelUnavailable)
                }

                413 -> {
                    Log.w(TAG, "Groq payload too large HTTP 413")
                    throw ChatbotException(ChatbotError.RequestTooLarge)
                }

                429 -> {
                    val headers = httpResponse.headers()
                    val retryAfter = parseRetryAfterSeconds(headers)
                    val remainingRequests = headers.intHeader("x-ratelimit-remaining-requests")
                    val isDaily = retryAfter > 60 ||
                        remainingRequests == 0 ||
                        combinedMsg.contains("tokens per day") ||
                        combinedMsg.contains("requests per day") ||
                        combinedMsg.contains("tpd") ||
                        combinedMsg.contains("rpd")

                    if (!isDaily && retryAfter <= 2 && !shortRateLimitRetried) {
                        shortRateLimitRetried = true
                        delay(retryAfter.coerceAtLeast(1) * 1_000L)
                        continue
                    }

                    Log.w(TAG, "Groq HTTP 429 retryAfter=${retryAfter}s isDaily=$isDaily")
                    throw ChatbotException(
                        ChatbotError.RateLimited(
                            retryAfterSeconds = retryAfter,
                            isDaily = isDaily
                        )
                    )
                }

                in 500..599 -> {
                    if (!serverErrorRetried) {
                        serverErrorRetried = true
                        val jitter = Random.nextLong(0L, 500L)
                        delay(1_500L + jitter)
                        continue
                    }
                    Log.w(TAG, "Groq server error HTTP $code")
                    throw ChatbotException(ChatbotError.Overloaded)
                }

                else -> {
                    if (combinedMsg.contains("model_not_found") || combinedMsg.contains("decommissioned")) {
                        throw ChatbotException(ChatbotError.ModelUnavailable)
                    }
                    Log.w(TAG, "Groq unexpected HTTP $code")
                    throw ChatbotException(ChatbotError.Unknown)
                }
            }
        }
    }

    private suspend fun executeNetworkCall(request: GroqChatRequestDto): Response<GroqChatResponseDto> {
        return try {
            apiService.createChatCompletion(request)
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Groq timeout")
            throw ChatbotException(ChatbotError.Timeout, e)
        } catch (e: UnknownHostException) {
            throw ChatbotException(ChatbotError.Offline, e)
        } catch (e: ConnectException) {
            throw ChatbotException(ChatbotError.Offline, e)
        } catch (e: IOException) {
            throw ChatbotException(ChatbotError.Offline, e)
        } catch (e: Exception) {
            Log.e(TAG, "Groq unexpected client failure: ${e.javaClass.simpleName}")
            throw ChatbotException(ChatbotError.Unknown, e)
        }
    }

    private fun parseErrorDetail(raw: String?) =
        if (raw.isNullOrBlank()) {
            null
        } else {
            runCatching { gson.fromJson(raw, GroqErrorEnvelopeDto::class.java)?.error }.getOrNull()
        }

    private fun parseRetryAfterSeconds(headers: Headers): Int {
        val raw = headers["retry-after"]?.trim() ?: return DEFAULT_RETRY_AFTER_SECONDS
        raw.toIntOrNull()?.let { return it.coerceAtLeast(1) }
        raw.toDoubleOrNull()?.let { return ceil(it).toInt().coerceAtLeast(1) }
        return DEFAULT_RETRY_AFTER_SECONDS
    }

    private fun Headers.intHeader(name: String): Int? =
        this[name]?.trim()?.toIntOrNull()

    private fun degradeStructuredMode(current: GroqConfig.StructuredMode): GroqConfig.StructuredMode? {
        return when (current) {
            GroqConfig.StructuredMode.JSON_SCHEMA_STRICT -> GroqConfig.StructuredMode.JSON_SCHEMA_BEST_EFFORT
            GroqConfig.StructuredMode.JSON_SCHEMA_BEST_EFFORT -> GroqConfig.StructuredMode.JSON_OBJECT
            GroqConfig.StructuredMode.JSON_OBJECT -> null
        }
    }

    companion object {
        private const val TAG = "GroqRemoteDataSource"
        private const val DEFAULT_RETRY_AFTER_SECONDS = 20
    }
}
