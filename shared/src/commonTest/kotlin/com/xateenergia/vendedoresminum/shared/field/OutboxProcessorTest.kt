package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.field.db.OutboxEntity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

    private fun processor(batchSize: Int = 50, gateway: SyncGateway) =
        OutboxProcessor(outbox, gateway, now = { 99 }, batchSize = batchSize)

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

        processor(gateway = gateway).runOnce()
        processor(gateway = gateway).runOnce()

        assertEquals(listOf("a"), sent)
    }

    @Test
    fun fila_maior_que_um_lote_sai_inteira_numa_rodada() = runTest {
        // Antes so o primeiro lote saia; o resto esperava o app abrir de novo.
        (1..5).forEach { enqueue("v$it", createdAt = it.toLong()) }

        val result = processor(batchSize = 2) { _, key, _ -> sent += key; SendResult.Delivered }.runOnce()

        assertEquals(OutboxRunResult(delivered = 5, failed = 0), result)
        assertEquals(listOf("v1", "v2", "v3", "v4", "v5"), sent)
    }

    @Test
    fun lote_com_falha_para_a_rodada_sem_insistir() = runTest {
        (1..4).forEach { enqueue("v$it", createdAt = it.toLong()) }
        var calls = 0

        val result = processor(batchSize = 2) { _, _, _ -> calls++; SendResult.Retry("Sem internet") }.runOnce()

        assertEquals(OutboxRunResult(delivered = 0, failed = 2), result)
        assertEquals(2, calls)
    }

    @Test
    fun item_que_sempre_falha_nao_trava_os_outros() = runTest {
        enqueue("ruim", createdAt = 1)
        enqueue("bom", createdAt = 2)
        val gateway = SyncGateway { _, key, _ ->
            if (key == "ruim") SendResult.Retry("Recusado") else SendResult.Delivered
        }

        processor(batchSize = 1, gateway = gateway).runOnce()
        processor(batchSize = 1, gateway = gateway).runOnce()

        assertEquals(OutboxStatus.SENT.wireValue, outbox.rows.value.getValue("bom").status)
        assertEquals(OutboxStatus.PENDING.wireValue, outbox.rows.value.getValue("ruim").status)
    }

    @Test
    fun duas_rodadas_ao_mesmo_tempo_nao_enviam_o_mesmo_item_duas_vezes() = runTest {
        enqueue("a", createdAt = 1)
        enqueue("b", createdAt = 2)
        val shared = processor { _, key, _ -> delay(10); sent += key; SendResult.Delivered }

        coroutineScope {
            launch { shared.runOnce() }
            launch { shared.runOnce() }
        }

        assertEquals(listOf("a", "b"), sent)
    }

    @Test
    fun recusado_sem_vinculo_e_conferido_saem_da_fila_sem_nova_tentativa() = runTest {
        enqueue("recusada", createdAt = 1)
        enqueue("sem-lead", createdAt = 2)
        enqueue("conferida", createdAt = 3)
        val gateway = SyncGateway { _, key, _ ->
            sent += key
            when (key) {
                "recusada" -> SendResult.Rejected("Lead 9 nao encontrado")
                "sem-lead" -> SendResult.Unlinked
                else -> SendResult.Simulated
            }
        }

        val result = processor(gateway = gateway).runOnce()
        processor(gateway = gateway).runOnce()

        assertEquals(OutboxRunResult(delivered = 0, failed = 0, stopped = 3), result)
        assertEquals(3, sent.size)
        val rejected = outbox.rows.value.getValue("recusada")
        assertEquals(OutboxStatus.REJECTED.wireValue, rejected.status)
        assertEquals("Lead 9 nao encontrado", rejected.lastError)
        assertEquals(OutboxStatus.UNLINKED.wireValue, outbox.rows.value.getValue("sem-lead").status)
        assertEquals(OutboxStatus.SIMULATED.wireValue, outbox.rows.value.getValue("conferida").status)
    }
}
