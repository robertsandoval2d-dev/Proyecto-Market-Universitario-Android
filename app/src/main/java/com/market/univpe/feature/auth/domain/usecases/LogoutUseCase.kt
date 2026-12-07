package com.market.univpe.feature.auth.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.notifications.domain.usecases.UnregisterFcmTokenUseCase
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val unregisterFcmTokenUseCase: UnregisterFcmTokenUseCase
) {
    /** Cierra sesión y desvincula el dispositivo de las notificaciones de esta cuenta. */
    suspend operator fun invoke() {
        unregisterFcmTokenUseCase(signOut = authRepository::logout)
    }
}
