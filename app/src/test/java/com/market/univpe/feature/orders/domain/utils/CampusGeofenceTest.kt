package com.market.univpe.feature.orders.domain.utils

import com.market.univpe.feature.orders.domain.models.MeetingPoint
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusGeofenceTest {

    @Test
    fun `todos los presets del campus deben estar dentro del poligono UNMSM`() {
        MeetingPoint.CAMPUS_PRESETS.forEach { preset ->
            val inside = CampusGeofence.isInsideUnmsmCampus(preset.latitude, preset.longitude)
            assertTrue(
                "El preset '${preset.referenceName}' debería estar dentro del campus",
                inside
            )
        }
    }

    @Test
    fun `coordenadas fuera de Ciudad Universitaria deben retornar false`() {
        // Plaza San Miguel (fuera del campus, hacia el suroeste)
        assertFalse(CampusGeofence.isInsideUnmsmCampus(-12.0772, -77.0825))

        // Parque de las Leyendas (oeste de Av. Riva Agüero / Amézaga)
        assertFalse(CampusGeofence.isInsideUnmsmCampus(-12.0695, -77.0870))

        // Coordenadas por defecto sin seleccionar
        assertFalse(CampusGeofence.isInsideUnmsmCampus(0.0, 0.0))
    }
}
