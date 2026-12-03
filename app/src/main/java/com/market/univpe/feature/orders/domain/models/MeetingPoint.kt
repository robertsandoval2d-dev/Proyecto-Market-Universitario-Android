package com.market.univpe.feature.orders.domain.models

data class MeetingPoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val referenceName: String = "",
    val addressDetail: String = "",
    val isWithinCampus: Boolean = true
) {
    fun isValid(): Boolean =
        latitude != 0.0 && longitude != 0.0 && referenceName.isNotBlank() && isWithinCampus

    companion object {
        // Puntos de referencia frecuentes en Ciudad Universitaria - UNMSM
        val CAMPUS_PRESETS = listOf(
            MeetingPoint(-12.05605, -77.08442, "Comedor Universitario", "Explanada principal"),
            MeetingPoint(-12.05348, -77.08585, "FISI - Pabellón Nuevo", "Ingreso principal"),
            MeetingPoint(-12.05692, -77.08256, "Biblioteca Central", "Plaza Fray Tomás de San Martín"),
            MeetingPoint(-12.05955, -77.08018, "Puerta 3 - Av. Universitaria", "Cerca a caseta de vigilancia"),
            MeetingPoint(-12.06020, -77.08220, "Puerta 1 - Av. Venezuela", "Ingreso peatonal")
        )
    }
}