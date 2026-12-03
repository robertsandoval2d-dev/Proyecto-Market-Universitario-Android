package com.market.univpe.feature.orders.domain.utils

object CampusGeofence {
    // Perímetro real de Ciudad Universitaria - UNMSM (excluye UV3 y San Joaquín)
    val UNMSM_CAMPUS_VERTICES: List<Pair<Double, Double>> = listOf(
        // Borde Norte (Av. Óscar R. Benavides)
        -12.05196 to -77.08792, // Esquina Noroeste (Av. Óscar R. Benavides / Calle Callao)
        -12.05142 to -77.08538, // Esquina Noreste (Av. Óscar R. Benavides / Av. Amézaga)

        // Borde Noreste y Este (curva exterior de Av. Amézaga hasta Av. Universitaria)
        -12.05265 to -77.08510, // Tramo norte Av. Amézaga (oeste de UV3)
        -12.05365 to -77.08455, // Curva norte Av. Amézaga (altura Puerta 7)
        -12.05450 to -77.08365, // Curva media-alta Av. Amézaga (sur de UV3)
        -12.05515 to -77.08265, // Curva media Av. Amézaga
        -12.05565 to -77.08180, // Curva media-baja Av. Amézaga (oeste de San Joaquín)
        -12.05612 to -77.08100, // Curva exterior Av. Amézaga (borde FIEE)
        -12.05665 to -77.08035, // Curva este Av. Amézaga (acercamiento a Puerta 3)
        -12.05725 to -77.07995, // Intersección Av. Amézaga / Av. Universitaria (Puerta 3)
        -12.05815 to -77.07972, // Tramo norte Av. Universitaria
        -12.05912 to -77.07952, // Tramo medio Av. Universitaria (altura Puerta 2)

        // Borde Sur (Av. Venezuela)
        -12.06010 to -77.07935, // Esquina Sureste (Av. Universitaria / Av. Venezuela)
        -12.06048 to -77.08195, // Tramo este Av. Venezuela
        -12.06098 to -77.08460, // Límite Sur Av. Venezuela (altura Geológica / Puerta 1)
        -12.06138 to -77.08700, // Esquina Suroeste (Av. Venezuela / extremo sur Huaca San Marcos)

        // Borde Oeste (Huaca San Marcos, Auditorio Ella Dunbar Temple y Calle Callao)
        -12.05980 to -77.08832, // Límite Suroeste (borde oeste de Huaca San Marcos)
        -12.05740 to -77.08820, // Límite Oeste (altura Auditorio Ella Dunbar Temple)
        -12.05480 to -77.08805  // Límite Oeste (tramo Calle Callao)
    )

    fun isInsideUnmsmCampus(latitude: Double, longitude: Double): Boolean {
        if (latitude == 0.0 && longitude == 0.0) return false

        var inside = false
        var j = UNMSM_CAMPUS_VERTICES.lastIndex
        for (i in UNMSM_CAMPUS_VERTICES.indices) {
            val (latI, lonI) = UNMSM_CAMPUS_VERTICES[i]
            val (latJ, lonJ) = UNMSM_CAMPUS_VERTICES[j]

            val intersects = ((lonI > longitude) != (lonJ > longitude)) &&
                    (latitude < (latJ - latI) * (longitude - lonI) / (lonJ - lonI) + latI)

            if (intersects) inside = !inside
            j = i
        }
        return inside
    }
}