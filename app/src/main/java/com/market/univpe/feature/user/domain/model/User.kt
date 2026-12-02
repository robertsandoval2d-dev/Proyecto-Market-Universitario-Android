package com.market.univpe.feature.user.domain.model

data class User (
    val id: String,
    val name: String = "",
    val email: String,
    val phone: String = "",
    val preferences: List<String> = emptyList(),
    val hasBusiness: Boolean = false,
    val businessId: String? = null,
    val photoUrl: String? = null,
    val birthday: Long? = null,
    val facultyId: String? = null,
    val gender: String? = null,
    val primaryIntent: String? = null,
    val isProfileComplete: Boolean = false,
    val isAdmin: Boolean = false,
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val suspendedUntil: Long? = null,
    val suspensionReason: String = "",
    val recentSearches: List<String> = emptyList(),
    val affinityScores: Map<String, Int> = emptyMap()
)
