package com.market.univpe.feature.chatbot.data.datasources

import com.google.gson.Gson
import com.market.univpe.feature.chatbot.data.mappers.classifyHttpError
import com.market.univpe.feature.chatbot.data.mappers.mapTransportError
import com.market.univpe.feature.chatbot.data.mappers.parseErrorEnvelope
import com.market.univpe.feature.chatbot.data.remote.ChatbotProxyApiService
import com.market.univpe.feature.chatbot.data.remote.ChatbotTokenProvider
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyRequestDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyResponseDto
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Llama al proxy de Cloud Run adjuntando en CADA petición el ID token de Firebase Auth
 * (`Authorization: Bearer`) y el token de App Check (`X-Firebase-AppCheck`).
 * Si el backend responde 401/403 de autenticación, reintenta UNA vez con tokens renovados.
 * Toda la lógica de modelo (prompt, selección de modelo, reintentos y respaldo) es responsabilidad del proxy.
 */
@Singleton
class ChatbotProxyRemoteDataSource @Inject constructor(
    private val apiService: ChatbotProxyApiService,
    private val tokenProvider: ChatbotTokenProvider,
    private val gson: Gson
) {
    private class Tokens(val idToken: String, val appCheckToken: String)

    suspend fun send(request: ChatbotProxyRequestDto): ChatbotProxyResponseDto {
        var forceRefresh = false
        while (true) {
            val tokens = loadTokens(forceRefresh)
            val response = execute(tokens, request)

            if (response.isSuccessful) {
                return response.body() ?: throw ChatbotException(ChatbotError.BadResponse)
            }

            val error = toDomainError(response)
            val isAuthError = error is ChatbotError.SessionExpired || error is ChatbotError.AppCheckFailed
            if (isAuthError && !forceRefresh) {
                forceRefresh = true
                continue
            }
            throw ChatbotException(error)
        }
    }

    private suspend fun loadTokens(forceRefresh: Boolean): Tokens = coroutineScope {
        val idToken = async { tokenProvider.getIdToken(forceRefresh) }
        val appCheck = async { tokenProvider.getAppCheckToken(forceRefresh) }
        Tokens(idToken = idToken.await(), appCheckToken = appCheck.await())
    }

    private suspend fun execute(
        tokens: Tokens,
        request: ChatbotProxyRequestDto
    ): Response<ChatbotProxyResponseDto> {
        return try {
            apiService.sendMessage(
                authorization = "Bearer ${tokens.idToken}",
                appCheckToken = tokens.appCheckToken,
                request = request
            )
        } catch (e: Exception) {
            // Si la corrutina fue cancelada, se propaga la cancelación y no un error "fantasma".
            coroutineContext.ensureActive()
            throw mapTransportError(e)
        }
    }

    private suspend fun toDomainError(response: Response<ChatbotProxyResponseDto>): ChatbotError {
        // La lectura del cuerpo es bloqueante: fuera del hilo principal.
        val rawBody = withContext(Dispatchers.IO) {
            runCatching { response.errorBody()?.string() }.getOrNull()
        }
        val detail = parseErrorEnvelope(gson, rawBody)
        return classifyHttpError(
            httpCode = response.code(),
            serverCode = detail?.code,
            retryAfterHeader = response.headers()["Retry-After"],
            retryAfterBodySeconds = detail?.retryAfterSeconds
        )
    }
}
