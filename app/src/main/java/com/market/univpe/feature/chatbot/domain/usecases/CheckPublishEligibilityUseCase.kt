package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.usecases.GetMyBusinessUseCase
import com.market.univpe.feature.chatbot.domain.models.PublishEligibility
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

class CheckPublishEligibilityUseCase @Inject constructor(
    private val getMyBusinessUseCase: GetMyBusinessUseCase
) {
    suspend operator fun invoke(): PublishEligibility {
        val result = getMyBusinessUseCase()
        // Capas inferiores pueden convertir una cancelación en Result.failure: se restaura aquí.
        coroutineContext.ensureActive()
        return result.fold(
            onSuccess = { business ->
                when {
                    business == null -> PublishEligibility.NoBusiness
                    !business.isActive -> PublishEligibility.BusinessSuspended
                    else -> PublishEligibility.Eligible
                }
            },
            onFailure = { PublishEligibility.Failure }
        )
    }
}
