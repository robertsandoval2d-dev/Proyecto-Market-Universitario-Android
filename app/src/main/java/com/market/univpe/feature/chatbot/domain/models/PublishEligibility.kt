package com.market.univpe.feature.chatbot.domain.models

sealed interface PublishEligibility {
    data class Eligible(
        val businessId: String,
        val businessName: String
    ) : PublishEligibility

    data object NoBusiness : PublishEligibility

    data object BusinessSuspended : PublishEligibility

    data class Failure(
        val message: String
    ) : PublishEligibility
}
