package com.xateenergia.vendedoresminum.shared.geo

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Distancia em linha reta entre dois pontos (formula de Haversine). */
object GeoDistance {
    const val EARTH_RADIUS_METERS = 6_371_000.0

    fun haversineMeters(from: Coordinate, to: Coordinate): Double {
        val latDistance = (to.latitude - from.latitude).toRadians()
        val lonDistance = (to.longitude - from.longitude).toRadians()
        val startLat = from.latitude.toRadians()
        val endLat = to.latitude.toRadians()

        val a = sin(latDistance / 2).pow(2.0) +
            cos(startLat) * cos(endLat) * sin(lonDistance / 2).pow(2.0)
        val c = 2 * asin(min(1.0, sqrt(a)))
        return EARTH_RADIUS_METERS * c
    }

    private fun Double.toRadians(): Double = this * PI / 180.0
}
