package com.market.univpe.feature.chatbot.data.repositories

import android.util.Log
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.datasources.ChatbotProxyRemoteDataSource
import com.market.univpe.feature.chatbot.data.mappers.buildProxyRequest
import com.market.univpe.feature.chatbot.data.mappers.toBotReply
import com.market.univpe.feature.chatbot.data.remote.ChatbotProxyConfig
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class ChatbotRepositoryImpl @Inject constructor(
    private val remoteDataSource: ChatbotProxyRemoteDataSource
) : ChatbotRepository {

    override fun isAvailable(): Boolean = ChatbotProxyConfig.isConfigured()

    override suspend fun sendMessage(
        history: List<ChatTurn>,
        userText: String,
        draft: ProductDraft?
    ): Result<BotReply> {
        if (!isAvailable()) {
            return Result.failure(ChatbotException(ChatbotError.NotConfigured))
        }

        val request = buildProxyRequest(
            clientRequestId = UUID.randomUUID().toString(),
            history = history,
            userText = userText,
            draft = draft
        )

        return try {
            val response = remoteDataSource.send(request)
            // Una sola conversión: la respuesta ya llega estructurada desde el proxy.
            val reply = response.toBotReply()
                ?: throw ChatbotException(ChatbotError.BadResponse)
            Log.d(TAG, "Chatbot reply intent=${reply.intent}")
            Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ChatbotException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error: ${e.javaClass.simpleName}")
            Result.failure(ChatbotException(ChatbotError.Unknown, e))
        }
    }

    private companion object {
        const val TAG = "ChatbotRepositoryImpl"
    }
}
