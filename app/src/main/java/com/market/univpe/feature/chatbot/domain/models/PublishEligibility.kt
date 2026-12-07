package com.market.univpe.feature.chatbot.domain.models

sealed interface PublishEligibility {
    data object Eligible : PublishEligibility
    data object NoBusiness : PublishEligibility
    data object BusinessSuspended : PublishEligibility
    data object Failure : PublishEligibility
}
