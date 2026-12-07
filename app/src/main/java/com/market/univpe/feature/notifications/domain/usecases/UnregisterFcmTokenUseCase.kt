package com.market.univpe.feature.notifications.domain.usecases

import com.market.univpe.feature.notifications.domain.repositories.NotificationTokenRepository
import javax.inject.Inject

/**
 * Desvincula este dispositivo de la cuenta al cerrar sesión, para que no siga
 * recibiendo las notificaciones del usuario anterior.
 *
 * El orden es importante, por eso recibe el cierre de sesión como parámetro:
 * 1. Borrar el token de la cuenta en Firestore (requiere sesión activa).
 * 2. Cerrar sesión.
 * 3. Invalidar el token en FCM (respaldo si el paso 1 falló; el token nuevo
 *    que genera FCM ya no se asocia a la cuenta saliente porque no hay sesión).
 *
 * Los fallos de notificaciones nunca impiden cerrar sesión.
 */
class UnregisterFcmTokenUseCase @Inject constructor(
    private val notificationRepository: NotificationTokenRepository
) {
    suspend operator fun invoke(signOut: () -> Unit) {
        notificationRepository.removeTokenFromCurrentUser()
        signOut()
        notificationRepository.invalidateDeviceToken()
    }
}
