package com.xateenergia.vendedoresminum.shared.field

import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SimulatedSyncGatewayTest {
    @Test
    fun confirma_depois_da_espera() = runTest {
        val result = SimulatedSyncGateway(delayMillis = 3_000).send(VisitRecord.KIND, "k", "{}")

        assertEquals(SendResult.Delivered, result)
        assertEquals(3_000, currentTime)
    }

    @Test
    fun falha_quando_o_modo_de_falha_esta_ligado() = runTest {
        var failing = true
        val gateway = SimulatedSyncGateway(delayMillis = 10) { failing }

        assertEquals(SendResult.Retry(SimulatedSyncGateway.FAILURE_MESSAGE), gateway.send(VisitRecord.KIND, "k", "{}"))
        failing = false
        assertEquals(SendResult.Delivered, gateway.send(VisitRecord.KIND, "k", "{}"))
    }
}
