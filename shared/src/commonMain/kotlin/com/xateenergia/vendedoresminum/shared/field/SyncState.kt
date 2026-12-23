package com.xateenergia.vendedoresminum.shared.field

/** Situacao de um item na fila de envio, como fica gravada. */
enum class OutboxStatus(val wireValue: String) {
    PENDING("pending"),
    SENT("sent"),

    /** O servidor conferiu o lead, mas esta configurado para nao postar notas. */
    SIMULATED("simulated"),

    /** Cliente sem ID do lead: volta para a fila quando o ID chegar com a rota. */
    UNLINKED("unlinked"),

    /** Recusado de vez: so volta para a fila quando alguem pedir o reenvio. */
    REJECTED("rejected");

    /** Nada mais a fazer com este item. */
    val isDone: Boolean get() = this == SENT || this == SIMULATED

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
    SENT("Enviado"),
    SIMULATED("Conferido, sem nota no Odoo"),
    UNLINKED("Aguardando vínculo com o Odoo"),
    REJECTED("Envio recusado");

    companion object {
        /**
         * Enviado ou pendente vem da fila; pendente que ja falhou ([attempts] > 0)
         * aparece como falha. Sem item na fila, um rascunho conta como
         * "Rascunho local". null quando nao ha nada a mostrar.
         */
        fun of(outboxStatus: OutboxStatus?, hasDraft: Boolean, attempts: Int = 0): StopSyncState? = when (outboxStatus) {
            OutboxStatus.SENT -> SENT
            OutboxStatus.SIMULATED -> SIMULATED
            OutboxStatus.UNLINKED -> UNLINKED
            OutboxStatus.REJECTED -> REJECTED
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

    /** Chegou ao servidor, que conferiu o lead e nao postou a nota (modo de conferencia). */
    data object Simulated : SendResult

    /** O cliente nao tem ID do lead no Odoo. */
    data object Unlinked : SendResult

    /** Recusado: tentar de novo sozinho nao resolve. */
    data class Rejected(val message: String) : SendResult
}

/** Resumo da fila para a tela de Configuracoes. */
data class OutboxSummary(
    val pending: Int = 0,
    val rejected: Int = 0,
    val unlinked: Int = 0,
    val lastError: String? = null
)

/** Para onde a fila envia: o backend ([createHttpSyncGateway]) ou a simulacao do modo de teste. */
fun interface SyncGateway {
    suspend fun send(kind: String, idempotencyKey: String, payloadJson: String): SendResult
}
