package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.visit.StopReason
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Envio de verdade pelo backend. A implementacao fica interna ao modulo comum. */
fun createHttpSyncGateway(
    config: () -> ServerConfig,
    visitIdOf: (idempotencyKey: String) -> String,
    leadIdOf: suspend (routeId: String, stopId: String) -> Long?
): SyncGateway = HttpSyncGateway(
    http = HttpClient {
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
            requestTimeoutMillis = 25_000
        }
    },
    config = config,
    visitIdOf = visitIdOf,
    leadIdOf = leadIdOf
)

/**
 * Manda a visita encerrada para `POST /visitas/{visitId}/comentario` do backend,
 * que posta a nota no lead do Odoo. O app nunca fala com o Odoo.
 *
 * Reenviar e seguro: o backend guarda por visitId e devolve a situacao atual.
 */
internal class HttpSyncGateway(
    private val http: HttpClient,
    private val config: () -> ServerConfig,
    /** Mesmo visitId para a mesma chave, sempre; diferente em cada aparelho. */
    private val visitIdOf: (idempotencyKey: String) -> String,
    /** ID do lead guardado na parada, quando ele chegou depois do check-out. */
    private val leadIdOf: suspend (routeId: String, stopId: String) -> Long?
) : SyncGateway {

    override suspend fun send(kind: String, idempotencyKey: String, payloadJson: String): SendResult {
        if (kind != VisitRecord.KIND) return SendResult.Rejected("Tipo de envio desconhecido")
        val server = config()
        if (!server.isConfigured) return SendResult.Retry("Servidor não configurado")
        if (server.sellerName.isBlank()) return SendResult.Retry("Preencha seu nome em Configurações")
        val record = try {
            VisitRecord.fromJson(payloadJson)
        } catch (e: IllegalArgumentException) {
            return SendResult.Rejected("Registro da visita ilegível")
        }

        val visitId = visitIdOf(idempotencyKey)
        val body = VisitCommentBody(
            visitId = visitId,
            clienteId = (record.odooLeadId ?: leadIdOf(record.routeId, record.stopId))?.takeIf { it > 0 },
            vendedor = server.sellerName.trim(),
            dataHora = Instant.fromEpochMilliseconds(record.checkInAtMillis ?: record.closedAtMillis).toString(),
            comentario = commentOf(record)
        )
        val (status, text) = try {
            val response = http.post("${server.baseUrl}/visitas/$visitId/comentario") {
                header(HttpHeaders.Authorization, "Bearer ${server.accessToken}")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(VisitCommentBody.serializer(), body))
            }
            response.status.value to response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SendResult.Retry("Sem resposta do servidor")
        }

        return when (status) {
            200, 202 -> resultOf(text)
            // O codigo pode ser corrigido em Configuracoes: a visita continua na fila.
            401, 403 -> SendResult.Retry("Código de acesso recusado pelo servidor")
            400 -> SendResult.Rejected(errorOf(text) ?: "O servidor recusou os dados da visita")
            409 -> SendResult.Rejected("O servidor já recebeu esta visita com outro conteúdo")
            else -> SendResult.Retry("Servidor indisponível (HTTP $status)")
        }
    }

    private fun resultOf(text: String): SendResult {
        val answer = parse(text) ?: return SendResult.Retry("Resposta do servidor não reconhecida")
        return when (answer.status) {
            "ENVIADO" -> SendResult.Delivered
            "SIMULADO" -> SendResult.Simulated
            "PENDENTE_VINCULO" -> SendResult.Unlinked
            "PENDENTE" -> SendResult.Retry(answer.erro ?: "O servidor ainda está enviando ao Odoo")
            "ERRO" -> {
                val message = answer.erro ?: "Falha no envio ao Odoo"
                if (answer.temporario) SendResult.Retry(message) else SendResult.Rejected(message)
            }
            else -> SendResult.Retry("Resposta do servidor não reconhecida")
        }
    }

    private fun errorOf(text: String): String? = parse(text)?.erro

    private fun parse(text: String): VisitCommentAnswer? = try {
        json.decodeFromString(VisitCommentAnswer.serializer(), text)
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    internal companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        /** Texto da nota: o relato do vendedor ou o motivo da visita nao realizada. */
        fun commentOf(record: VisitRecord): String {
            if (record.outcome != "absent") {
                return record.feedback?.trim()?.takeIf { it.isNotEmpty() } ?: "Visita realizada, sem comentário"
            }
            val reason = StopReason.fromWire(record.reason)?.label ?: "motivo não informado"
            val note = record.reasonNote?.trim()?.takeIf { it.isNotEmpty() }
            return "Visita não realizada: $reason" + note?.let { ". $it" }.orEmpty()
        }
    }
}

@Serializable
internal data class VisitCommentBody(
    val visitId: String,
    val clienteId: Long?,
    val vendedor: String,
    val dataHora: String,
    val comentario: String
)

@Serializable
internal data class VisitCommentAnswer(
    val status: String = "",
    val erro: String? = null,
    val temporario: Boolean = false
)
