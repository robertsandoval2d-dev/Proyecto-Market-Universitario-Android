package com.market.univpe.feature.chatbot.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.tasks.await

/** Proveedor de los dos tokens que exige el proxy. Lanza [ChatbotException] tipadas. */
interface ChatbotTokenProvider {
    suspend fun getIdToken(forceRefresh: Boolean): String
    suspend fun getAppCheckToken(forceRefresh: Boolean): String
}

@Singleton
class FirebaseChatbotTokenProvider @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : ChatbotTokenProvider {

    override suspend fun getIdToken(forceRefresh: Boolean): String {
        val user = firebaseAuth.currentUser
            ?: throw ChatbotException(ChatbotError.SessionExpired)
        try {
            val token = user.getIdToken(forceRefresh).await().token
            if (token.isNullOrBlank()) throw ChatbotException(ChatbotError.SessionExpired)
            return token
        } catch (e: CancellationException) {
            throw e
        } catch (e: ChatbotException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            throw ChatbotException(ChatbotError.Offline, e)
        } catch (e: FirebaseAuthException) {
            // Usuario deshabilitado, token revocado, credenciales caducadas...
            throw ChatbotException(ChatbotError.SessionExpired, e)
        } catch (e: Exception) {
            throw ChatbotException(ChatbotError.Unknown, e)
        }
    }

    override suspend fun getAppCheckToken(forceRefresh: Boolean): String {
        try {
            val token = FirebaseAppCheck.getInstance().getToken(forceRefresh).await().token
            if (token.isBlank()) throw ChatbotException(ChatbotError.AppCheckFailed)
            return token
        } catch (e: CancellationException) {
            throw e
        } catch (e: ChatbotException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            throw ChatbotException(ChatbotError.Offline, e)
        } catch (e: Exception) {
            throw ChatbotException(ChatbotError.AppCheckFailed, e)
        }
    }
}
