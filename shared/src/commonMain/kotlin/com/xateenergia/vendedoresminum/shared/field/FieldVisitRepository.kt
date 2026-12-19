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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
 * envio com uma chave por parada. Se o app cair entre gravar a etapa e entrar
 * na fila, [repairOutbox] (chamado na abertura) coloca o que faltou.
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
    }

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
        val outboxById = outbox.associateBy { it.stopId }
        stops.map { entity ->
            val queued = outboxById[entity.stopId]
            FieldStopState(
                stop = entity.toRouteStop(),
                progress = progressById[entity.stopId]?.toProgress() ?: StopProgress(),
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
        if (progressOf(routeId, stopId).phase.isFinal) return@withLock PhotoResult.StopClosed
        if (photoDao.getForStop(routeId, stopId).size >= MAX_PHOTOS) return@withLock PhotoResult.LimitReached
        val id = newId()
        photoDao.insert(VisitPhotoEntity(id, routeId, stopId, filePath, now()))
        PhotoResult.Added(id)
    }

    /**
     * Tira a foto da visita. Depois do check-out a foto ja esta no registro da
     * fila e nao sai mais: devolve false e o arquivo deve ficar no aparelho.
     */
    suspend fun removePhoto(photoId: String): Boolean = writeLock.withLock {
        val photo = photoDao.get(photoId) ?: return@withLock false
        if (progressOf(photo.routeId, photo.stopId).phase.isFinal) return@withLock false
        photoDao.delete(photoId)
        true
    }

    fun observePhotos(routeId: String, stopId: String): Flow<List<VisitPhotoEntity>> =
        photoDao.observeForStop(routeId, stopId)

    /** Coloca na fila as paradas encerradas que ficaram de fora. Devolve quantas entraram. */
    suspend fun repairOutbox(): Int = writeLock.withLock {
        var added = 0
        progressDao.getByPhases(FINAL_PHASES).forEach { entity ->
            if (outboxDao.get(VisitRecord.keyFor(entity.routeId, entity.stopId)) == null) {
                enqueueClosedVisit(entity.routeId, entity.stopId, entity.toProgress())
                added++
            }
        }
        added
    }

    private suspend fun enqueueClosedVisit(routeId: String, stopId: String, progress: StopProgress) {
        val photoIds = photoDao.getForStop(routeId, stopId).map { it.id }
        val record = VisitRecord.from(routeId, stopId, progress, photoIds) ?: return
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
    consumptionKwh = consumptionKwh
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
    consumptionKwh = consumptionKwh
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
    updatedAtMillis = updatedAt
)

internal fun StopProgressEntity.toProgress() = StopProgress(
    phase = StopPhase.entries.firstOrNull { it.wireValue == phase } ?: StopPhase.PENDING,
    checkInAtMillis = checkInAtMillis,
    checkOutAtMillis = checkOutAtMillis,
    feedback = feedback,
    reason = StopReason.fromWire(reason),
    reasonNote = reasonNote,
    closedAtMillis = closedAtMillis
)
