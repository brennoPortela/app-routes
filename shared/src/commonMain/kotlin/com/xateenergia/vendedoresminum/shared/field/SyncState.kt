package com.xateenergia.vendedoresminum.shared.field

/** Situacao de um item na fila de envio, como fica gravada. */
enum class OutboxStatus(val wireValue: String) {
    PENDING("pending"),
    SENT("sent");

    companion object {
        fun fromWire(value: String?): OutboxStatus? = entries.firstOrNull { it.wireValue == value }
    }
}

/** O que o vendedor ve em cada parada sobre o envio. */
enum class StopSyncState(val label: String) {
    LOCAL_DRAFT("Rascunho local"),
    PENDING("Pendente de envio"),

    /** Ja tentou enviar e falhou; continua na fila e sera tentado de novo. */
    FAILED("Falha no envio, vai tentar de novo"),
    SENT("Enviado");

    companion object {
        /**
         * Enviado ou pendente vem da fila; pendente que ja falhou ([attempts] > 0)
         * aparece como falha. Sem item na fila, um rascunho conta como
         * "Rascunho local". null quando nao ha nada a mostrar.
         */
        fun of(outboxStatus: OutboxStatus?, hasDraft: Boolean, attempts: Int = 0): StopSyncState? = when (outboxStatus) {
            OutboxStatus.SENT -> SENT
            OutboxStatus.PENDING -> if (attempts > 0) FAILED else PENDING
            null -> if (hasDraft) LOCAL_DRAFT else null
        }
    }
}

/** Resposta do envio de um item da fila. */
sealed interface SendResult {
    data object Delivered : SendResult

    /** Falhou agora, mas vale tentar de novo (sem internet, servidor fora...). */
    data class Retry(val message: String) : SendResult
}

/**
 * Para onde a fila envia. O backend ainda nao esta conectado: por enquanto ha
 * so a implementacao falsa de teste; a real chega junto com o backend.
 */
fun interface SyncGateway {
    suspend fun send(kind: String, idempotencyKey: String, payloadJson: String): SendResult
}
