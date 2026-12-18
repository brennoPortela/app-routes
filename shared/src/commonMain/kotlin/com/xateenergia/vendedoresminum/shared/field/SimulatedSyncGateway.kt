package com.xateenergia.vendedoresminum.shared.field

import kotlinx.coroutines.delay

/**
 * Envio de mentira para o modo de teste: espera alguns segundos e confirma,
 * ou falha quando [shouldFail] mandar. Nunca sai do aparelho.
 * Usado so no APK de debug, ate o backend existir.
 */
class SimulatedSyncGateway(
    private val delayMillis: Long = DEFAULT_DELAY_MILLIS,
    private val shouldFail: () -> Boolean = { false }
) : SyncGateway {
    override suspend fun send(kind: String, idempotencyKey: String, payloadJson: String): SendResult {
        delay(delayMillis)
        return if (shouldFail()) SendResult.Retry(FAILURE_MESSAGE) else SendResult.Delivered
    }

    companion object {
        const val DEFAULT_DELAY_MILLIS = 3_000L
        const val FAILURE_MESSAGE = "Falha simulada (modo de teste)"
    }
}
