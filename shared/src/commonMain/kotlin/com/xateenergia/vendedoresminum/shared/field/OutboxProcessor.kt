package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.field.db.OutboxDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** [failed] conta so o que vale tentar de novo; [stopped], o que saiu da fila sem nota no Odoo. */
data class OutboxRunResult(val delivered: Int, val failed: Int, val stopped: Int = 0)

/**
 * Envia a fila, do item com menos tentativas ao com mais (e do mais antigo ao
 * mais novo). Quem agenda as tentativas (WorkManager no Android) chama
 * [runOnce] quando houver internet.
 *
 * Item so vira "enviado" com confirmacao. Falha deixa o item pendente com o erro
 * anotado; como a chave e idempotente, reenviar e seguro. Um item que falha
 * sempre vai para o fim da fila e nao impede os outros de sair.
 *
 * Lotes seguidos ate a fila esvaziar; se um lote tiver falha, para (sem internet
 * nao adianta insistir agora) e o agendador tenta de novo depois.
 */
class OutboxProcessor(
    private val outboxDao: OutboxDao,
    private val gateway: SyncGateway,
    private val now: () -> Long,
    private val batchSize: Int = 50,
    private val maxBatches: Int = 20
) {
    /** Duas chamadas ao mesmo tempo nao enviam o mesmo item duas vezes. */
    private val running = Mutex()

    suspend fun runOnce(): OutboxRunResult = running.withLock {
        var delivered = 0
        var failed = 0
        var stopped = 0
        repeat(maxBatches) {
            val batch = outboxDao.getByStatus(OutboxStatus.PENDING.wireValue, batchSize)
            if (batch.isEmpty()) return@withLock OutboxRunResult(delivered, failed, stopped)
            var batchFailed = 0
            batch.forEach { item ->
                val result = try {
                    gateway.send(item.kind, item.id, item.payloadJson)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    SendResult.Retry(e.message ?: "Falha no envio")
                }
                when (result) {
                    SendResult.Delivered -> {
                        outboxDao.markSent(item.id, OutboxStatus.SENT.wireValue, now())
                        delivered++
                    }
                    is SendResult.Retry -> {
                        outboxDao.markFailed(item.id, result.message, now())
                        batchFailed++
                    }
                    SendResult.Simulated -> {
                        outboxDao.markStopped(item.id, OutboxStatus.SIMULATED.wireValue, null, now())
                        stopped++
                    }
                    SendResult.Unlinked -> {
                        outboxDao.markStopped(item.id, OutboxStatus.UNLINKED.wireValue, null, now())
                        stopped++
                    }
                    is SendResult.Rejected -> {
                        outboxDao.markStopped(item.id, OutboxStatus.REJECTED.wireValue, result.message, now())
                        stopped++
                    }
                }
            }
            failed += batchFailed
            if (batchFailed > 0 || batch.size < batchSize) {
                return@withLock OutboxRunResult(delivered, failed, stopped)
            }
        }
        OutboxRunResult(delivered, failed, stopped)
    }
}
