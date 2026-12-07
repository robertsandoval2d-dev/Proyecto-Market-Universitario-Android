package com.market.univpe.feature.chatbot.data.datasources

import com.google.firebase.auth.FirebaseAuth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Borra la conversación (mensajes, borrador, PIN en memoria) del usuario saliente cada vez que
 * cambia la sesión de Firebase, sin importar desde dónde se cierre (perfil, token revocado, etc.).
 * Se inicia una vez desde `MarketUniversitarioApp`.
 */
@Singleton
class ChatbotAuthSessionCleaner @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val sessionStore: ChatbotSessionStore
) {
    private var started = false
    private var lastUid: String? = null

    fun start() {
        synchronized(this) {
            if (started) return
            started = true
        }
        lastUid = firebaseAuth.currentUser?.uid
        firebaseAuth.addAuthStateListener { auth ->
            val currentUid = auth.currentUser?.uid
            val previousUid = lastUid
            lastUid = currentUid
            if (previousUid != null && previousUid != currentUid) {
                sessionStore.clear(previousUid)
            }
        }
    }
}
