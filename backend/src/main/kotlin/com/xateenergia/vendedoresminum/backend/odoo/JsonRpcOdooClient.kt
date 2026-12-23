package com.xateenergia.vendedoresminum.backend.odoo

import com.xateenergia.vendedoresminum.backend.config.OdooConfig
import com.xateenergia.vendedoresminum.backend.odoo.OdooException.Kind
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException
import java.nio.channels.UnresolvedAddressException
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.slf4j.LoggerFactory

/**
 * Odoo 18 por JSON-RPC (`POST {ODOO_URL}/jsonrpc`). O JSON-2 nao existe no 18.
 *
 * - Login: servico `common`, metodo `authenticate`, args `[db, usuario, chave, {}]`.
 *   Devolve o uid ou `false`. O uid fica guardado; se o Odoo negar acesso
 *   (AccessDenied), faz login de novo uma vez.
 * - Chamadas: servico `object`, metodo `execute_kw`,
 *   args `[db, uid, chave, modelo, metodo, args, kwargs]`.
 * - Erros do Odoo voltam com HTTP 200 e um campo `error`; guardamos `error.data.message`.
 *
 * A chave so vai no corpo da requisicao, que nunca e escrito em log.
 */
class JsonRpcOdooClient(
    private val config: OdooConfig,
    private val http: HttpClient
) : OdooClient {

    private val log = LoggerFactory.getLogger(JsonRpcOdooClient::class.java)
    private val uidLock = Mutex()
    private var cachedUid: Long? = null
    private val requestIds = AtomicLong()

    override suspend fun authenticate(): Long = uidLock.withLock {
        cachedUid ?: login().also {
            cachedUid = it
            log.info("Login no Odoo ok (db={}, usuario={}, uid={})", config.db, config.user, it)
        }
    }

    private suspend fun login(): Long {
        val result = call(
            service = "common",
            method = "authenticate",
            args = buildJsonArray {
                add(config.db)
                add(config.user)
                add(config.apiKey)
                addJsonObject {}
            }
        )
        val uid = (result as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull
        if (uid == null || uid <= 0) {
            throw OdooException(Kind.AUTH, "O Odoo recusou o usuario ou a chave de API (authenticate devolveu false)")
        }
        return uid
    }

    override suspend fun findPartner(partnerId: Long): OdooPartner? =
        searchPartners(
            domain = buildJsonArray { addJsonArray { add("id"); add("="); add(partnerId) } },
            limit = 1
        ).firstOrNull()

    override suspend fun searchPartners(domain: JsonArray, limit: Int): List<OdooPartner> {
        val result = executeKw(
            model = "res.partner",
            method = "search_read",
            args = buildJsonArray { add(domain) },
            kwargs = buildJsonObject {
                putJsonArray("fields") { add("id"); add("name"); add("vat") }
                put("limit", limit)
            }
        )
        return (result as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.toPartner() }
    }

    override suspend fun postNote(model: String, recordId: Long, body: String): Long {
        val result = executeKw(
            model = model,
            method = "message_post",
            args = buildJsonArray { addJsonArray { add(recordId) } },
            kwargs = buildJsonObject {
                put("body", body)
                put("message_type", "comment")
                put("subtype_xmlid", "mail.mt_note")
            }
        )
        return result.asId()
            ?: throw OdooException(
                Kind.DATA,
                "O Odoo nao devolveu o ID da nota. Confira o historico do cliente antes de reprocessar."
            )
    }

    override suspend fun findMessageContaining(model: String, recordId: Long, text: String): Long? {
        val result = executeKw(
            model = "mail.message",
            method = "search_read",
            args = buildJsonArray {
                addJsonArray {
                    addJsonArray { add("model"); add("="); add(model) }
                    addJsonArray { add("res_id"); add("="); add(recordId) }
                    addJsonArray { add("body"); add("ilike"); add(text) }
                }
            },
            kwargs = buildJsonObject {
                putJsonArray("fields") { add("id") }
                put("limit", 1)
            }
        )
        return ((result as? JsonArray)?.firstOrNull() as? JsonObject)?.get("id").asId()
    }

    private suspend fun executeKw(
        model: String,
        method: String,
        args: JsonArray,
        kwargs: JsonObject
    ): JsonElement {
        val uid = authenticate()
        return try {
            call("object", "execute_kw", executeArgs(uid, model, method, args, kwargs))
        } catch (e: OdooException) {
            if (e.kind != Kind.AUTH) throw e
            // O uid guardado pode nao valer mais: login de novo, uma vez so.
            uidLock.withLock { if (cachedUid == uid) cachedUid = null }
            val fresh = authenticate()
            call("object", "execute_kw", executeArgs(fresh, model, method, args, kwargs))
        }
    }

    private fun executeArgs(
        uid: Long,
        model: String,
        method: String,
        args: JsonArray,
        kwargs: JsonObject
    ) = buildJsonArray {
        add(config.db)
        add(uid)
        add(config.apiKey)
        add(model)
        add(method)
        add(args)
        add(kwargs)
    }

    private suspend fun call(service: String, method: String, args: JsonArray): JsonElement {
        val request = buildJsonObject {
            put("jsonrpc", "2.0")
            put("method", "call")
            put("id", requestIds.incrementAndGet())
            putJsonObject("params") {
                put("service", service)
                put("method", method)
                put("args", args)
            }
        }
        val (response, text) = try {
            val response: HttpResponse = http.post(config.endpoint) {
                contentType(ContentType.Application.Json)
                setBody(request.toString())
            }
            response to response.bodyAsText()
        } catch (e: IOException) {
            // Inclui os timeouts do Ktor (HttpRequestTimeoutException e afins).
            throw OdooException(Kind.NETWORK, "Sem resposta do Odoo (${e::class.simpleName})", e)
        } catch (e: UnresolvedAddressException) {
            throw OdooException(Kind.NETWORK, "Endereco do Odoo nao encontrado (DNS)", e)
        }

        val status = response.status.value
        when {
            status == 429 -> throw OdooException(Kind.RATE_LIMITED, "O Odoo pediu para esperar (HTTP 429)")
            status >= 500 -> throw OdooException(Kind.SERVER, "Odoo indisponivel (HTTP $status)")
            !response.status.isSuccess() ->
                throw OdooException(Kind.DATA, "O Odoo respondeu HTTP $status. Confira ODOO_URL.")
        }

        val json = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (e: Exception) {
            null
        } ?: throw OdooException(Kind.SERVER, "Resposta do Odoo nao e JSON (manutencao?)")

        json["error"]?.takeUnless { it is JsonNull }?.let { throw classify(it) }
        return json["result"] ?: JsonNull
    }

    private fun classify(error: JsonElement): OdooException {
        val obj = error as? JsonObject
        val data = obj?.get("data") as? JsonObject
        val name = data?.get("name").text().orEmpty()
        val message = data?.get("message").text()
            ?: obj?.get("message").text()
            ?: "Erro do Odoo sem mensagem"
        val kind = when {
            name.endsWith("AccessDenied") -> Kind.AUTH
            name.endsWith("AccessError") -> Kind.PERMISSION
            name.endsWith("MissingError") -> Kind.NOT_FOUND
            // Conflito passageiro de transacao no banco do Odoo.
            "SerializationFailure" in name || "ConcurrentUpdate" in name -> Kind.SERVER
            else -> Kind.DATA
        }
        return OdooException(kind, message.take(MAX_ERROR_LENGTH))
    }

    private fun JsonObject.toPartner(): OdooPartner? {
        val id = get("id").asId() ?: return null
        val name = get("name").text().orEmpty()
        return OdooPartner(id = id, name = name, vat = get("vat").text())
    }

    /** Texto de um campo do Odoo. Campo vazio vem como `false`: vira null. */
    private fun JsonElement?.text(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonElement?.asId(): Long? = when (this) {
        is JsonPrimitive -> takeUnless { it.isString }?.longOrNull
        is JsonArray -> firstOrNull().asId()
        else -> null
    }

    companion object {
        const val MAX_ERROR_LENGTH = 500

        /** Cliente HTTP do Odoo com timeouts explicitos. */
        fun httpClient(): HttpClient = HttpClient(CIO) {
            expectSuccess = false
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 30_000
                requestTimeoutMillis = 45_000
            }
        }
    }
}
