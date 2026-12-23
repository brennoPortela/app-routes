package com.xateenergia.vendedoresminum.backend.visita

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable

/** Corpo de `POST /visitas/{visitId}/comentario`, como o app envia. */
@Serializable
data class VisitCommentRequest(
    val visitId: String,
    /** ID do cliente no Odoo, que e o ID do lead (`crm.lead`). Null: cliente sem vinculo. */
    val clienteId: Long? = null,
    val vendedor: String,
    /** Data e hora da visita, ISO-8601 com fuso. Ex.: `2026-12-23T14:05:00-03:00`. */
    val dataHora: String,
    val comentario: String
)

/** Comentario de visita ja validado. */
data class VisitComment(
    val visitId: String,
    val clienteId: Long?,
    val vendedor: String,
    val dataHora: Instant,
    val comentario: String
) {
    /** Mesmo conteudo de visita: o nome do vendedor pode mudar entre reenvios. */
    fun sameVisitAs(other: VisitComment): Boolean =
        visitId == other.visitId &&
            clienteId == other.clienteId &&
            dataHora == other.dataHora &&
            comentario == other.comentario
}

sealed interface Validation {
    data class Valid(val comment: VisitComment) : Validation
    data class Invalid(val reason: String) : Validation
}

private val VISIT_ID = Regex("^[A-Za-z0-9-]{8,64}$")
const val MAX_VENDEDOR = 120

fun VisitCommentRequest.validate(pathVisitId: String, now: Instant = Instant.now()): Validation {
    if (!VISIT_ID.matches(pathVisitId)) return Validation.Invalid("visitId inválido")
    if (visitId != pathVisitId) return Validation.Invalid("visitId do corpo diferente do endereço")
    if (clienteId != null && clienteId <= 0) return Validation.Invalid("clienteId inválido")
    val seller = NoteFormatter.plain(vendedor, MAX_VENDEDOR)
    if (seller.isEmpty()) return Validation.Invalid("vendedor vazio")
    val comment = NoteFormatter.plain(comentario, NoteFormatter.MAX_COMMENT)
    if (comment.isEmpty()) return Validation.Invalid("comentário vazio")
    val at = try {
        OffsetDateTime.parse(dataHora).toInstant()
    } catch (e: DateTimeParseException) {
        return Validation.Invalid("dataHora inválida (use ISO-8601 com fuso)")
    }
    if (at.isAfter(now.plusSeconds(MAX_CLOCK_SKEW_SECONDS))) {
        return Validation.Invalid("dataHora no futuro")
    }
    return Validation.Valid(VisitComment(visitId, clienteId, seller, at, comment))
}

/** Relogio do celular pode estar adiantado: aceita ate 1 dia. */
private const val MAX_CLOCK_SKEW_SECONDS = 24L * 60 * 60

enum class SendStatus {
    /** Na fila do backend, enviando ou esperando a proxima tentativa. */
    PENDENTE,
    /** Nota postada no Odoo. */
    ENVIADO,
    /** ODOO_POSTAR_NOTAS=false: login e cliente conferidos, nota nao postada. */
    SIMULADO,
    /** Falhou. Com [VisitCommentRecord.temporary], volta sozinho quando o app reenviar. */
    ERRO,
    /** Cliente sem ID do Odoo: nada a enviar ate o vinculo existir. */
    PENDENTE_VINCULO
}

data class VisitCommentRecord(
    val comment: VisitComment,
    val status: SendStatus,
    val attempts: Int = 0,
    val odooMessageId: Long? = null,
    val error: String? = null,
    /** Erro passageiro (rede, Odoo fora): um reenvio do app tenta de novo. */
    val temporary: Boolean = false,
    val updatedAt: Instant
) {
    val visitId: String get() = comment.visitId
}

/** Resposta da API para o app. */
@Serializable
data class VisitCommentResponse(
    val visitId: String,
    val status: String,
    val tentativas: Int,
    val odooMessageId: Long? = null,
    val erro: String? = null,
    val temporario: Boolean = false,
    val atualizadoEm: String
) {
    companion object {
        fun from(record: VisitCommentRecord) = VisitCommentResponse(
            visitId = record.visitId,
            status = record.status.name,
            tentativas = record.attempts,
            odooMessageId = record.odooMessageId,
            erro = record.error,
            temporario = record.temporary,
            atualizadoEm = record.updatedAt.toString()
        )
    }
}

@Serializable
data class ErrorResponse(val erro: String)
