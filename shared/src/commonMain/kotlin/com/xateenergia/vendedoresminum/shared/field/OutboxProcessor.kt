package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.field.db.OutboxDao
import kotlinx.coroutines.CancellationException

data class OutboxRunResult(val delivered: Int, val failed: Int)

/**
 * Envia a fila uma vez, do mais antigo ao mais novo. Quem agenda as tentativas
 * (WorkManager no Android) chama [runOnce] quando houver internet.
 *
 * Item so vira "enviado" com confirmacao. Falha deixa o item pendente com o erro
 * anotado; como a chave e idempotente, reenviar e seguro.
 */
class OutboxProcessor(
    private val outboxDao: OutboxDao,
    private val gateway: SyncGateway,
    private val now: () -> Long,
    private val batchSize: Int = 50
) {
    suspend fun runOnce(): OutboxRunResult {
        var delivered = 0
        var failed = 0
        outboxDao.getByStatus(OutboxStatus.PENDING.wireValue, batchSize).forEach { item ->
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
                    failed++
                }
            }
        }
        return OutboxRunResult(delivered, failed)
    }
}
