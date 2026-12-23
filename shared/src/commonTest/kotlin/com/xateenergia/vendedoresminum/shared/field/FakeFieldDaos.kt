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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** DAOs em memoria com o mesmo comportamento das consultas do Room. */
class FakeStopDao : FieldStopDao {
    val rows = MutableStateFlow<Map<Pair<String, String>, FieldStopEntity>>(emptyMap())
    override suspend fun upsertAll(stops: List<FieldStopEntity>) {
        rows.value = rows.value + stops.associateBy { it.routeId to it.stopId }
    }
    override fun observeRoute(routeId: String): Flow<List<FieldStopEntity>> =
        rows.map { all -> all.values.filter { it.routeId == routeId }.sortedBy { it.position } }
    override suspend fun getRoute(routeId: String) =
        rows.value.values.filter { it.routeId == routeId }.sortedBy { it.position }
}

class FakeProgressDao : StopProgressDao {
    val rows = MutableStateFlow<Map<Pair<String, String>, StopProgressEntity>>(emptyMap())
    var writes = 0
    override suspend fun upsert(progress: StopProgressEntity) {
        writes++
        rows.value = rows.value + ((progress.routeId to progress.stopId) to progress)
    }
    override suspend fun get(routeId: String, stopId: String) = rows.value[routeId to stopId]
    override fun observeRoute(routeId: String) = rows.map { all -> all.values.filter { it.routeId == routeId } }
    override suspend fun getRoute(routeId: String) = rows.value.values.filter { it.routeId == routeId }
    override suspend fun getByPhases(phases: List<String>) = rows.value.values.filter { it.phase in phases }
}

class FakeDraftDao : VisitDraftDao {
    val rows = MutableStateFlow<Map<Pair<String, String>, VisitDraftEntity>>(emptyMap())
    override suspend fun upsert(draft: VisitDraftEntity) {
        rows.value = rows.value + ((draft.routeId to draft.stopId) to draft)
    }
    override suspend fun get(routeId: String, stopId: String) = rows.value[routeId to stopId]
    override fun observeRoute(routeId: String) = rows.map { all -> all.values.filter { it.routeId == routeId } }
    override suspend fun delete(routeId: String, stopId: String) {
        rows.value = rows.value - (routeId to stopId)
    }
}

class FakePhotoDao : VisitPhotoDao {
    val rows = MutableStateFlow<List<VisitPhotoEntity>>(emptyList())
    override suspend fun insert(photo: VisitPhotoEntity) {
        if (rows.value.none { it.id == photo.id }) rows.value = rows.value + photo
    }
    override suspend fun getForAttempt(routeId: String, stopId: String, attempt: Int) =
        rows.value.filter { it.routeId == routeId && it.stopId == stopId && it.attempt == attempt }
            .sortedBy { it.createdAtMillis }
    override suspend fun get(photoId: String) = rows.value.firstOrNull { it.id == photoId }
    override fun observeForAttempt(routeId: String, stopId: String, attempt: Int) =
        rows.map { all -> all.filter { it.routeId == routeId && it.stopId == stopId && it.attempt == attempt } }
    override suspend fun delete(photoId: String) {
        rows.value = rows.value.filterNot { it.id == photoId }
    }
}

class FakeOutboxDao : OutboxDao {
    val rows = MutableStateFlow<Map<String, OutboxEntity>>(emptyMap())
    override suspend fun enqueue(item: OutboxEntity) {
        if (item.id !in rows.value) rows.value = rows.value + (item.id to item)
    }
    override suspend fun get(id: String) = rows.value[id]
    override suspend fun getByStatus(status: String, limit: Int) =
        rows.value.values.filter { it.status == status }
            .sortedWith(compareBy({ it.attempts }, { it.createdAtMillis }, { it.id }))
            .take(limit)
    override fun observeRoute(routeId: String) = rows.map { all -> all.values.filter { it.routeId == routeId } }
    override fun observeCount(status: String) = rows.map { all -> all.values.count { it.status == status } }
    override suspend fun markSent(id: String, status: String, atMillis: Long) {
        val item = rows.value[id] ?: return
        rows.value = rows.value + (id to item.copy(status = status, sentAtMillis = atMillis, updatedAtMillis = atMillis, lastError = null))
    }
    override suspend fun markFailed(id: String, error: String, atMillis: Long) {
        val item = rows.value[id] ?: return
        rows.value = rows.value + (id to item.copy(attempts = item.attempts + 1, lastError = error, updatedAtMillis = atMillis))
    }
    override suspend fun markStopped(id: String, status: String, error: String?, atMillis: Long) {
        val item = rows.value[id] ?: return
        rows.value = rows.value + (
            id to item.copy(status = status, attempts = item.attempts + 1, lastError = error, updatedAtMillis = atMillis)
        )
    }
    override suspend fun requeueAll(from: String, to: String, atMillis: Long) = requeue(to, atMillis) { it.status == from }
    override suspend fun requeueStop(routeId: String, stopId: String, from: String, to: String, atMillis: Long) =
        requeue(to, atMillis) { it.status == from && it.routeId == routeId && it.stopId == stopId }
    override fun observeLastError(statuses: List<String>) = rows.map { all ->
        all.values.filter { it.status in statuses && it.lastError != null }.maxByOrNull { it.updatedAtMillis }?.lastError
    }

    private fun requeue(to: String, atMillis: Long, matches: (OutboxEntity) -> Boolean): Int {
        val found = rows.value.values.filter(matches)
        rows.value = rows.value + found.associate {
            it.id to it.copy(status = to, attempts = 0, updatedAtMillis = atMillis)
        }
        return found.size
    }
}
