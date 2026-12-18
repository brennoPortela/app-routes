package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.field.db.OutboxEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OutboxProcessorTest {
    private val outbox = FakeOutboxDao()
    private val sent = mutableListOf<String>()

    private suspend fun enqueue(id: String, createdAt: Long = 1) = outbox.enqueue(
        OutboxEntity(
            id = id,
            kind = VisitRecord.KIND,
            routeId = "rota-1",
            stopId = id,
            payloadJson = "{}",
            status = OutboxStatus.PENDING.wireValue,
            createdAtMillis = createdAt,
            updatedAtMillis = createdAt
        )
    )

    private fun processor(gateway: SyncGateway) = OutboxProcessor(outbox, gateway, now = { 99 })

    @Test
    fun confirmado_vira_enviado_na_ordem_da_fila() = runTest {
        enqueue("b", createdAt = 2)
        enqueue("a", createdAt = 1)

        val result = processor { _, key, _ -> sent += key; SendResult.Delivered }.runOnce()

        assertEquals(OutboxRunResult(delivered = 2, failed = 0), result)
        assertEquals(listOf("a", "b"), sent)
        assertEquals(OutboxStatus.SENT.wireValue, outbox.rows.value.getValue("a").status)
        assertEquals(99L, outbox.rows.value.getValue("a").sentAtMillis)
    }

    @Test
    fun falha_deixa_pendente_com_o_erro_anotado() = runTest {
        enqueue("a")

        processor { _, _, _ -> SendResult.Retry("Sem internet") }.runOnce()

        val item = outbox.rows.value.getValue("a")
        assertEquals(OutboxStatus.PENDING.wireValue, item.status)
        assertEquals(1, item.attempts)
        assertEquals("Sem internet", item.lastError)
    }

    @Test
    fun excecao_no_envio_conta_como_falha_e_nao_derruba_a_fila() = runTest {
        enqueue("a", createdAt = 1)
        enqueue("b", createdAt = 2)

        val result = processor { _, key, _ ->
            if (key == "a") error("Tempo esgotado") else SendResult.Delivered
        }.runOnce()

        assertEquals(OutboxRunResult(delivered = 1, failed = 1), result)
        assertEquals("Tempo esgotado", outbox.rows.value.getValue("a").lastError)
    }

    @Test
    fun item_enviado_nao_e_reenviado() = runTest {
        enqueue("a")
        val gateway = SyncGateway { _, key, _ -> sent += key; SendResult.Delivered }

        processor(gateway).runOnce()
        processor(gateway).runOnce()

        assertEquals(listOf("a"), sent)
    }
}
