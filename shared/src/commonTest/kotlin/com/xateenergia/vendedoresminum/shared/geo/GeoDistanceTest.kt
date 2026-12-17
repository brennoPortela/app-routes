package com.xateenergia.vendedoresminum.shared.geo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeoDistanceTest {
    @Test
    fun samePointIsZeroAndOneHundredthOfADegreeIsAboutOneKilometer() {
        val a = Coordinate(-3.7319, -38.5267)
        assertEquals(0.0, GeoDistance.haversineMeters(a, a))
        val b = Coordinate(-3.7419, -38.5267)
        val meters = GeoDistance.haversineMeters(a, b)
        assertTrue(meters in 1_105.0..1_120.0, "distancia: $meters")
    }
}
