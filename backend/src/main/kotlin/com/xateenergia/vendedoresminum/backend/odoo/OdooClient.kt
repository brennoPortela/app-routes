package com.xateenergia.vendedoresminum.backend.odoo

import kotlinx.serialization.json.JsonArray

/** O que o backend precisa do Odoo. A implementacao real e [JsonRpcOdooClient]. */
interface OdooClient {
    /** Faz o login (ou usa o uid guardado) e devolve o uid do usuario da API. */
    suspend fun authenticate(): Long

    /** Contato `res.partner` pelo ID, ou null se nao existe (ou esta arquivado). */
    suspend fun findPartner(partnerId: Long): OdooPartner?

    /** Busca contatos por um dominio do Odoo, por exemplo `[["vat", "=", "..."]]`. */
    suspend fun searchPartners(domain: JsonArray, limit: Int = 20): List<OdooPartner>

    /** Posta uma nota interna no historico (chatter) do registro e devolve o ID da mensagem. */
    suspend fun postNote(model: String, recordId: Long, body: String): Long

    /**
     * ID de uma mensagem ja postada no registro cujo texto contem [text], ou null.
     * Serve para nao duplicar a nota quando a resposta do Odoo se perdeu no caminho.
     */
    suspend fun findMessageContaining(model: String, recordId: Long, text: String): Long?
}

data class OdooPartner(val id: Long, val name: String, val vat: String?)

/** Falha ao falar com o Odoo, ja classificada. [retryable] diz se vale tentar de novo. */
class OdooException(
    val kind: Kind,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    enum class Kind(val retryable: Boolean) {
        /** Sem conexao, timeout. */
        NETWORK(true),
        /** HTTP 429. */
        RATE_LIMITED(true),
        /** HTTP 5xx, resposta que nao e JSON, erro passageiro do banco do Odoo. */
        SERVER(true),
        /** Usuario ou chave de API recusados. */
        AUTH(false),
        /** O usuario da API nao tem permissao. */
        PERMISSION(false),
        /** O registro nao existe. */
        NOT_FOUND(false),
        /** Erro de dados ou de configuracao: tentar de novo nao resolve. */
        DATA(false)
    }

    val retryable: Boolean get() = kind.retryable
}
