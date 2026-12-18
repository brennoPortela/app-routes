package com.xateenergia.vendedoresminum.shared.geo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoordinateParserTest {
    private val expected = Coordinate(-3.7319, -38.5267)

    @Test
    fun aceita_os_formatos_comuns_de_texto() {
        assertEquals(expected, CoordinateParser.parse("-3.7319, -38.5267"))
        assertEquals(expected, CoordinateParser.parse("  -3.7319 -38.5267 "))
        assertEquals(expected, CoordinateParser.parse("-3,7319; -38,5267"))
        assertEquals(expected, CoordinateParser.parse("-3.7319,-38.5267"))
    }

    @Test
    fun aceita_links_do_google_maps() {
        assertEquals(expected, CoordinateParser.parse("https://www.google.com/maps/@-3.7319,-38.5267,17z"))
        assertEquals(expected, CoordinateParser.parse("https://maps.google.com/?q=-3.7319,-38.5267"))
        assertEquals(expected, CoordinateParser.parse("https://www.google.com/maps/search/?api=1&query=-3.7319%2C-38.5267"))
    }

    @Test
    fun recusa_o_que_nao_e_um_ponto_confiavel() {
        assertNull(CoordinateParser.parse(""))
        assertNull(CoordinateParser.parse("-3.7319"))
        assertNull(CoordinateParser.parse("0, 0"))
        assertNull(CoordinateParser.parse("95.0, -38.5"))
        assertNull(CoordinateParser.parse("https://maps.app.goo.gl/abc123"))
    }
}
