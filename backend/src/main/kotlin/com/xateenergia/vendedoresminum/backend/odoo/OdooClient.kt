package com.xateenergia.vendedoresminum.backend.odoo

/** O que o backend precisa do Odoo. A implementacao real e [JsonRpcOdooClient]. */
interface OdooClient {
    /** Faz o login (ou usa o uid guardado) e devolve o uid do usuario da API. */
    suspend fun authenticate(): Long

    /**
     * Lead/oportunidade `crm.lead` pelo ID (o ID do cliente no app), ou null se
     * nao existe. Acha tambem leads arquivados (perdidos).
     */
    suspend fun findLead(leadId: Long): OdooLead?

    /** Posta uma nota interna no historico (chatter) do registro e devolve o ID da mensagem. */
    suspend fun postNote(model: String, recordId: Long, body: String): Long

    /**
     * ID de uma mensagem ja postada no registro cujo texto contem [text], ou null.
     * Serve para nao duplicar a nota quando a resposta do Odoo se perdeu no caminho.
     */
    suspend fun findMessageContaining(model: String, recordId: Long, text: String): Long?
}

/** [partnerName]: nome da empresa no lead, quando preenchido. */
data class OdooLead(val id: Long, val name: String, val partnerName: String?)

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
