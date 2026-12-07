package com.market.univpe.feature.notifications.domain.usecases

import com.market.univpe.feature.notifications.domain.repositories.NotificationTokenRepository
import javax.inject.Inject

/**
 * Registra el token FCM de este dispositivo para el usuario actual.
 * Se ejecuta al entrar a la pantalla principal con sesión iniciada.
 */
class RegisterFcmTokenUseCase @Inject constructor(
    private val repository: NotificationTokenRepository
) {
    suspend operator fun invoke(): Result<Unit> = repository.registerCurrentDeviceToken()
}
