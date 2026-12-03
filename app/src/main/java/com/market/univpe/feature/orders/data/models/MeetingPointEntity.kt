package com.market.univpe.feature.orders.data.models

import com.google.firebase.firestore.PropertyName
import com.market.univpe.feature.orders.domain.models.MeetingPoint

data class MeetingPointEntity(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val referenceName: String = "",
    val addressDetail: String = "",
    @get:PropertyName("isWithinCampus") @set:PropertyName("isWithinCampus") @field:PropertyName("isWithinCampus")
    var isWithinCampus: Boolean = true
)

fun MeetingPoint.toEntity() = MeetingPointEntity(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

fun MeetingPointEntity.toDomain() = MeetingPoint(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)