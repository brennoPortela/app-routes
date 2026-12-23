package com.xateenergia.vendedoresminum.backend.http

import com.xateenergia.vendedoresminum.backend.visita.FakeOdooClient
import com.xateenergia.vendedoresminum.backend.visita.InMemoryVisitCommentStore
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class BackendModuleTest {

    private val token = "t".repeat(32)
    private val visitId = "3f6b1c2e-0000-4000-8000-000000000001"
    private val odoo = FakeOdooClient()

    private fun body(texto: String = "Cliente pediu proposta", id: String = visitId) =
        """{"visitId":"$id","clienteId":42,"vendedor":"Ana Souza",""" +
            """"dataHora":"2026-12-23T14:05:00-03:00","comentario":"$texto"}"""

    private fun ApplicationTestBuilder.start() {
        val service = VisitCommentService(
            odoo = odoo,
            store = InMemoryVisitCommentStore(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            postNotes = true,
            backoff = { 10.milliseconds }
        )
        application { backendModule(service, odoo, token) }
    }

    private fun HttpRequestBuilder.auth(value: String = token) {
        header(HttpHeaders.Authorization, "Bearer $value")
    }

    private fun HttpRequestBuilder.json(text: String) {
        contentType(ContentType.Application.Json)
        setBody(text)
    }

    @Test
    fun saude_responde_sem_login() = testApplication {
        start()
        assertEquals(HttpStatusCode.OK, client.get("/saude").status)
    }

    @Test
    fun sem_token_ou_token_errado_responde_401() = testApplication {
        start()
        val none = client.post("/visitas/$visitId/comentario") { json(body()) }
        val wrong = client.post("/visitas/$visitId/comentario") { auth("token-errado"); json(body()) }

        assertEquals(HttpStatusCode.Unauthorized, none.status)
        assertEquals(HttpStatusCode.Unauthorized, wrong.status)
        assertEquals(0, odoo.notes.size)
    }

    @Test
    fun comentario_valido_vira_nota_e_o_reenvio_nao_duplica() = testApplication {
        start()

        val first = client.post("/visitas/$visitId/comentario") { auth(); json(body()) }
        val again = client.post("/visitas/$visitId/comentario") { auth(); json(body()) }

        assertEquals(HttpStatusCode.OK, first.status)
        val json = Json.parseToJsonElement(first.bodyAsText()).jsonObject
        assertEquals("ENVIADO", json.getValue("status").jsonPrimitive.content)
        assertEquals("1001", json.getValue("odooMessageId").jsonPrimitive.content)
        assertEquals(HttpStatusCode.OK, again.status)
        assertEquals(1, odoo.notes.size)

        val status = client.get("/visitas/$visitId/comentario") { auth() }
        assertEquals(HttpStatusCode.OK, status.status)
    }

    @Test
    fun corpo_invalido_ou_visitId_diferente_responde_400() = testApplication {
        start()

        val broken = client.post("/visitas/$visitId/comentario") { auth(); json("{nao e json") }
        val mismatch = client.post("/visitas/$visitId/comentario") {
            auth(); json(body(id = "3f6b1c2e-0000-4000-8000-000000000999"))
        }
        val empty = client.post("/visitas/$visitId/comentario") { auth(); json(body(texto = " ")) }

        assertEquals(HttpStatusCode.BadRequest, broken.status)
        assertEquals(HttpStatusCode.BadRequest, mismatch.status)
        assertEquals(HttpStatusCode.BadRequest, empty.status)
        assertEquals(0, odoo.notes.size)
    }

    @Test
    fun mesmo_visitId_com_outro_comentario_responde_409() = testApplication {
        start()

        client.post("/visitas/$visitId/comentario") { auth(); json(body()) }
        val conflict = client.post("/visitas/$visitId/comentario") { auth(); json(body(texto = "Outro")) }

        assertEquals(HttpStatusCode.Conflict, conflict.status)
        assertEquals(1, odoo.notes.size)
    }

    @Test
    fun visita_desconhecida_responde_404() = testApplication {
        start()
        assertEquals(
            HttpStatusCode.NotFound,
            client.get("/visitas/3f6b1c2e-0000-4000-8000-000000000777/comentario") { auth() }.status
        )
    }

    @Test
    fun lista_e_confere_cliente_no_odoo() = testApplication {
        start()
        client.post("/visitas/$visitId/comentario") { auth(); json(body()) }

        val list = client.get("/visitas/comentarios?status=enviado") { auth() }
        assertEquals(1, Json.parseToJsonElement(list.bodyAsText()).jsonArray.size)
        assertEquals(HttpStatusCode.BadRequest, client.get("/visitas/comentarios?status=xyz") { auth() }.status)

        val partner = client.get("/odoo/clientes/42") { auth() }
        assertEquals(HttpStatusCode.OK, partner.status)
        assertEquals(
            "Padaria Central",
            Json.parseToJsonElement(partner.bodyAsText()).jsonObject.getValue("nome").jsonPrimitive.content
        )
        assertEquals(HttpStatusCode.NotFound, client.get("/odoo/clientes/999") { auth() }.status)
    }
}
