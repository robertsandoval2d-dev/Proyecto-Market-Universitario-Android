package com.market.univpe.feature.orders.domain.meetup

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

enum class CampusPointCategory(val label: String) {
    FACULTY("Facultad"),
    LIBRARY("Biblioteca"),
    DINING("Comedor"),
    GATE("Puerta de acceso"),
    COMMON_AREA("Zona común")
}

data class CampusPoint(
    val id: String,
    val name: String,
    val shortName: String,
    val category: CampusPointCategory,
    val location: LatLngPoint,
    val facultyKeywords: List<String> = emptyList()
)

object UnmsmCampusPoints {

    // Centro geométrico de Ciudad Universitaria
    val CAMPUS_CENTER = LatLngPoint(-12.05660, -77.08400)

    // Límites de cámara para evitar que el usuario se pierda fuera de la universidad
    val CAMERA_BOUNDS_SW = LatLngPoint(-12.06220, -77.08920)
    val CAMERA_BOUNDS_NE = LatLngPoint(-12.05080, -77.07880)

    // Polígono perimetral exacto de Ciudad Universitaria (excluye UV3 y San Joaquín)
    val CAMPUS_POLYGON: List<LatLngPoint> = listOf(
        // Borde Norte (Av. Óscar R. Benavides)
        LatLngPoint(-12.05196, -77.08792),
        LatLngPoint(-12.05142, -77.08538),

        // Borde Noreste y Este (curva Av. Amézaga hasta Av. Universitaria)
        LatLngPoint(-12.05265, -77.08510),
        LatLngPoint(-12.05365, -77.08460),
        LatLngPoint(-12.05455, -77.08375),
        LatLngPoint(-12.05540, -77.08265),
        LatLngPoint(-12.05625, -77.08145),
        LatLngPoint(-12.05705, -77.08035),
        LatLngPoint(-12.05785, -77.07975),
        LatLngPoint(-12.05895, -77.07955),

        // Borde Sur (Av. Venezuela)
        LatLngPoint(-12.06010, -77.07935),
        LatLngPoint(-12.06042, -77.08195),
        LatLngPoint(-12.06088, -77.08460),
        LatLngPoint(-12.06138, -77.08700),

        // Borde Oeste (Huaca San Marcos, Auditorio Ella Dunbar Temple y Calle Callao)
        LatLngPoint(-12.05980, -77.08832),
        LatLngPoint(-12.05740, -77.08820),
        LatLngPoint(-12.05480, -77.08805)
    )

    // Puntos verificados dentro de Ciudad Universitaria
    val RECOMMENDED_POINTS: List<CampusPoint> = listOf(
        // --- Zonas Comunes ---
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

        // --- Puertas de Acceso ---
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
        ),

        // --- Facultades ---
        CampusPoint(
            id = "fac_fisi",
            name = "Facultad de Ingeniería de Sistemas e Informática (FISI)",
            shortName = "FISI",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05366, -77.08572),
            facultyKeywords = listOf("sistemas", "software", "fisi", "informática")
        ),
        CampusPoint(
            id = "fac_fiee",
            name = "Facultad de Ingeniería Eléctrica y Electrónica (FIEE)",
            shortName = "Eléctrica y Electrónica (FIEE)",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05635, -77.08119),
            facultyKeywords = listOf("eléctrica", "electrónica", "telecomunicaciones", "biomédica", "fiee")
        ),
        CampusPoint(
            id = "fac_figmmg",
            name = "Facultad de Ingeniería Geológica (FIGMMG)",
            shortName = "Geológica (FIGMMG)",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.06088, -77.08473),
            facultyKeywords = listOf("geológica", "geología", "minera", "minas", "metalúrgica", "geográfica", "figmmg")
        ),
        CampusPoint(
            id = "fac_fo",
            name = "Facultad de Odontología (FO)",
            shortName = "Odontología",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05407, -77.08604),
            facultyKeywords = listOf("odontología")
        ),
        CampusPoint(
            id = "fac_fpsi",
            name = "Facultad de Psicología (FPSI)",
            shortName = "Psicología",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05378, -77.08722),
            facultyKeywords = listOf("psicología")
        )
    )
}