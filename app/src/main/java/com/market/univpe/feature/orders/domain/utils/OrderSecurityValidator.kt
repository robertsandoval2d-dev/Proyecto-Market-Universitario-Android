package com.market.univpe.feature.orders.domain.utils

import com.market.univpe.feature.orders.domain.models.MeetingPoint
import java.security.MessageDigest
import java.security.SecureRandom

object OrderSecurityValidator {

    private val secureRandom = SecureRandom()
    private val PIN_REGEX = Regex("^[0-9]{4}$")

    // Vértices aproximados del perímetro de Ciudad Universitaria - UNMSM
    private val UNMSM_CAMPUS_POLYGON = listOf(
        -12.0508 to -77.0885, // Noroeste (Av. Venezuela / Av. Universitaria)
        -12.0512 to -77.0792, // Noreste (Puerta 1 / Av. Venezuela)
        -12.0618 to -77.0788, // Sureste (Puerta 3 / Av. Universitaria)
        -12.0622 to -77.0878  // Suroeste (Av. Óscar R. Benavides / Calle Germán Amézaga)
    )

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
     */
    fun isWithinUnmsmCampus(latitude: Double, longitude: Double): Boolean {
        var inside = false
        var j = UNMSM_CAMPUS_POLYGON.lastIndex
        for (i in UNMSM_CAMPUS_POLYGON.indices) {
            val (latI, lonI) = UNMSM_CAMPUS_POLYGON[i]
            val (latJ, lonJ) = UNMSM_CAMPUS_POLYGON[j]

            val intersect = ((lonI > longitude) != (lonJ > longitude)) &&
                    (latitude < (latJ - latI) * (longitude - lonI) / (lonJ - lonI + 1e-12) + latI)
            if (intersect) inside = !inside
            j = i
        }
        return inside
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