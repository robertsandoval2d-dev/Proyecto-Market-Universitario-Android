package com.market.univpe.feature.notifications.data.datasources

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Tokens FCM en `users/{uid}/fcmTokens/{token}`.
 *
 * Se usa el propio token como ID del documento: guardar el mismo token dos veces
 * sobrescribe en vez de duplicar, y un usuario con varios celulares tiene un
 * documento por dispositivo.
 */
class FcmTokenRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun saveToken(userId: String, token: String) {
        tokenDocument(userId, token)
            .set(
                mapOf(
                    FIELD_TOKEN to token,
                    FIELD_PLATFORM to PLATFORM_ANDROID,
                    FIELD_UPDATED_AT to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
    }

    suspend fun deleteToken(userId: String, token: String) {
        tokenDocument(userId, token).delete().await()
    }

    private fun tokenDocument(userId: String, token: String) =
        firestore.collection(USERS)
            .document(userId)
            .collection(FCM_TOKENS)
            .document(token)

    companion object {
        private const val USERS = "users"
        private const val FCM_TOKENS = "fcmTokens"
        private const val FIELD_TOKEN = "token"
        private const val FIELD_PLATFORM = "platform"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val PLATFORM_ANDROID = "android"
    }
}
