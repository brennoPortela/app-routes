package com.xateenergia.vendedoresminum.data.sync

import com.xateenergia.vendedoresminum.domain.session.SessionProvider
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.SendResult
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import com.xateenergia.vendedoresminum.shared.field.createHttpSyncGateway
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Envio pelo backend com o servidor de [ServerSettings]. */
@Singleton
class ServerSyncGateway @Inject constructor(
    private val settings: ServerSettings,
    repository: FieldVisitRepository,
    session: SessionProvider
) : SyncGateway {
    val isConfigured: Boolean get() = settings.config.value.isConfigured

    private val gateway by lazy {
        createHttpSyncGateway(
            config = { settings.config.value },
            visitIdOf = { key -> visitIdFor(session.currentUser().uid, key) },
            leadIdOf = repository::leadIdOf
        )
    }

    override suspend fun send(kind: String, idempotencyKey: String, payloadJson: String): SendResult =
        gateway.send(kind, idempotencyKey, payloadJson)
}

/**
 * UUID fixo da visita: a mesma chave no mesmo aparelho da sempre o mesmo ID (o
 * reenvio nao duplica); aparelhos diferentes com a mesma rota dao IDs diferentes.
 */
internal fun visitIdFor(deviceUid: String, idempotencyKey: String): String =
    UUID.nameUUIDFromBytes("$deviceUid|$idempotencyKey".toByteArray(Charsets.UTF_8)).toString()
