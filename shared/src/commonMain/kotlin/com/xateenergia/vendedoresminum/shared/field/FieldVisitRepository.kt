package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.field.db.FieldStopDao
import com.xateenergia.vendedoresminum.shared.field.db.FieldStopEntity
import com.xateenergia.vendedoresminum.shared.field.db.OutboxDao
import com.xateenergia.vendedoresminum.shared.field.db.OutboxEntity
import com.xateenergia.vendedoresminum.shared.field.db.StopProgressDao
import com.xateenergia.vendedoresminum.shared.field.db.StopProgressEntity
import com.xateenergia.vendedoresminum.shared.field.db.VisitDraftDao
import com.xateenergia.vendedoresminum.shared.field.db.VisitDraftEntity
import com.xateenergia.vendedoresminum.shared.field.db.VisitPhotoDao
import com.xateenergia.vendedoresminum.shared.field.db.VisitPhotoEntity
import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopEvent
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopProgress
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import com.xateenergia.vendedoresminum.shared.visit.StopTransition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Uma parada como a tela precisa: dados, etapa e situacao do envio. */
data class FieldStopState(
    val stop: RouteStop,
    val progress: StopProgress,
    val sync: StopSyncState?
)

sealed interface PhotoResult {
    data class Added(val photoId: String) : PhotoResult
    data object LimitReached : PhotoResult
    data object StopClosed : PhotoResult
}

/**
 * Guarda o trabalho de campo no aparelho seguindo as regras de [StopProgress].
 *
 * Ao encerrar uma parada (visitada ou ausente), o resultado entra na fila de
 * envio com uma chave por tentativa (ver [VisitRecord.keyFor]). Se o app cair
 * entre gravar a etapa e entrar na fila, [repairOutbox] (chamado na abertura) coloca o que faltou.
 */
class FieldVisitRepository(
    private val stopDao: FieldStopDao,
    private val progressDao: StopProgressDao,
    private val draftDao: VisitDraftDao,
    private val photoDao: VisitPhotoDao,
    private val outboxDao: OutboxDao,
    private val now: () -> Long,
    private val newId: () -> String,
    /** Avisa quem agenda o envio (WorkManager) que ha item novo na fila. */
    private val onOutboxChanged: () -> Unit = {}
) {
    /**
     * Ler a etapa, decidir e gravar acontece de uma vez so. Sem isso, dois toques
     * rapidos em check-in leem PENDING juntos e o segundo zera o cronometro; e
     * duas fotos ao mesmo tempo passam do limite de 3.
     */
    private val writeLock = Mutex()

    suspend fun importRoute(routeId: String, stops: List<RouteStop>) {
        stopDao.upsertAll(stops.map { it.toEntity(routeId) })
        // Visita que esperava o vinculo com o Odoo: com o ID do lead, volta para a fila.
        val requeued = stops.filter { it.odooLeadId != null }.sumOf { stop ->
            outboxDao.requeueStop(
                routeId = routeId,
                stopId = stop.id,
                from = OutboxStatus.UNLINKED.wireValue,
                to = OutboxStatus.PENDING.wireValue,
                atMillis = now()
            )
        }
        if (requeued > 0) onOutboxChanged()
    }

    /** ID do lead no Odoo guardado na parada. */
    suspend fun leadIdOf(routeId: String, stopId: String): Long? =
        stopDao.getRoute(routeId).firstOrNull { it.stopId == stopId }?.odooLeadId

    fun observeOutboxSummary(): Flow<OutboxSummary> = combine(
        outboxDao.observeCount(OutboxStatus.PENDING.wireValue),
        outboxDao.observeCount(OutboxStatus.REJECTED.wireValue),
        outboxDao.observeCount(OutboxStatus.UNLINKED.wireValue),
        outboxDao.observeLastError(listOf(OutboxStatus.PENDING.wireValue, OutboxStatus.REJECTED.wireValue))
    ) { pending, rejected, unlinked, lastError -> OutboxSummary(pending, rejected, unlinked, lastError) }

    /** Devolve as visitas recusadas para a fila, depois de corrigida a causa. */
    suspend fun retryRejected(): Int = outboxDao.requeueAll(
        from = OutboxStatus.REJECTED.wireValue,
        to = OutboxStatus.PENDING.wireValue,
        atMillis = now()
    )

    /** A parada ja esta guardada? Quem so precisa garantir a parada nao apaga os dados dela. */
    suspend fun hasStop(routeId: String, stopId: String): Boolean =
        stopDao.getRoute(routeId).any { it.stopId == stopId }

    fun observeRoute(routeId: String): Flow<List<FieldStopState>> = combine(
        stopDao.observeRoute(routeId),
        progressDao.observeRoute(routeId),
        draftDao.observeRoute(routeId),
        outboxDao.observeRoute(routeId)
    ) { stops, progress, drafts, outbox ->
        val progressById = progress.associateBy { it.stopId }
        val draftIds = drafts.filter { it.hasContent() }.map { it.stopId }.toSet()
        val outboxById = outbox.associateBy { it.id }
        val outboxByStop = outbox.groupBy { it.stopId }
        stops.map { entity ->
            val stopProgress = progressById[entity.stopId]?.toProgress() ?: StopProgress()
            // A situacao do envio e a da tentativa atual. Numa nova tentativa ainda
            // aberta, mostra o que sobrou de tentativas anteriores sem enviar.
            val queued = outboxById[VisitRecord.keyFor(routeId, entity.stopId, stopProgress.attempt)]
                ?: outboxByStop[entity.stopId].orEmpty()
                    .filter { OutboxStatus.fromWire(it.status)?.isDone != true }
                    .maxByOrNull { it.createdAtMillis }
            FieldStopState(
                stop = entity.toRouteStop(),
                progress = stopProgress,
                sync = StopSyncState.of(
                    outboxStatus = OutboxStatus.fromWire(queued?.status),
                    hasDraft = entity.stopId in draftIds,
                    attempts = queued?.attempts ?: 0
                )
            )
        }
    }

    suspend fun progressOf(routeId: String, stopId: String): StopProgress =
        progressDao.get(routeId, stopId)?.toProgress() ?: StopProgress()

    /** Aplica o evento; grava so quando algo muda. Toque repetido nao grava nada. */
    suspend fun apply(routeId: String, stopId: String, event: StopEvent): StopTransition = writeLock.withLock {
        val transition = progressOf(routeId, stopId).apply(event)
        if (transition is StopTransition.Changed) {
            val updated = transition.progress
            progressDao.upsert(updated.toEntity(routeId, stopId, now()))
            if (updated.phase.isFinal) {
                enqueueClosedVisit(routeId, stopId, updated)
                draftDao.delete(routeId, stopId)
            }
        }
        transition
    }

    /** Autosave do rascunho. Parada encerrada nao tem mais rascunho. */
    suspend fun saveDraft(
        routeId: String,
        stopId: String,
        feedback: String,
        reason: StopReason? = null,
        reasonNote: String? = null
    ): Boolean = writeLock.withLock {
        if (progressOf(routeId, stopId).phase.isFinal) return@withLock false
        draftDao.upsert(
            VisitDraftEntity(
                routeId = routeId,
                stopId = stopId,
                feedback = feedback,
                reason = reason?.wireValue,
                reasonNote = reasonNote,
                updatedAtMillis = now()
            )
        )
        true
    }

    suspend fun draftOf(routeId: String, stopId: String): VisitDraftEntity? = draftDao.get(routeId, stopId)

    suspend fun addPhoto(routeId: String, stopId: String, filePath: String): PhotoResult = writeLock.withLock {
        val current = progressOf(routeId, stopId)
        if (current.phase.isFinal) return@withLock PhotoResult.StopClosed
        val attempt = current.attempt
        if (photoDao.getForAttempt(routeId, stopId, attempt).size >= MAX_PHOTOS) {
            return@withLock PhotoResult.LimitReached
        }
        val id = newId()
        photoDao.insert(VisitPhotoEntity(id, routeId, stopId, filePath, now(), attempt))
        PhotoResult.Added(id)
    }

    /**
     * Tira a foto da visita. Depois do check-out a foto ja esta no registro da
     * fila e nao sai mais: devolve false e o arquivo deve ficar no aparelho.
     */
    suspend fun removePhoto(photoId: String): Boolean = writeLock.withLock {
        val photo = photoDao.get(photoId) ?: return@withLock false
        val current = progressOf(photo.routeId, photo.stopId)
        // Foto de tentativa anterior ja esta no registro dela na fila.
        if (current.phase.isFinal || photo.attempt != current.attempt) return@withLock false
        photoDao.delete(photoId)
        true
    }

    /** Fotos da tentativa atual: ao voltar a um cliente ausente, a lista recomeca vazia. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePhotos(routeId: String, stopId: String): Flow<List<VisitPhotoEntity>> =
        progressDao.observeRoute(routeId)
            .map { rows -> rows.firstOrNull { it.stopId == stopId }?.attempt ?: 1 }
            .distinctUntilChanged()
            .flatMapLatest { attempt -> photoDao.observeForAttempt(routeId, stopId, attempt) }

    /** Coloca na fila as paradas encerradas que ficaram de fora. Devolve quantas entraram. */
    suspend fun repairOutbox(): Int = writeLock.withLock {
        var added = 0
        progressDao.getByPhases(FINAL_PHASES).forEach { entity ->
            if (outboxDao.get(VisitRecord.keyFor(entity.routeId, entity.stopId, entity.attempt)) == null) {
                enqueueClosedVisit(entity.routeId, entity.stopId, entity.toProgress())
                added++
            }
        }
        added
    }

    private suspend fun enqueueClosedVisit(routeId: String, stopId: String, progress: StopProgress) {
        val photoIds = photoDao.getForAttempt(routeId, stopId, progress.attempt).map { it.id }
        val record = VisitRecord.from(routeId, stopId, progress, photoIds, leadIdOf(routeId, stopId)) ?: return
        val at = now()
        outboxDao.enqueue(
            OutboxEntity(
                id = record.recordId,
                kind = VisitRecord.KIND,
                routeId = routeId,
                stopId = stopId,
                payloadJson = record.toJson(),
                status = OutboxStatus.PENDING.wireValue,
                createdAtMillis = at,
                updatedAtMillis = at
            )
        )
        onOutboxChanged()
    }

    companion object {
        const val MAX_PHOTOS = 3
        private val FINAL_PHASES = StopPhase.entries.filter { it.isFinal }.map { it.wireValue }
    }
}

private fun VisitDraftEntity.hasContent(): Boolean =
    feedback.isNotBlank() || reason != null || !reasonNote.isNullOrBlank()

internal fun RouteStop.toEntity(routeId: String) = FieldStopEntity(
    routeId = routeId,
    stopId = id,
    position = order,
    latitude = coordinate.latitude,
    longitude = coordinate.longitude,
    customerName = customerName,
    address = address,
    phone = phone,
    reference = reference,
    meterCode = meterCode,
    consumptionKwh = consumptionKwh,
    odooLeadId = odooLeadId
)

internal fun FieldStopEntity.toRouteStop() = RouteStop(
    id = stopId,
    order = position,
    coordinate = Coordinate(latitude, longitude),
    customerName = customerName,
    address = address,
    phone = phone,
    reference = reference,
    meterCode = meterCode,
    consumptionKwh = consumptionKwh,
    odooLeadId = odooLeadId
)

internal fun StopProgress.toEntity(routeId: String, stopId: String, updatedAt: Long) = StopProgressEntity(
    routeId = routeId,
    stopId = stopId,
    phase = phase.wireValue,
    checkInAtMillis = checkInAtMillis,
    checkOutAtMillis = checkOutAtMillis,
    feedback = feedback,
    reason = reason?.wireValue,
    reasonNote = reasonNote,
    closedAtMillis = closedAtMillis,
    updatedAtMillis = updatedAt,
    attempt = attempt
)

internal fun StopProgressEntity.toProgress() = StopProgress(
    phase = StopPhase.entries.firstOrNull { it.wireValue == phase } ?: StopPhase.PENDING,
    checkInAtMillis = checkInAtMillis,
    checkOutAtMillis = checkOutAtMillis,
    feedback = feedback,
    reason = StopReason.fromWire(reason),
    reasonNote = reasonNote,
    closedAtMillis = closedAtMillis,
    attempt = attempt.coerceAtLeast(1)
)
