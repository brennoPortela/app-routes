package com.xateenergia.vendedoresminum.backend.visita

import com.xateenergia.vendedoresminum.backend.odoo.OdooClient
import com.xateenergia.vendedoresminum.backend.odoo.OdooException
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.slf4j.LoggerFactory

/**
 * Recebe o comentario do app, guarda por visitId e posta a nota no Odoo em
 * segundo plano.
 *
 * - Idempotente: o mesmo visitId nunca gera duas notas. O app pode reenviar
 *   quantas vezes quiser; o reenvio so devolve o status atual.
 * - Rede, timeout, 429 e 5xx: tenta de novo com espera crescente. Esgotadas as
 *   tentativas, fica ERRO temporario e o proximo reenvio do app tenta de novo.
 * - Chave recusada, sem permissao, cliente inexistente, erro de dados: ERRO
 *   definitivo, sem nova tentativa sozinha. Corrigida a causa, use [reprocess].
 * - Antes de postar, sempre procura no Odoo uma nota com o codigo da visita e,
 *   se achar, usa a que ja existe. Vale tambem no primeiro envio: se o backend
 *   reiniciou (a lista fica na memoria), ele nao sabe que ja postou, e o
 *   reenvio do app chega como se fosse novo.
 */
class VisitCommentService(
    private val odoo: OdooClient,
    private val store: VisitCommentStore,
    private val scope: CoroutineScope,
    private val postNotes: Boolean,
    private val clock: Clock = Clock.systemUTC(),
    private val maxAttemptsPerRound: Int = 6,
    private val backoff: (attempt: Int) -> Duration = { defaultBackoff(it) },
    /** Quanto o POST espera pelo primeiro envio antes de responder PENDENTE. */
    private val quickWait: Duration = 3.seconds
) {
    private val log = LoggerFactory.getLogger(VisitCommentService::class.java)
    private val running = ConcurrentHashMap<String, Job>()

    sealed interface SubmitResult {
        val record: VisitCommentRecord

        data class Accepted(override val record: VisitCommentRecord) : SubmitResult

        /** O visitId ja existe com outro conteudo: nada muda. */
        data class Conflict(override val record: VisitCommentRecord) : SubmitResult
    }

    suspend fun submit(comment: VisitComment): SubmitResult {
        val initial = VisitCommentRecord(
            comment = comment,
            status = if (comment.clienteId == null) SendStatus.PENDENTE_VINCULO else SendStatus.PENDENTE,
            updatedAt = clock.instant()
        )
        val (stored, created) = store.insertIfAbsent(initial)
        if (created) {
            if (stored.status == SendStatus.PENDENTE_VINCULO) {
                log.warn("Visita {}: cliente sem ID do Odoo, envio pendente de vinculo", comment.visitId)
                return SubmitResult.Accepted(stored)
            }
            log.info("Visita {}: comentario recebido ({} caracteres)", comment.visitId, comment.comentario.length)
            return SubmitResult.Accepted(runNow(comment.visitId))
        }

        // Sem vinculo antes, com o ID do cliente agora: passa a enviar.
        if (stored.status == SendStatus.PENDENTE_VINCULO && comment.clienteId != null &&
            stored.comment.copy(clienteId = comment.clienteId).sameVisitAs(comment)
        ) {
            store.update(comment.visitId) {
                it.copy(comment = comment, status = SendStatus.PENDENTE, updatedAt = clock.instant())
            }
            log.info("Visita {}: vinculo com o cliente {} recebido", comment.visitId, comment.clienteId)
            return SubmitResult.Accepted(runNow(comment.visitId))
        }

        if (!stored.comment.sameVisitAs(comment)) {
            log.warn("Visita {}: reenvio com conteúdo diferente recusado", comment.visitId)
            return SubmitResult.Conflict(stored)
        }

        return when {
            stored.status == SendStatus.PENDENTE -> SubmitResult.Accepted(runNow(comment.visitId))
            stored.status == SendStatus.ERRO && stored.temporary -> {
                store.update(comment.visitId) {
                    it.copy(status = SendStatus.PENDENTE, updatedAt = clock.instant())
                }
                SubmitResult.Accepted(runNow(comment.visitId))
            }
            else -> SubmitResult.Accepted(stored)
        }
    }

    suspend fun get(visitId: String): VisitCommentRecord? = store.get(visitId)

    suspend fun list(status: SendStatus?): List<VisitCommentRecord> =
        store.all().filter { status == null || it.status == status }

    /** Tenta de novo uma visita com ERRO (definitivo ou nao), depois de corrigida a causa. */
    suspend fun reprocess(visitId: String): VisitCommentRecord? {
        val record = store.get(visitId) ?: return null
        if (record.status != SendStatus.ERRO) return record
        store.update(visitId) {
            it.copy(status = SendStatus.PENDENTE, error = null, temporary = false, updatedAt = clock.instant())
        }
        log.info("Visita {}: reprocessamento pedido", visitId)
        return runNow(visitId)
    }

    /** Garante um envio em andamento e espera um pouco pelo resultado. */
    private suspend fun runNow(visitId: String): VisitCommentRecord {
        val job = ensureRunning(visitId)
        withTimeoutOrNull(quickWait) { job.join() }
        return checkNotNull(store.get(visitId))
    }

    private fun ensureRunning(visitId: String): Job = synchronized(running) {
        running[visitId]?.takeIf { it.isActive }?.let { return it }
        val job = scope.launch(start = CoroutineStart.LAZY) { deliver(visitId) }
        running[visitId] = job
        job.invokeOnCompletion { running.remove(visitId, job) }
        job.start()
        job
    }

    private suspend fun deliver(visitId: String) {
        var round = 0
        while (true) {
            val record = store.get(visitId) ?: return
            if (record.status != SendStatus.PENDENTE) return
            round++
            val outcome = attempt(record)
            val now = clock.instant()
            when (outcome) {
                is Outcome.Sent -> {
                    store.update(visitId) {
                        it.copy(
                            status = SendStatus.ENVIADO,
                            attempts = it.attempts + 1,
                            odooMessageId = outcome.messageId,
                            error = null,
                            temporary = false,
                            updatedAt = now
                        )
                    }
                    log.info("Visita {}: nota postada no Odoo (mensagem {})", visitId, outcome.messageId)
                    return
                }
                Outcome.Simulated -> {
                    store.update(visitId) {
                        it.copy(
                            status = SendStatus.SIMULADO,
                            attempts = it.attempts + 1,
                            error = null,
                            temporary = false,
                            updatedAt = now
                        )
                    }
                    log.info("Visita {}: conferida no Odoo, nota não postada (ODOO_POSTAR_NOTAS=false)", visitId)
                    return
                }
                is Outcome.Failed -> {
                    val exhausted = outcome.retryable && round >= maxAttemptsPerRound
                    val giveUp = !outcome.retryable || exhausted
                    val message = if (exhausted) "${outcome.message} (tentativas esgotadas)" else outcome.message
                    store.update(visitId) {
                        it.copy(
                            status = if (giveUp) SendStatus.ERRO else SendStatus.PENDENTE,
                            attempts = it.attempts + 1,
                            error = message,
                            temporary = outcome.retryable,
                            updatedAt = now
                        )
                    }
                    log.warn("Visita {}: falha no envio (tentativa {}): {}", visitId, round, message)
                    if (giveUp) return
                    delay(backoff(round))
                }
            }
        }
    }

    private suspend fun attempt(record: VisitCommentRecord): Outcome {
        val leadId = record.comment.clienteId
            ?: return Outcome.Failed(retryable = false, message = "Cliente sem ID do Odoo")
        return try {
            odoo.findLead(leadId)
                ?: return Outcome.Failed(retryable = false, message = "Lead $leadId não encontrado no Odoo")
            if (!postNotes) return Outcome.Simulated
            odoo.findMessageContaining(LEAD_MODEL, leadId, record.visitId)
                ?.let { return Outcome.Sent(it) }
            Outcome.Sent(odoo.postNote(LEAD_MODEL, leadId, NoteFormatter.format(record.comment)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: OdooException) {
            Outcome.Failed(retryable = e.retryable, message = e.message ?: e.kind.name)
        } catch (e: Exception) {
            log.error("Visita {}: erro inesperado no envio", record.visitId, e)
            Outcome.Failed(retryable = true, message = "Erro inesperado (${e::class.simpleName})")
        }
    }

    private sealed interface Outcome {
        data class Sent(val messageId: Long) : Outcome
        data object Simulated : Outcome
        data class Failed(val retryable: Boolean, val message: String) : Outcome
    }

    companion object {
        /** O ID do cliente no app e o ID do lead: a nota vai para o historico do lead. */
        const val LEAD_MODEL = "crm.lead"

        /** 2 s, 4 s, 8 s, 16 s, 32 s, no maximo 60 s. */
        fun defaultBackoff(attempt: Int): Duration =
            min(60L, 1L shl min(attempt, 6)).seconds
    }
}
