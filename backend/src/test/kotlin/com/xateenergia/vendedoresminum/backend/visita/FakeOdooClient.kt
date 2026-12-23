package com.xateenergia.vendedoresminum.backend.visita

import com.xateenergia.vendedoresminum.backend.odoo.OdooClient
import com.xateenergia.vendedoresminum.backend.odoo.OdooException
import com.xateenergia.vendedoresminum.backend.odoo.OdooPartner
import kotlinx.serialization.json.JsonArray

/** Odoo de mentira: guarda as notas postadas e falha quando o teste pede. */
class FakeOdooClient : OdooClient {
    data class Note(val model: String, val recordId: Long, val body: String)

    val partners = mutableMapOf(42L to OdooPartner(42, "Padaria Central", "12.345.678/0001-90"))
    val notes = mutableListOf<Note>()

    /** Falhas lancadas antes de postar, uma por tentativa. */
    val postFailures = ArrayDeque<OdooException>()

    /** Posta a nota e depois falha: a resposta do Odoo "se perdeu". */
    var failAfterPosting: OdooException? = null

    var findFailure: OdooException? = null
    var findCalls = 0
        private set

    override suspend fun authenticate(): Long = 7

    override suspend fun findPartner(partnerId: Long): OdooPartner? {
        findCalls++
        findFailure?.let { throw it }
        return partners[partnerId]
    }

    override suspend fun searchPartners(domain: JsonArray, limit: Int): List<OdooPartner> =
        partners.values.take(limit)

    override suspend fun postNote(model: String, recordId: Long, body: String): Long {
        postFailures.removeFirstOrNull()?.let { throw it }
        notes += Note(model, recordId, body)
        failAfterPosting?.let {
            failAfterPosting = null
            throw it
        }
        return 1000L + notes.size
    }

    override suspend fun findMessageContaining(model: String, recordId: Long, text: String): Long? =
        notes.indexOfFirst { it.model == model && it.recordId == recordId && text in it.body }
            .takeIf { it >= 0 }
            ?.let { 1001L + it }
}
