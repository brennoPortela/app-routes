package com.xateenergia.vendedoresminum.backend.odoo

import com.xateenergia.vendedoresminum.backend.config.OdooConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

class JsonRpcOdooClientTest {

    private val config = OdooConfig(
        url = "https://odoo.exemplo.test/",
        db = "base-de-teste",
        user = "api@exemplo.test",
        // Valor repetitivo de proposito: nao parece segredo para o gitleaks.
        apiKey = "k".repeat(24)
    )

    private val calls = mutableListOf<JsonObject>()
    private val urls = mutableListOf<String>()

    private fun client(handler: (JsonObject) -> Pair<HttpStatusCode, String>): JsonRpcOdooClient {
        val engine = MockEngine { request ->
            urls += request.url.toString()
            val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            calls += body
            val (status, text) = handler(body)
            respond(text, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        return JsonRpcOdooClient(config, HttpClient(engine) { expectSuccess = false })
    }

    private fun JsonObject.params() = getValue("params").jsonObject
    private fun JsonObject.service() = params().getValue("service").jsonPrimitive.content
    private fun JsonObject.args() = params().getValue("args").jsonArray
    private fun JsonObject.isAuthenticate() = service() == "common"
    private fun JsonObject.odooMethod() = args()[4].jsonPrimitive.content
    private fun JsonObject.uid() = args()[1].jsonPrimitive.long

    private fun ok(result: String) =
        HttpStatusCode.OK to """{"jsonrpc":"2.0","id":1,"result":$result}"""

    private fun odooError(name: String, message: String) = HttpStatusCode.OK to
        """{"jsonrpc":"2.0","id":1,"error":{"code":200,"message":"Odoo Server Error",""" +
        """"data":{"name":"$name","message":"$message","debug":"Traceback ..."}}}"""

    @Test
    fun login_e_nota_seguem_o_formato_do_json_rpc() = runBlocking {
        val odoo = client { if (it.isAuthenticate()) ok("7") else ok("991") }

        val id = odoo.postNote("crm.lead", 42, "Cliente pediu proposta.")

        assertEquals(991, id)
        assertEquals(listOf("https://odoo.exemplo.test/jsonrpc"), urls.distinct())

        val login = calls[0]
        assertEquals("2.0", login.getValue("jsonrpc").jsonPrimitive.content)
        assertEquals("call", login.getValue("method").jsonPrimitive.content)
        assertEquals("authenticate", login.params().getValue("method").jsonPrimitive.content)
        assertEquals(
            Json.parseToJsonElement("""["base-de-teste","api@exemplo.test","${config.apiKey}",{}]"""),
            login.args()
        )

        val post = calls[1]
        assertEquals("object", post.service())
        assertEquals("execute_kw", post.params().getValue("method").jsonPrimitive.content)
        assertEquals(
            Json.parseToJsonElement(
                """["base-de-teste",7,"${config.apiKey}","crm.lead","message_post",[[42]],""" +
                    """{"body":"Cliente pediu proposta.","message_type":"comment","subtype_xmlid":"mail.mt_note"}]"""
            ),
            post.args()
        )
    }

    @Test
    fun o_uid_fica_guardado_entre_chamadas() = runBlocking {
        val odoo = client { if (it.isAuthenticate()) ok("7") else ok("1") }

        odoo.postNote("crm.lead", 42, "a")
        odoo.postNote("crm.lead", 42, "b")

        assertEquals(1, calls.count { it.isAuthenticate() })
    }

    @Test
    fun authenticate_false_e_credencial_recusada_sem_nova_tentativa() = runBlocking {
        val odoo = client { ok("false") }

        val error = assertFailsWith<OdooException> { odoo.authenticate() }

        assertEquals(OdooException.Kind.AUTH, error.kind)
        assertFalse(error.retryable)
        assertFalse(config.apiKey in error.message.orEmpty())
    }

    @Test
    fun erro_no_corpo_com_http_200_guarda_a_mensagem_do_odoo() = runBlocking {
        val odoo = client {
            if (it.isAuthenticate()) ok("7") else odooError("odoo.exceptions.ValidationError", "Campo obrigatorio")
        }

        val error = assertFailsWith<OdooException> { odoo.postNote("crm.lead", 42, "x") }

        assertEquals(OdooException.Kind.DATA, error.kind)
        assertEquals("Campo obrigatorio", error.message)
        assertFalse(error.retryable)
    }

    @Test
    fun registro_inexistente_e_sem_permissao_sao_definitivos() = runBlocking {
        var next = "odoo.exceptions.MissingError"
        val odoo = client { if (it.isAuthenticate()) ok("7") else odooError(next, "x") }

        assertEquals(OdooException.Kind.NOT_FOUND, assertFailsWith<OdooException> { odoo.postNote("crm.lead", 1, "x") }.kind)
        next = "odoo.exceptions.AccessError"
        assertEquals(OdooException.Kind.PERMISSION, assertFailsWith<OdooException> { odoo.postNote("crm.lead", 1, "x") }.kind)
    }

    @Test
    fun acesso_negado_faz_login_de_novo_uma_vez() = runBlocking {
        var logins = 0
        val odoo = client {
            when {
                it.isAuthenticate() -> ok((++logins + 6).toString()) // 7, depois 8
                it.uid() == 7L -> odooError("odoo.exceptions.AccessDenied", "Access Denied")
                else -> ok("555")
            }
        }

        assertEquals(555, odoo.postNote("crm.lead", 42, "x"))
        assertEquals(2, logins)
    }

    @Test
    fun acesso_negado_de_novo_depois_do_login_e_definitivo() = runBlocking {
        val odoo = client {
            if (it.isAuthenticate()) ok("7") else odooError("odoo.exceptions.AccessDenied", "Access Denied")
        }

        val error = assertFailsWith<OdooException> { odoo.postNote("crm.lead", 42, "x") }

        assertEquals(OdooException.Kind.AUTH, error.kind)
        assertEquals(2, calls.count { it.isAuthenticate() })
    }

    @Test
    fun http_5xx_e_429_podem_tentar_de_novo() = runBlocking {
        var status = HttpStatusCode.ServiceUnavailable
        val odoo = client { status to "<html>Odoo.sh em manutencao</html>" }

        val server = assertFailsWith<OdooException> { odoo.authenticate() }
        assertEquals(OdooException.Kind.SERVER, server.kind)
        assertTrue(server.retryable)

        status = HttpStatusCode.TooManyRequests
        val limited = assertFailsWith<OdooException> { odoo.authenticate() }
        assertEquals(OdooException.Kind.RATE_LIMITED, limited.kind)
        assertTrue(limited.retryable)
    }

    @Test
    fun resposta_que_nao_e_json_pode_tentar_de_novo() = runBlocking {
        val odoo = client { HttpStatusCode.OK to "<html>manutencao</html>" }

        val error = assertFailsWith<OdooException> { odoo.authenticate() }

        assertEquals(OdooException.Kind.SERVER, error.kind)
    }

    @Test
    fun falha_de_rede_pode_tentar_de_novo() = runBlocking {
        val odoo = client { throw IOException("conexao recusada") }

        val error = assertFailsWith<OdooException> { odoo.authenticate() }

        assertEquals(OdooException.Kind.NETWORK, error.kind)
        assertTrue(error.retryable)
    }

    @Test
    fun lead_pelo_id_inclui_arquivados() = runBlocking {
        val odoo = client {
            if (it.isAuthenticate()) ok("7")
            else ok("""[{"id":42,"name":"Padaria Central - solar","partner_name":"Padaria Central"}]""")
        }

        val lead = odoo.findLead(42)

        assertEquals(OdooLead(42, "Padaria Central - solar", "Padaria Central"), lead)
        val search = calls[1]
        assertEquals("crm.lead", search.args()[3].jsonPrimitive.content)
        assertEquals("search_read", search.odooMethod())
        assertEquals(Json.parseToJsonElement("""[[["id","=",42]]]"""), search.args()[5])
        assertEquals(
            Json.parseToJsonElement(
                """{"fields":["id","name","partner_name"],"limit":1,"context":{"active_test":false}}"""
            ),
            search.args()[6]
        )
    }

    @Test
    fun lead_sem_empresa_e_lead_inexistente() = runBlocking {
        var result = """[{"id":42,"name":"Sem empresa","partner_name":false}]"""
        val odoo = client { if (it.isAuthenticate()) ok("7") else ok(result) }

        assertNull(odoo.findLead(42)?.partnerName)
        result = "[]"
        assertNull(odoo.findLead(43))
    }

    @Test
    fun busca_de_nota_pelo_codigo_da_visita() = runBlocking {
        val odoo = client { if (it.isAuthenticate()) ok("7") else ok("""[{"id":991}]""") }

        assertEquals(991, odoo.findMessageContaining("crm.lead", 42, "visita-123"))
        val search = calls[1]
        assertEquals("mail.message", search.args()[3].jsonPrimitive.content)
        assertEquals(
            Json.parseToJsonElement("""[[["model","=","crm.lead"],["res_id","=",42],["body","ilike","visita-123"]]]"""),
            search.args()[5]
        )
        assertTrue(search.args()[5] is JsonArray)
    }

    @Test
    fun a_chave_nunca_aparece_no_texto_da_configuracao() {
        assertFalse(config.apiKey in config.toString())
    }
}
