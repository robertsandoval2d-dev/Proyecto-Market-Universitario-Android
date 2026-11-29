package com.market.univpe.feature.reports.ui.user_reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.reports.domain.usecases.GetReportsByStudentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserReportsViewModel @Inject constructor(
    private val getReportsByStudentUseCase: GetReportsByStudentUseCase,
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(UserReportsState())
    val state = _state.asStateFlow()

    init {
        loadUserReports()
    }

    private fun loadUserReports() {
        val userId = authRepository.getCurrentUserId()
        if (userId.isNullOrBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Usuario no autenticado") }
            return
        }

        viewModelScope.launch {
            getReportsByStudentUseCase(userId)
                .catch { e ->
                    _state.update { it.copy(isLoading = false, errorMessage = e.message ?: "Error al cargar reportes") }
                }
                .collect { reports ->
                    val items = reports.map { report ->
                        val order = if (report.orderId.isNotBlank()) {
                            orderRepository.getOrderRemote(report.orderId).getOrNull()
                        } else null
                        UserReportItem(report = report, order = order)
                    }
                    _state.update {
                        it.copy(
                            reportItems = items,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }
}
