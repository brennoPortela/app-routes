package com.xateenergia.vendedoresminum.data.repository

import com.xateenergia.vendedoresminum.shared.field.FieldStopState
import com.xateenergia.vendedoresminum.shared.field.StopSyncState
import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopProgress
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestRouteSharedRouteRepositoryTest {

    private fun state(
        id: String,
        order: Int,
        phase: StopPhase = StopPhase.PENDING,
        name: String? = "Cliente $id",
        meterCode: String? = null
    ) = FieldStopState(
        stop = RouteStop(
            id = id,
            order = order,
            coordinate = Coordinate(-3.73, -38.52),
            customerName = name,
            meterCode = meterCode
        ),
        progress = StopProgress(
            phase = phase,
            reason = if (phase == StopPhase.ABSENT) StopReason.PLACE_CLOSED else null
        ),
        sync = null as StopSyncState?
    )

    @Test
    fun rota_vazia_nao_aparece_em_meu_dia() {
        assertNull(emptyList<FieldStopState>().toAssignment())
    }

    @Test
    fun paradas_seguem_a_ordem_e_a_situacao_do_campo() {
        val route = listOf(
            state("b", order = 2, phase = StopPhase.ABSENT),
            state("a", order = 1, phase = StopPhase.VISITED),
            state("c", order = 3)
        ).toAssignment()!!

        assertEquals("rota-teste", route.id)
        assertEquals(listOf("a", "b", "c"), route.stops.map { it.id })
        assertEquals(listOf(1, 2, 3), route.stops.map { it.order })
        assertEquals(listOf("visited", "not_visited", "assigned"), route.stops.map { it.status })
        assertEquals("place_closed", route.stops[1].notVisitedReason)
        assertEquals("in_progress", route.status)
    }

    @Test
    fun rota_toda_encerrada_aparece_concluida_e_nova_aparece_atribuida() {
        assertEquals("completed", listOf(state("a", 1, StopPhase.VISITED)).toAssignment()!!.status)
        assertEquals("assigned", listOf(state("a", 1)).toAssignment()!!.status)
    }

    @Test
    fun cliente_tem_id_negativo_estavel_e_parada_parcial_mostra_o_medidor() {
        val stop = listOf(state("p9", 1, name = null, meterCode = "MED-1")).toAssignment()!!.stops.single()

        assertTrue(stop.customer.id < 0)
        assertEquals(testCustomerId("p9"), stop.customer.id)
        assertNotEquals(testCustomerId("p9"), testCustomerId("p10"))
        assertEquals("Medidor MED-1", stop.customer.name)
        assertEquals("Medidor: MED-1", stop.customer.notes)
    }
}
