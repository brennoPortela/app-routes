package com.xateenergia.vendedoresminum.backend

import com.xateenergia.vendedoresminum.backend.config.BackendConfig
import com.xateenergia.vendedoresminum.backend.config.ConfigException
import com.xateenergia.vendedoresminum.backend.http.backendModule
import com.xateenergia.vendedoresminum.backend.odoo.JsonRpcOdooClient
import com.xateenergia.vendedoresminum.backend.visita.InMemoryVisitCommentStore
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.slf4j.LoggerFactory

fun main() {
    val log = LoggerFactory.getLogger("backend")
    val config = try {
        BackendConfig.load()
    } catch (e: ConfigException) {
        log.error("Backend não iniciado. Corrija as variáveis (ver backend/.env.example):")
        e.problems.forEach { log.error(" - {}", it) }
        exitProcess(1)
    }

    log.info("Iniciando backend: {}", config)
    if (config.postNotes && config.odoo.isProduction) {
        log.warn("ODOO_POSTAR_NOTAS=true na base de PRODUÇÃO: cada visita vira uma nota real no Odoo.")
    }
    if (!config.postNotes) {
        log.info("ODOO_POSTAR_NOTAS=false: confere login e cliente no Odoo, mas não posta notas.")
    }

    val odoo = JsonRpcOdooClient(config.odoo, JsonRpcOdooClient.httpClient())
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val service = VisitCommentService(
        odoo = odoo,
        store = InMemoryVisitCommentStore(),
        scope = scope,
        postNotes = config.postNotes
    )

    embeddedServer(CIO, port = config.port, host = "0.0.0.0") {
        backendModule(service, odoo, config.appToken)
    }.start(wait = true)
}
