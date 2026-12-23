package com.xateenergia.vendedoresminum.backend.visita

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Onde o backend guarda cada comentario por visitId: status, tentativas e o ID
 * da nota no Odoo. E isso que torna o envio idempotente.
 */
interface VisitCommentStore {
    /** Grava se o visitId ainda nao existe. Devolve o registro guardado e se foi criado agora. */
    suspend fun insertIfAbsent(record: VisitCommentRecord): Pair<VisitCommentRecord, Boolean>

    suspend fun get(visitId: String): VisitCommentRecord?

    /** Altera o registro de forma atomica. Null se o visitId nao existe. */
    suspend fun update(visitId: String, change: (VisitCommentRecord) -> VisitCommentRecord): VisitCommentRecord?

    suspend fun all(): List<VisitCommentRecord>
}

/**
 * Guarda na memoria: serve para a fase de teste, com uma instancia so.
 * Se o backend reiniciar, a lista some; o app reenvia o que nao viu
 * confirmado, e a busca pelo codigo da visita no Odoo evita a nota duplicada.
 * Em producao, trocar por uma tabela no Cloud SQL.
 */
class InMemoryVisitCommentStore : VisitCommentStore {
    private val records = ConcurrentHashMap<String, VisitCommentRecord>()
    private val lock = Mutex()

    override suspend fun insertIfAbsent(record: VisitCommentRecord): Pair<VisitCommentRecord, Boolean> =
        lock.withLock {
            val existing = records[record.visitId]
            if (existing != null) {
                existing to false
            } else {
                records[record.visitId] = record
                record to true
            }
        }

    override suspend fun get(visitId: String): VisitCommentRecord? = records[visitId]

    override suspend fun update(
        visitId: String,
        change: (VisitCommentRecord) -> VisitCommentRecord
    ): VisitCommentRecord? = lock.withLock {
        records[visitId]?.let(change)?.also { records[visitId] = it }
    }

    override suspend fun all(): List<VisitCommentRecord> =
        records.values.sortedByDescending { it.updatedAt }
}
