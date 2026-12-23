package com.xateenergia.vendedoresminum.backend.http

import com.xateenergia.vendedoresminum.backend.odoo.OdooClient
import com.xateenergia.vendedoresminum.backend.odoo.OdooException
import com.xateenergia.vendedoresminum.backend.visita.ErrorResponse
import com.xateenergia.vendedoresminum.backend.visita.SendStatus
import com.xateenergia.vendedoresminum.backend.visita.Validation
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentRecord
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentRequest
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentResponse
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService.SubmitResult
import com.xateenergia.vendedoresminum.backend.visita.validate
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

/**
 * API do backend para o app.
 *
 * Login de teste: um token unico (`Authorization: Bearer <APP_TOKEN_TESTE>`).
 * Quando o login de verdade existir (Identity Platform), troca-se so o
 * `bearer { }` daqui.
 */
fun Application.backendModule(
    service: VisitCommentService,
    odoo: OdooClient,
    appToken: String
) {
    val log = LoggerFactory.getLogger("backend.http")
    val expected = appToken.toByteArray()

    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; encodeDefaults = true })
    }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            if (cause is CancellationException) throw cause
            log.error("Erro não tratado em {}", call.request.local.uri, cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Erro interno"))
        }
    }
    install(Authentication) {
        bearer("app") {
            authenticate { credential ->
                // Comparacao em tempo constante: nao vaza o token pelo tempo de resposta.
                if (MessageDigest.isEqual(credential.token.toByteArray(), expected)) {
                    UserIdPrincipal("vendedor-teste")
                } else {
                    null
                }
            }
        }
    }

    routing {
        get("/saude") { call.respondText("ok") }

        authenticate("app") {
            post("/visitas/{visitId}/comentario") {
                val pathId = call.parameters["visitId"].orEmpty()
                val request = try {
                    call.receive<VisitCommentRequest>()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("Corpo inválido"))
                }
                when (val validation = request.validate(pathId)) {
                    is Validation.Invalid ->
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse(validation.reason))
                    is Validation.Valid -> when (val result = service.submit(validation.comment)) {
                        is SubmitResult.Conflict -> call.respond(
                            HttpStatusCode.Conflict,
                            VisitCommentResponse.from(result.record)
                                .copy(erro = "Esta visita já foi recebida com outro conteúdo")
                        )
                        is SubmitResult.Accepted -> call.respondRecord(result.record)
                    }
                }
            }

            get("/visitas/{visitId}/comentario") {
                val record = service.get(call.parameters["visitId"].orEmpty())
                if (record == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Visita não encontrada"))
                } else {
                    call.respondRecord(record)
                }
            }

            post("/visitas/{visitId}/comentario/reprocessar") {
                val record = service.reprocess(call.parameters["visitId"].orEmpty())
                if (record == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Visita não encontrada"))
                } else {
                    call.respondRecord(record)
                }
            }

            // Painel simples: GET /visitas/comentarios?status=ERRO
            get("/visitas/comentarios") {
                val raw = call.request.queryParameters["status"]
                val status = raw?.let { value -> SendStatus.entries.firstOrNull { it.name == value.uppercase() } }
                if (raw != null && status == null) {
                    return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("status inválido"))
                }
                call.respond(service.list(status).map { VisitCommentResponse.from(it) })
            }

            // Confere se o ID de cliente (ID do lead) que o app tem existe no Odoo.
            get("/odoo/clientes/{id}") {
                val id = call.parameters["id"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("id inválido"))
                try {
                    val lead = odoo.findLead(id)
                    if (lead == null) {
                        call.respond(HttpStatusCode.NotFound, ErrorResponse("Lead não encontrado no Odoo"))
                    } else {
                        call.respond(ClienteOdoo(lead.id, lead.name, lead.partnerName))
                    }
                } catch (e: OdooException) {
                    val code = if (e.retryable) HttpStatusCode.BadGateway else HttpStatusCode.UnprocessableEntity
                    call.respond(code, ErrorResponse(e.message ?: "Erro do Odoo"))
                }
            }
        }
    }
}

@Serializable
data class ClienteOdoo(val id: Long, val nome: String, val empresa: String? = null)

/** PENDENTE: 202 (ainda enviando). Os demais: 200, com o status no corpo. */
private suspend fun ApplicationCall.respondRecord(record: VisitCommentRecord) {
    val code = if (record.status == SendStatus.PENDENTE) HttpStatusCode.Accepted else HttpStatusCode.OK
    respond(code, VisitCommentResponse.from(record))
}
