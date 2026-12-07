package com.market.univpe.feature.notifications.data.repositories

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.market.univpe.feature.notifications.data.datasources.FcmTokenRemoteDataSource
import com.market.univpe.feature.notifications.domain.repositories.NotificationTokenRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

class NotificationTokenRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val firebaseMessaging: FirebaseMessaging,
    private val remoteDataSource: FcmTokenRemoteDataSource
) : NotificationTokenRepository {

    override suspend fun registerCurrentDeviceToken(): Result<Unit> = runCatchingRemote {
        val token = firebaseMessaging.token.await()
        saveForCurrentUser(token)
    }

    override suspend fun saveToken(token: String): Result<Unit> = runCatchingRemote {
        saveForCurrentUser(token)
    }

    override suspend fun removeTokenFromCurrentUser(): Result<Unit> = runCatchingRemote {
        val userId = firebaseAuth.currentUser?.uid ?: return@runCatchingRemote
        // Límite de tiempo: sin internet, await() esperaría hasta reconectar y colgaría el logout.
        // Si no se alcanza a borrar, invalidateDeviceToken() deja el token inservible igual.
        withTimeoutOrNull(NETWORK_TIMEOUT_MS.milliseconds) {
            val token = firebaseMessaging.token.await()
            remoteDataSource.deleteToken(userId, token)
        }
    }

    override suspend fun invalidateDeviceToken(): Result<Unit> = runCatchingRemote {
        // Las notificaciones de la cuenta saliente no deben quedar en la bandeja:
        // si otra persona inicia sesión y las toca, abrirían chats ajenos.
        NotificationManagerCompat.from(context).cancelAll()
        withTimeoutOrNull(NETWORK_TIMEOUT_MS.milliseconds) {
            firebaseMessaging.deleteToken().await()
        }
    }

    /**
     * Sin sesión no se guarda nada: el token se registrará en el próximo inicio
     * de sesión (RegisterFcmTokenUseCase vuelve a pedirlo al entrar a la app).
     */
    private suspend fun saveForCurrentUser(token: String) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        remoteDataSource.saveToken(userId, token)
    }

    private inline fun <T> runCatchingRemote(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private companion object {
        const val NETWORK_TIMEOUT_MS = 3_000L
    }
}
