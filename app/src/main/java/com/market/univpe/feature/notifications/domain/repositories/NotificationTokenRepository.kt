package com.market.univpe.feature.notifications.domain.repositories

interface NotificationTokenRepository {

    /** Obtiene el token FCM actual del dispositivo y lo guarda para el usuario logueado. */
    suspend fun registerCurrentDeviceToken(): Result<Unit>

    /** Guarda un token concreto (lo usa el servicio cuando FCM genera uno nuevo). */
    suspend fun saveToken(token: String): Result<Unit>

    /**
     * Quita el token de este dispositivo de la cuenta actual en Firestore.
     * Debe llamarse ANTES de cerrar sesión (la regla exige estar autenticado).
     */
    suspend fun removeTokenFromCurrentUser(): Result<Unit>

    /**
     * Invalida el token del dispositivo en FCM y limpia la bandeja de notificaciones
     * de la app. Debe llamarse DESPUÉS de cerrar sesión:
     * FCM genera uno nuevo (onNewToken) y, sin sesión, no se asocia a la cuenta saliente.
     */
    suspend fun invalidateDeviceToken(): Result<Unit>
}
