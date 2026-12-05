package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.orders.domain.meetup.UnmsmCampusPoints
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetSafeMeetingPointsUseCase @Inject constructor() {

    operator fun invoke(): List<String> {
        return UnmsmCampusPoints.RECOMMENDED_POINTS.map { it.shortName }
    }
}
