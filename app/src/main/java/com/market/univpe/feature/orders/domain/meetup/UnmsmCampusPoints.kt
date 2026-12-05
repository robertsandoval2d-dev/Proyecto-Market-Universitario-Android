package com.market.univpe.feature.orders.domain.meetup

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

enum class CampusPointCategory {
    LIBRARY,
    DINING,
    GATE
}

data class CampusPoint(
    val id: String,
    val name: String,
    val shortName: String,
    val category: CampusPointCategory,
    val location: LatLngPoint
)

object UnmsmCampusPoints {

    // Centro geométrico de Ciudad Universitaria
    val CAMPUS_CENTER = LatLngPoint(-12.05660, -77.08400)

    // Puntos fijos recomendados dentro de Ciudad Universitaria (no facultades)
    val RECOMMENDED_POINTS: List<CampusPoint> = listOf(
        // Zonas Comunes
        CampusPoint(
            id = "bib_central",
            name = "Biblioteca Central Pedro Zulen",
            shortName = "Biblioteca Central",
            category = CampusPointCategory.LIBRARY,
            location = LatLngPoint(-12.05595, -77.08587)
        ),
        CampusPoint(
            id = "comedor_univ",
            name = "Comedor Universitario",
            shortName = "Comedor",
            category = CampusPointCategory.DINING,
            location = LatLngPoint(-12.05947, -77.08300)
        ),

        // Puertas de Acceso
        CampusPoint(
            id = "puerta_1",
            name = "Puerta 1 (Av. Venezuela)",
            shortName = "Puerta 1",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.06093, -77.08557)
        ),
        CampusPoint(
            id = "puerta_2",
            name = "Puerta 2 (Av. Universitaria)",
            shortName = "Puerta 2",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05912, -77.07979)
        ),
        CampusPoint(
            id = "puerta_3",
            name = "Puerta 3 (Av. Universitaria / Av. Amézaga)",
            shortName = "Puerta 3",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05720, -77.08027)
        ),
        CampusPoint(
            id = "puerta_7",
            name = "Puerta 7 (Av. Germán Amézaga)",
            shortName = "Puerta 7",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05390, -77.08461)
        ),
        CampusPoint(
            id = "puerta_8",
            name = "Puerta 8 (Av. Óscar R. Benavides)",
            shortName = "Puerta 8",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05208, -77.08762)
        )
    )
}
