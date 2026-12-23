package com.xateenergia.vendedoresminum.shared.field

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

class HttpSyncGatewayTest {
    private val token = "t".repeat(24)
    private var config = ServerConfig("https://servidor.exemplo.test", token, "Ana Souza")
    private var storedLead: Long? = null
    private val urls = mutableListOf<String>()
    private val auth = mutableListOf<String?>()
    private val bodies = mutableListOf<JsonObject>()

    private val visited = VisitRecord(
        recordId = "visit:r:p",
        routeId = "r",
        stopId = "p",
        outcome = "visited",
        checkInAtMillis = 1_766_509_500_000,
        feedback = "Cliente pediu proposta",
        closedAtMillis = 1_766_511_000_000,
        odooLeadId = 58_680
    )

    private fun gateway(status: HttpStatusCode = HttpStatusCode.OK, answer: String) = HttpSyncGateway(
        http = HttpClient(
            MockEngine { request ->
                urls += request.url.toString()
                auth += request.headers[HttpHeaders.Authorization]
                bodies += Json.parseToJsonElement((request.body as TextContent).text).jsonObject
                respond(answer, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        ) { expectSuccess = false },
        config = { config },
        visitIdOf = { "id-de-${it.length}-letras" },
        leadIdOf = { _, _ -> storedLead }
    )

    private suspend fun HttpSyncGateway.sendRecord(record: VisitRecord = visited) =
        send(VisitRecord.KIND, record.recordId, record.toJson())

    @Test
    fun visita_vai_para_o_backend_no_formato_combinado() = runTest {
        val result = gateway(answer = """{"visitId":"x","status":"ENVIADO","tentativas":1}""").sendRecord()

        assertEquals(SendResult.Delivered, result)
        assertEquals("https://servidor.exemplo.test/visitas/id-de-9-letras/comentario", urls.single())
        assertEquals("Bearer $token", auth.single())
        val body = bodies.single()
        assertEquals("id-de-9-letras", body.getValue("visitId").jsonPrimitive.content)
        assertEquals("58680", body.getValue("clienteId").jsonPrimitive.content)
        assertEquals("Ana Souza", body.getValue("vendedor").jsonPrimitive.content)
        assertEquals("2025-12-23T17:05:00Z", body.getValue("dataHora").jsonPrimitive.content)
        assertEquals("Cliente pediu proposta", body.getValue("comentario").jsonPrimitive.content)
    }

    @Test
    fun ausencia_vira_nota_com_o_motivo() {
        val absent = visited.copy(outcome = "absent", feedback = null, reason = "place_closed")
        assertEquals("Visita não realizada: Estabelecimento fechado", HttpSyncGateway.commentOf(absent))
        assertEquals(
            "Visita não realizada: Outro. Rua interditada",
            HttpSyncGateway.commentOf(absent.copy(reason = "other", reasonNote = " Rua interditada "))
        )
    }

    @Test
    fun lead_que_chegou_depois_do_check_out_e_usado() = runTest {
        val gateway = gateway(answer = """{"status":"PENDENTE_VINCULO"}""")

        assertEquals(SendResult.Unlinked, gateway.sendRecord(visited.copy(odooLeadId = null)))
        assertEquals(JsonNull, bodies.last()["clienteId"])

        storedLead = 77
        gateway.sendRecord(visited.copy(odooLeadId = null))
        assertEquals("77", bodies.last().getValue("clienteId").jsonPrimitive.content)
    }

    @Test
    fun cada_resposta_do_backend_vira_a_situacao_certa() = runTest {
        assertEquals(SendResult.Simulated, gateway(answer = """{"status":"SIMULADO"}""").sendRecord())
        assertIs<SendResult.Retry>(gateway(HttpStatusCode.Accepted, """{"status":"PENDENTE"}""").sendRecord())
        assertEquals(
            SendResult.Retry("Odoo fora"),
            gateway(answer = """{"status":"ERRO","erro":"Odoo fora","temporario":true}""").sendRecord()
        )
        assertEquals(
            SendResult.Rejected("Lead 9 inexistente"),
            gateway(answer = """{"status":"ERRO","erro":"Lead 9 inexistente","temporario":false}""").sendRecord()
        )
        assertEquals(
            SendResult.Rejected("comentario vazio"),
            gateway(HttpStatusCode.BadRequest, """{"erro":"comentario vazio"}""").sendRecord()
        )
        assertIs<SendResult.Rejected>(gateway(HttpStatusCode.Conflict, "{}").sendRecord())
        assertIs<SendResult.Retry>(gateway(HttpStatusCode.Unauthorized, "").sendRecord())
        assertIs<SendResult.Retry>(gateway(HttpStatusCode.BadGateway, "<html>").sendRecord())
        assertIs<SendResult.Retry>(gateway(answer = "<html>rede do hotel</html>").sendRecord())
    }

    @Test
    fun sem_rede_a_visita_continua_na_fila() = runTest {
        val offline = HttpSyncGateway(
            http = HttpClient(MockEngine { throw IllegalStateException("sem rede") }),
            config = { config },
            visitIdOf = { it },
            leadIdOf = { _, _ -> null }
        )
        assertIs<SendResult.Retry>(offline.sendRecord())
    }

    @Test
    fun sem_servidor_ou_sem_nome_nada_sai_do_aparelho() = runTest {
        val gateway = gateway(answer = "{}")
        config = ServerConfig()
        assertIs<SendResult.Retry>(gateway.sendRecord())
        config = ServerConfig("https://servidor.exemplo.test", token, " ")
        assertIs<SendResult.Retry>(gateway.sendRecord())
        assertEquals(0, urls.size)
    }

    @Test
    fun endereco_exige_https_fora_do_debug_e_o_codigo_nao_aparece_em_texto() {
        assertEquals("https://a.exemplo.test", ServerAddress.normalize(" https://a.exemplo.test/ ", allowHttp = false))
        assertNull(ServerAddress.normalize("http://192.168.0.10:8080", allowHttp = false))
        assertEquals("http://192.168.0.10:8080", ServerAddress.normalize("http://192.168.0.10:8080", allowHttp = true))
        assertNull(ServerAddress.normalize("192.168.0.10", allowHttp = true))
        assertFalse(token in config.toString())
    }
}
