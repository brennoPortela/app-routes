package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.utils.GeoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulatedDirectionsRepositoryTest {
    private val points = listOf(
        Coordinate(-3.7319, -38.5267),
        Coordinate(-3.7400, -38.5000),
        Coordinate(-3.7600, -38.4900)
    )

    @Test
    fun estimatesDistanceAndTimeWithDetourAndUrbanSpeed() {
        val route = SimulatedDirectionsRepository.simulate(points)

        val straight = GeoUtils.haversineDistanceMeters(points[0], points[1]) +
            GeoUtils.haversineDistanceMeters(points[1], points[2])
        assertEquals(straight * SimulatedDirectionsRepository.DETOUR_FACTOR, route.distanceMeters, 1e-6)
        assertEquals(route.distanceMeters / SimulatedDirectionsRepository.AVERAGE_SPEED_MPS, route.durationSeconds, 1e-6)
        assertEquals(points, route.points)
    }

    @Test
    fun marksEveryInstructionAsSimulated() {
        val route = SimulatedDirectionsRepository.simulate(points)

        assertEquals(2, route.instructions.size)
        assertEquals("Siga até a parada 1 (rota simulada)", route.instructions[0].text)
        assertEquals("Siga até o destino (rota simulada)", route.instructions[1].text)
        assertTrue(route.instructions.all { it.text.endsWith("(rota simulada)") })
    }
}
