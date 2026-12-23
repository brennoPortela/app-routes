package com.xateenergia.vendedoresminum.shared.field.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FieldStopDao {
    @Upsert
    suspend fun upsertAll(stops: List<FieldStopEntity>)

    @Query("SELECT * FROM field_stops WHERE routeId = :routeId ORDER BY position, stopId")
    fun observeRoute(routeId: String): Flow<List<FieldStopEntity>>

    @Query("SELECT * FROM field_stops WHERE routeId = :routeId ORDER BY position, stopId")
    suspend fun getRoute(routeId: String): List<FieldStopEntity>
}

@Dao
interface StopProgressDao {
    @Upsert
    suspend fun upsert(progress: StopProgressEntity)

    @Query("SELECT * FROM stop_progress WHERE routeId = :routeId AND stopId = :stopId")
    suspend fun get(routeId: String, stopId: String): StopProgressEntity?

    @Query("SELECT * FROM stop_progress WHERE routeId = :routeId")
    fun observeRoute(routeId: String): Flow<List<StopProgressEntity>>

    @Query("SELECT * FROM stop_progress WHERE routeId = :routeId")
    suspend fun getRoute(routeId: String): List<StopProgressEntity>

    @Query("SELECT * FROM stop_progress WHERE phase IN (:phases)")
    suspend fun getByPhases(phases: List<String>): List<StopProgressEntity>
}

@Dao
interface VisitDraftDao {
    @Upsert
    suspend fun upsert(draft: VisitDraftEntity)

    @Query("SELECT * FROM visit_drafts WHERE routeId = :routeId AND stopId = :stopId")
    suspend fun get(routeId: String, stopId: String): VisitDraftEntity?

    @Query("SELECT * FROM visit_drafts WHERE routeId = :routeId")
    fun observeRoute(routeId: String): Flow<List<VisitDraftEntity>>

    @Query("DELETE FROM visit_drafts WHERE routeId = :routeId AND stopId = :stopId")
    suspend fun delete(routeId: String, stopId: String)
}

@Dao
interface VisitPhotoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(photo: VisitPhotoEntity)

    /** Fotos de uma tentativa da parada (o retorno ao cliente ausente comeca sem fotos). */
    @Query(
        "SELECT * FROM visit_photos WHERE routeId = :routeId AND stopId = :stopId AND attempt = :attempt " +
            "ORDER BY createdAtMillis, id"
    )
    suspend fun getForAttempt(routeId: String, stopId: String, attempt: Int): List<VisitPhotoEntity>

    @Query(
        "SELECT * FROM visit_photos WHERE routeId = :routeId AND stopId = :stopId AND attempt = :attempt " +
            "ORDER BY createdAtMillis, id"
    )
    fun observeForAttempt(routeId: String, stopId: String, attempt: Int): Flow<List<VisitPhotoEntity>>

    @Query("SELECT * FROM visit_photos WHERE id = :photoId")
    suspend fun get(photoId: String): VisitPhotoEntity?

    @Query("DELETE FROM visit_photos WHERE id = :photoId")
    suspend fun delete(photoId: String)
}

@Dao
interface OutboxDao {
    /** Item repetido (mesma chave) e ignorado: e isso que torna o envio idempotente. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(item: OutboxEntity)

    @Query("SELECT * FROM outbox WHERE id = :id")
    suspend fun get(id: String): OutboxEntity?

    @Query("SELECT * FROM outbox WHERE status = :status ORDER BY attempts, createdAtMillis, id LIMIT :limit")
    suspend fun getByStatus(status: String, limit: Int): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE routeId = :routeId")
    fun observeRoute(routeId: String): Flow<List<OutboxEntity>>

    @Query("SELECT COUNT(*) FROM outbox WHERE status = :status")
    fun observeCount(status: String): Flow<Int>

    @Query(
        "UPDATE outbox SET status = :status, sentAtMillis = :atMillis, updatedAtMillis = :atMillis, " +
            "lastError = NULL WHERE id = :id"
    )
    suspend fun markSent(id: String, status: String, atMillis: Long)

    @Query(
        "UPDATE outbox SET attempts = attempts + 1, lastError = :error, updatedAtMillis = :atMillis " +
            "WHERE id = :id"
    )
    suspend fun markFailed(id: String, error: String, atMillis: Long)

    /** Tira o item da fila sem ter sido enviado (recusado, sem vinculo, so conferido). */
    @Query(
        "UPDATE outbox SET status = :status, attempts = attempts + 1, lastError = :error, " +
            "updatedAtMillis = :atMillis WHERE id = :id"
    )
    suspend fun markStopped(id: String, status: String, error: String?, atMillis: Long)

    /** Devolve a fila todos os itens numa situacao. Retorna quantos voltaram. */
    @Query("UPDATE outbox SET status = :to, attempts = 0, updatedAtMillis = :atMillis WHERE status = :from")
    suspend fun requeueAll(from: String, to: String, atMillis: Long): Int

    /** O mesmo, so para uma parada. */
    @Query(
        "UPDATE outbox SET status = :to, attempts = 0, updatedAtMillis = :atMillis " +
            "WHERE status = :from AND routeId = :routeId AND stopId = :stopId"
    )
    suspend fun requeueStop(routeId: String, stopId: String, from: String, to: String, atMillis: Long): Int

    /** Erro mais recente entre os itens que ainda nao sairam. */
    @Query(
        "SELECT lastError FROM outbox WHERE status IN (:statuses) AND lastError IS NOT NULL " +
            "ORDER BY updatedAtMillis DESC LIMIT 1"
    )
    fun observeLastError(statuses: List<String>): Flow<String?>
}
