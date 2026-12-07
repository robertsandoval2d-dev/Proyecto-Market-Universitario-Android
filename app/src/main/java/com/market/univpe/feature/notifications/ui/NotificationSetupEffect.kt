package com.market.univpe.feature.notifications.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Prepara las notificaciones al entrar a la app:
 * 1. Registra el token FCM (vía [NotificationSetupViewModel]).
 * 2. En Android 13+ pide el permiso POST_NOTIFICATIONS si aún no se concedió.
 *
 * Si el usuario lo rechaza, Android no vuelve a mostrar el diálogo tras varios rechazos;
 * podrá activarlo desde Ajustes. La app sigue funcionando sin notificaciones.
 */
@Composable
fun NotificationSetupEffect() {
    // Crear el ViewModel basta: en su init registra el token (una vez por entrada a MainScreen)
    hiltViewModel<NotificationSetupViewModel>()

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    // rememberSaveable: no volver a preguntar al rotar o recomponer
    var alreadyAsked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* concedido o no: NotificationPresenter lo revisa antes de notificar */ }

    LaunchedEffect(Unit) {
        if (!alreadyAsked && !NotificationPresenter.canPostNotifications(context)) {
            alreadyAsked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
