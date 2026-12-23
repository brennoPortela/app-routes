package com.xateenergia.vendedoresminum.shared.route

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class RouteImportTest {
    private fun importOk(text: String): ImportedRoute =
        assertIs<RouteImportResult.Success>(RouteImport.parse(text)).route

    @Test
    fun cliente_completo_e_parcial_entram_e_valores_crus_viram_ausentes() {
        val route = importOk(
            """
            { "route_id": "rota-teste", "name": "Rota de teste", "stops": [
              { "id": "c1", "latitude": -3.7319, "longitude": -38.5267, "customer_name": "Padaria Sol",
                "address": "Rua A, 10", "phone": "85 90000-0000" },
              { "latitude": "-3,7400", "longitude": "-38,5300", "customer_name": "null",
                "meter_code": "MED-4471", "consumption_kwh": "312,5" }
            ] }
            """
        )

        assertEquals("rota-teste", route.routeId)
        assertEquals(2, route.stops.size)
        val partial = route.stops[1]
        assertEquals("parada-2", partial.id)
        assertEquals(Coordinate(-3.74, -38.53), partial.coordinate)
        assertNull(partial.customerName)
        assertEquals("Medidor MED-4471", partial.title)
        assertEquals(312.5, partial.consumptionKwh)
    }

    @Test
    fun parada_sem_coordenada_ou_com_zero_e_recusada_com_o_motivo() {
        val route = importOk(
            """
            { "stops": [
              { "customer_name": "Sem ponto" },
              { "lat": 0, "lng": 0 },
              { "lat": -3.73, "lng": -38.52 }
            ] }
            """
        )

        assertEquals(listOf(RejectedStop(1, "Sem coordenada"), RejectedStop(2, "Coordenada inválida")), route.rejected)
        assertEquals(1, route.stops.single().order)
    }

    @Test
    fun id_repetido_e_recusado_e_nao_apaga_a_parada_anterior() {
        val route = importOk(
            """
            { "stops": [
              { "id": "c1", "latitude": -3.73, "longitude": -38.52 },
              { "id": "c1", "latitude": -3.74, "longitude": -38.53 },
              { "latitude": -3.75, "longitude": -38.54 },
              { "id": "parada-3", "latitude": -3.76, "longitude": -38.55 }
            ] }
            """
        )

        assertEquals(listOf("c1", "parada-3"), route.stops.map { it.id })
        assertEquals(listOf(1, 2), route.stops.map { it.order })
        assertEquals(listOf(2, 4), route.rejected.map { it.position })
        assertEquals(Coordinate(-3.73, -38.52), route.stops.first().coordinate)
    }

    @Test
    fun arquivo_ilegivel_ou_sem_lista_e_invalido() {
        assertIs<RouteImportResult.Invalid>(RouteImport.parse("isto não é json"))
        assertIs<RouteImportResult.Invalid>(RouteImport.parse("""{ "route_id": "x" }"""))
        assertIs<RouteImportResult.Invalid>(RouteImport.parse("[]"))
    }

    @Test
    fun le_o_id_do_lead_do_odoo_e_ignora_valor_invalido() {
        val text = """{"stops":[
            {"id":"a","latitude":-3.7,"longitude":-38.5,"odoo_lead_id":58680},
            {"id":"b","latitude":-3.7,"longitude":-38.5,"odoo_lead_id":"58681"},
            {"id":"c","latitude":-3.7,"longitude":-38.5,"odoo_lead_id":0}
        ]}"""

        val route = (RouteImport.parse(text) as RouteImportResult.Success).route

        assertEquals(listOf(58_680L, 58_681L, null), route.stops.map { it.odooLeadId })
    }
}
