package com.market.univpe.feature.auth.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.exceptions.AuthException
import com.market.univpe.feature.auth.domain.usecases.LogoutUseCase
import com.market.univpe.feature.auth.domain.usecases.SignInWithGoogleUseCase
import com.market.univpe.feature.user.domain.usecases.AccountStatusResult
import com.market.univpe.feature.user.domain.usecases.CheckProfileCompletionUseCase
import com.market.univpe.feature.user.domain.usecases.CheckUserIsAdminUseCase
import com.market.univpe.feature.user.domain.usecases.ValidateUserAccountStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val checkProfileCompletionUseCase: CheckProfileCompletionUseCase,
    private val checkUserIsAdminUseCase: CheckUserIsAdminUseCase,
    private val validateUserAccountStatusUseCase: ValidateUserAccountStatusUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(WelcomeState())
    val state = _state.asStateFlow()

    fun onGoogleSignInClick(idToken: String) {
        viewModelScope.launch {
            _state.update { it.copy(status = WelcomeStatus.Loading) }

            signInWithGoogleUseCase(idToken)
                .onSuccess { session ->
                    val accountStatusResult = validateUserAccountStatusUseCase(session.uid)
                    if (accountStatusResult is AccountStatusResult.Blocked) {
                        logoutUseCase()
                        _state.update { it.copy(status = WelcomeStatus.Error(accountStatusResult.message)) }
                        return@launch
                    }

                    val isComplete = checkProfileCompletionUseCase().getOrDefault(false)
                    val isAdmin = checkUserIsAdminUseCase().getOrDefault(false)
                    _state.update { it.copy(status = WelcomeStatus.Success(isComplete, isAdmin)) }
                }
                .onFailure { e ->
                    _state.update { it.copy(status = WelcomeStatus.Error(e.message ?: "Error al iniciar sesión")) }
                }
        }
    }

    fun onGoogleSignInError(exception: Throwable) {
        val newStatus = if (exception is AuthException.UserCancelled) {
            WelcomeStatus.Idle
        } else {
            WelcomeStatus.Error(exception.message ?: "Error al obtener credenciales")
        }
        _state.update { it.copy(status = newStatus) }
    }

    fun onDialogDismiss() {
        _state.update { it.copy(status = WelcomeStatus.Idle) }
    }
}
