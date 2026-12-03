package com.market.univpe.feature.orders.domain.meetup

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object CampusGeofenceValidator {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val NEARBY_POINT_THRESHOLD_METERS = 40.0

    /**
     * Algoritmo Ray-Casting para determinar si una coordenada está dentro del polígono de Ciudad Universitaria.
     */
    fun isInsideCampus(
        point: LatLngPoint,
        polygon: List<LatLngPoint> = UnmsmCampusPoints.CAMPUS_POLYGON
    ): Boolean {
        if (polygon.size < 3) return false
        var intersections = 0
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]

            val crossesLatitude = (a.latitude > point.latitude) != (b.latitude > point.latitude)
            if (crossesLatitude) {
                val intersectLng = (b.longitude - a.longitude) *
                        (point.latitude - a.latitude) / (b.latitude - a.latitude) + a.longitude
                if (point.longitude < intersectLng) {
                    intersections++
                }
            }
        }
        return (intersections % 2) == 1
    }

    /**
     * Distancia en metros entre dos coordenadas usando la fórmula de Haversine.
     */
    fun distanceMeters(a: LatLngPoint, b: LatLngPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)

        val h = sin(dLat / 2).pow(2) +
                cos(lat1) * cos(lat2) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(h), sqrt(1 - h))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Devuelve el punto recomendado más cercano si está a menos de 40 metros.
     */
    fun findNearestRecommendedPoint(
        point: LatLngPoint,
        maxDistanceMeters: Double = NEARBY_POINT_THRESHOLD_METERS
    ): CampusPoint? {
        return UnmsmCampusPoints.RECOMMENDED_POINTS
            .map { candidate -> candidate to distanceMeters(point, candidate.location) }
            .filter { (_, distance) -> distance <= maxDistanceMeters }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    /**
     * Busca la facultad recomendada correspondiente al campo User.faculty para destacarla en la UI.
     */
    fun matchUserFaculty(userFaculty: String?): CampusPoint? {
        if (userFaculty.isNullOrBlank()) return null
        val normalized = userFaculty.lowercase().trim()
        return UnmsmCampusPoints.RECOMMENDED_POINTS.firstOrNull { point ->
            point.category == CampusPointCategory.FACULTY &&
                    point.facultyKeywords.any { keyword -> normalized.contains(keyword) }
        }
    }
}