package com.xateenergia.vendedoresminum.shared.navigation

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationRulesTest {
    @Test
    fun sem_chave_o_padrao_vira_modo_sem_chave_e_maps_funciona_sem_chave() {
        assertEquals(NavigationMode.IN_APP, NavigationMode.resolve("app", "chave-local"))
        assertEquals(NavigationMode.NO_KEY, NavigationMode.resolve("app", "  "))
        assertEquals(NavigationMode.NO_KEY, NavigationMode.resolve("", ""))
        assertEquals(NavigationMode.MAPS_APP, NavigationMode.resolve(" Maps ", ""))
    }

    @Test
    fun mesmo_destino_so_e_enviado_uma_vez_e_volta_a_valer_depois_de_liberar() {
        val guard = DestinationGuard()
        val stop = DestinationGuard.keyFor("p1", Coordinate(-3.73, -38.52))

        assertTrue(guard.claim(stop))
        assertFalse(guard.claim(stop)) // rotacao, volta do fundo, toque duplo
        assertTrue(guard.claim(DestinationGuard.keyFor("p2", Coordinate(-3.74, -38.53))))

        guard.release()
        assertTrue(guard.claim(stop))
    }

    @Test
    fun distancia_em_linha_reta_e_rotulada_e_arredondada() {
        assertEquals("0 m em linha reta", StraightLine.label(0.0))
        assertEquals("350 m em linha reta", StraightLine.label(347.0))
        assertEquals("1 km em linha reta", StraightLine.label(1_020.0))
        assertEquals("1,2 km em linha reta", StraightLine.label(1_249.0))
        assertEquals("12,5 km", StraightLine.formatDistance(12_480.0))
    }

    @Test
    fun perto_de_mil_metros_vira_km_e_nao_1000_m() {
        assertEquals("990 m", StraightLine.formatDistance(994.0))
        assertEquals("1 km", StraightLine.formatDistance(996.0))
        assertEquals("1 km", StraightLine.formatDistance(999.9))
        assertEquals("0 m", StraightLine.formatDistance(-5.0))
    }

    @Test
    fun total_soma_os_trechos_na_ordem_da_rota() {
        val a = Coordinate(-3.73, -38.52)
        val b = Coordinate(-3.74, -38.52)
        val total = StraightLine.totalMeters(listOf(a, b, a))

        assertEquals(2 * StraightLine.meters(a, b), total, 0.001)
        assertEquals(0.0, StraightLine.totalMeters(listOf(a)))
    }
}
