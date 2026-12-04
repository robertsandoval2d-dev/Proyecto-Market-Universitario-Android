package com.market.univpe.feature.orders.domain.utils

import com.market.univpe.feature.orders.domain.models.MeetingPoint
import java.security.MessageDigest
import java.security.SecureRandom

object OrderSecurityValidator {

    private val secureRandom = SecureRandom()
    private val PIN_REGEX = Regex("^[0-9]{4}$")

    /**
     * Genera un PIN aleatorio de 4 dígitos (ej. "0482", "7391").
     */
    fun generateFourDigitPin(): String {
        val number = secureRandom.nextInt(10_000)
        return number.toString().padStart(4, '0')
    }

    fun isValidPinFormat(pin: String): Boolean = PIN_REGEX.matches(pin)

    /**
     * Comparación en tiempo constante para evitar ataques de temporización.
     */
    fun verifyPinMatch(expectedPin: String, enteredPin: String): Boolean {
        if (!isValidPinFormat(expectedPin) || !isValidPinFormat(enteredPin)) return false
        return MessageDigest.isEqual(
            expectedPin.toByteArray(Charsets.UTF_8),
            enteredPin.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Algoritmo Ray-Casting para verificar si las coordenadas están dentro del campus UNMSM.
     * Delega en CampusGeofence para mantener un único perímetro unificado.
     */
    fun isWithinUnmsmCampus(latitude: Double, longitude: Double): Boolean {
        return CampusGeofence.isInsideUnmsmCampus(latitude, longitude)
    }

    fun validateMeetingPoint(meetingPoint: MeetingPoint): Result<MeetingPoint> {
        if (meetingPoint.referenceName.isBlank()) {
            return Result.failure(IllegalArgumentException("Debes indicar una referencia dentro del campus."))
        }
        val insideCampus = isWithinUnmsmCampus(meetingPoint.latitude, meetingPoint.longitude)
        if (!insideCampus) {
            return Result.failure(
                IllegalArgumentException("El punto de encuentro debe ubicarse dentro de Ciudad Universitaria (UNMSM).")
            )
        }
        return Result.success(meetingPoint.copy(isWithinCampus = true))
    }
}
