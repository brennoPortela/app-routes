package com.xateenergia.vendedoresminum.shared.route

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteStopTest {
    private val point = Coordinate(-3.7319, -38.5267)

    @Test
    fun completeCustomerShowsItsName() {
        val stop = RouteStop("1", 1, point, customerName = "Padaria Pão Dourado", address = "Rua A, 10", phone = "85 99999-0000")
        assertEquals("Padaria Pão Dourado", stop.title)
        assertFalse(stop.isPartial)
    }

    @Test
    fun meterOnlyRecordShowsTheMeterAndWhatIsMissing() {
        val stop = RouteStop("2", 2, point, meterCode = "MED-4471", consumptionKwh = 812.5)
        assertEquals("Medidor MED-4471", stop.title)
        assertEquals(812.5, stop.displayConsumptionKwh)
        assertEquals(listOf(StopField.NAME, StopField.ADDRESS, StopField.PHONE), stop.missingFields)
        assertTrue(stop.isPartial)
    }

    @Test
    fun rawEmptyValuesNeverReachTheScreen() {
        val stop = RouteStop("3", 7, point, customerName = "null", address = " undefined ", phone = "", reference = "  ")
        assertEquals("Parada 7", stop.title)
        assertNull(stop.displayAddress)
        assertNull(stop.displayPhone)
        assertNull(stop.displayReference)
    }

    @Test
    fun aRouteThatFitsInOneCallIsNotSplit() {
        val points = (1..12).toList()
        assertEquals(listOf(points), RouteChunking.split(points))
    }

    @Test
    fun aLongRouteIsChainedWithoutGaps() {
        val chunks = RouteChunking.split((1..25).toList())
        assertEquals(listOf(1..12, 12..23, 23..25).map { it.toList() }, chunks)
    }
}
