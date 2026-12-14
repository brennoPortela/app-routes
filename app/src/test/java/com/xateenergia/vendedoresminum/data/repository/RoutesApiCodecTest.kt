package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutesApiCodecTest {
    @Test
    fun decodesTheExampleFromGoogleDocumentation() {
        val points = RoutesApiCodec.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")

        assertEquals(3, points.size)
        assertEquals(38.5, points[0].latitude, 1e-6)
        assertEquals(-120.2, points[0].longitude, 1e-6)
        assertEquals(40.7, points[1].latitude, 1e-6)
        assertEquals(-120.95, points[1].longitude, 1e-6)
        assertEquals(43.252, points[2].latitude, 1e-6)
        assertEquals(-126.453, points[2].longitude, 1e-6)
    }

    @Test
    fun emptyPolylineGivesNoPoints() {
        assertTrue(RoutesApiCodec.decodePolyline("").isEmpty())
    }

    @Test
    fun parsesDurationsInSeconds() {
        assertEquals(165.0, RoutesApiCodec.parseDurationSeconds("165s"), 0.0)
        assertEquals(3.5, RoutesApiCodec.parseDurationSeconds("3.5s"), 0.0)
        assertEquals(0.0, RoutesApiCodec.parseDurationSeconds(""), 0.0)
        assertEquals(0.0, RoutesApiCodec.parseDurationSeconds(null), 0.0)
    }

    @Test
    fun requestKeepsTheStopOrderWithoutTrafficInPortuguese() {
        val body = RoutesApiCodec.buildRequestBody(
            listOf(
                Coordinate(-3.73, -38.52),
                Coordinate(-3.74, -38.53),
                Coordinate(-3.75, -38.54),
                Coordinate(-3.76, -38.55)
            )
        )

        assertTrue(body.startsWith("{\"origin\":{\"location\":{\"latLng\":{\"latitude\":-3.73,\"longitude\":-38.52}}}"))
        assertTrue(body.contains("\"destination\":{\"location\":{\"latLng\":{\"latitude\":-3.76,\"longitude\":-38.55}}}"))
        assertTrue(
            body.contains(
                "\"intermediates\":[" +
                    "{\"location\":{\"latLng\":{\"latitude\":-3.74,\"longitude\":-38.53}}}," +
                    "{\"location\":{\"latLng\":{\"latitude\":-3.75,\"longitude\":-38.54}}}]"
            )
        )
        assertTrue(body.contains("\"travelMode\":\"DRIVE\""))
        // Sem trânsito em tempo real: TRAFFIC_AWARE faria o Google cobrar a chamada como Pro.
        assertTrue(body.contains("\"routingPreference\":\"TRAFFIC_UNAWARE\""))
        assertTrue(body.contains("\"languageCode\":\"pt-BR\""))
        // A ordem é do app: o Google não deve reordenar as paradas.
        assertFalse(body.contains("optimizeWaypointOrder"))
    }

    @Test
    fun twoPointsHaveNoIntermediates() {
        val body = RoutesApiCodec.buildRequestBody(listOf(Coordinate(-3.73, -38.52), Coordinate(-3.74, -38.53)))
        assertFalse(body.contains("intermediates"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMoreThanTheGoogleLimit() {
        RoutesApiCodec.splitIntoEssentialsRequests(List(RoutesApiCodec.MAX_COORDINATES + 1) { Coordinate(-3.7, -38.5) })
    }

    @Test(expected = IllegalArgumentException::class)
    fun oneRequestNeverGoesAboveTenIntermediates() {
        RoutesApiCodec.buildRequestBody(List(RoutesApiCodec.ESSENTIALS_MAX_POINTS + 1) { Coordinate(-3.7, -38.5) })
    }

    @Test
    fun shortRoutesUseASingleRequest() {
        val points = pointsNumbered(RoutesApiCodec.ESSENTIALS_MAX_POINTS)
        assertEquals(listOf(points), RoutesApiCodec.splitIntoEssentialsRequests(points))
    }

    @Test
    fun longRoutesAreSplitIntoChainedEssentialsRequests() {
        val points = pointsNumbered(25)

        val chunks = RoutesApiCodec.splitIntoEssentialsRequests(points)

        assertEquals(listOf(12, 12, 3), chunks.map { it.size })
        assertEquals(points.first(), chunks.first().first())
        assertEquals(points.last(), chunks.last().last())
        // Cada trecho começa onde o anterior terminou.
        chunks.zipWithNext().forEach { (previous, next) -> assertEquals(previous.last(), next.first()) }
        // Todos os pontos aparecem, na ordem original.
        assertEquals(points, chunks.first() + chunks.drop(1).flatMap { it.drop(1) })
        chunks.forEach { RoutesApiCodec.buildRequestBody(it) }
    }

    private fun pointsNumbered(count: Int): List<Coordinate> =
        List(count) { index -> Coordinate(-3.7 - index * 0.01, -38.5) }
}
