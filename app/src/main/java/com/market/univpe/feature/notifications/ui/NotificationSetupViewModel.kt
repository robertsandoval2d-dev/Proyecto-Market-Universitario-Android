package com.market.univpe.feature.notifications.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.notifications.domain.usecases.RegisterFcmTokenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Registra el token FCM del dispositivo al entrar a la app con sesión iniciada.
 * Vive mientras exista MainScreen, así que se ejecuta una vez por entrada (no por recomposición).
 */
@HiltViewModel
class NotificationSetupViewModel @Inject constructor(
    private val registerFcmTokenUseCase: RegisterFcmTokenUseCase
) : ViewModel() {

    init {
        viewModelScope.launch {
            registerFcmTokenUseCase()
                .onFailure { Log.w(TAG, "No se pudo registrar el token FCM", it) }
        }
    }

    private companion object {
        const val TAG = "NotificationSetup"
    }
}
