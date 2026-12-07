package com.market.univpe.feature.notifications.domain.usecases

import com.market.univpe.feature.notifications.domain.repositories.NotificationTokenRepository
import javax.inject.Inject

/** Guarda un token FCM recién generado (FCM avisa con onNewToken). */
class SaveFcmTokenUseCase @Inject constructor(
    private val repository: NotificationTokenRepository
) {
    suspend operator fun invoke(token: String): Result<Unit> = repository.saveToken(token)
}
