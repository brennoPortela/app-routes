package com.xateenergia.vendedoresminum.presentation.vocabulary

import org.junit.Assert.assertEquals
import org.junit.Test

class MinumFormatTest {

    @Test
    fun `datas ISO viram DD-MM-AAAA`() {
        assertEquals("09/12/2026", MinumFormat.date("2026-12-09"))
        assertEquals("09/12/2026", MinumFormat.date("2026-12-09T10:30:00Z"))
    }

    @Test
    fun `texto que nao e data ISO e devolvido sem alteracao`() {
        assertEquals("amanha", MinumFormat.date("amanha"))
    }

    @Test
    fun `distancias usam virgula decimal e ponto de milhar`() {
        assertEquals("850 m", MinumFormat.distance(850.4))
        assertEquals("1,5 km", MinumFormat.distance(1_500.0))
        assertEquals("1.234,6 km", MinumFormat.distance(1_234_567.0))
    }

    @Test
    fun `duracao arredonda para minutos e nunca fica abaixo de 1 minuto`() {
        assertEquals("1 min", MinumFormat.duration(10.0))
        assertEquals("45 min", MinumFormat.duration(45 * 60.0))
        assertEquals("1h 05 min", MinumFormat.duration(65 * 60.0))
    }

    @Test
    fun `inteiros usam ponto de milhar`() {
        assertEquals("12.345", MinumFormat.integer(12_345))
    }

    @Test
    fun `contagem usa singular so para um`() {
        assertEquals("1 parada", MinumFormat.count(1, "parada", "paradas"))
        assertEquals("0 paradas", MinumFormat.count(0, "parada", "paradas"))
        assertEquals("1.248 clientes", MinumFormat.count(1248, "cliente", "clientes"))
    }
}
