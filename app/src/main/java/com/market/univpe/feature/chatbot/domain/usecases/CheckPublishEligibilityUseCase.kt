package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.usecases.GetMyBusinessUseCase
import com.market.univpe.feature.chatbot.domain.models.PublishEligibility
import javax.inject.Inject

class CheckPublishEligibilityUseCase @Inject constructor(
    private val getMyBusinessUseCase: GetMyBusinessUseCase
) {
    suspend operator fun invoke(): PublishEligibility {
        val result = getMyBusinessUseCase()
        return result.fold(
            onSuccess = { business ->
                when {
                    business == null -> PublishEligibility.NoBusiness
                    !business.isActive -> PublishEligibility.BusinessSuspended
                    else -> PublishEligibility.Eligible(
                        businessId = business.id,
                        businessName = business.name
                    )
                }
            },
            onFailure = { throwable ->
                PublishEligibility.Failure(
                    message = throwable.message ?: "No se pudo verificar el estado de tu negocio."
                )
            }
        )
    }
}
