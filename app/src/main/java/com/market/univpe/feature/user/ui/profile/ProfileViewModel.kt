package com.market.univpe.feature.user.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.usecases.LogoutUseCase
import com.market.univpe.feature.catalog.domain.usecases.ObserveFacultiesUseCase
import com.market.univpe.feature.user.domain.usecases.ObserveUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val observeFacultiesUseCase: ObserveFacultiesUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state = _state.asStateFlow()

    init {
        loadProfile()
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.LoadProfile -> loadProfile()
            is ProfileEvent.Logout -> logout()
        }
    }

    private fun loadProfile() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            var emitted = false
            val facultiesFlow = observeFacultiesUseCase().catch { emit(emptyList()) }
            observeUserProfileUseCase()
                .combine(facultiesFlow) { user, faculties ->
                    user to faculties.firstOrNull { it.id == user?.facultyId }?.name
                }
                .collect { (user, facultyName) ->
                    emitted = true
                    _state.update { it.copy(user = user, facultyName = facultyName, isLoading = false) }
                }
            // Si el flujo está vacío (emptyFlow), significa que el usuario no está autenticado
            if (!emitted) {
                _state.update { it.copy(error = "Usuario no autenticado", isLoading = false) }
            }
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutUseCase()
        }
    }
}
