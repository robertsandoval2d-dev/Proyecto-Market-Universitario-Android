package com.market.univpe.feature.reports.ui.user_reports

import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.reports.domain.models.Report

data class UserReportItem(
    val report: Report,
    val order: Order? = null
)

data class UserReportsState(
    val reportItems: List<UserReportItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)
