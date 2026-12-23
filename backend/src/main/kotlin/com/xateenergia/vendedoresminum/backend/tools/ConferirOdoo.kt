package com.xateenergia.vendedoresminum.backend.tools

import com.xateenergia.vendedoresminum.backend.config.BackendConfig
import com.xateenergia.vendedoresminum.backend.config.Env
import com.xateenergia.vendedoresminum.backend.config.OdooConfig
import com.xateenergia.vendedoresminum.backend.odoo.JsonRpcOdooClient
import com.xateenergia.vendedoresminum.backend.odoo.OdooException
import com.xateenergia.vendedoresminum.backend.visita.VisitCommentService
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.system.exitProcess
import kotlinx.coroutines.runBlocking

/**
 * Teste manual da conexao com o Odoo. Usa as mesmas variaveis do backend.
 *
 *   ./gradlew :backend:conferirOdoo
 *       faz o login e mostra o uid (so leitura)
 *   ./gradlew :backend:conferirOdoo --args="--cliente 123"
 *       tambem mostra o cliente 123 (ID do lead no Odoo), so leitura
 *   ./gradlew :backend:conferirOdoo --args="--cliente 123 --postar-nota-de-teste"
 *       posta uma nota de teste no lead 123. Recusado na base de producao.
 */
fun main(args: Array<String>) {
    val clienteId = args.valueAfter("--cliente")?.let {
        it.toLongOrNull() ?: fail("--cliente precisa ser um número (ID do lead no Odoo)")
    }
    val postar = "--postar-nota-de-teste" in args

    val problems = mutableListOf<String>()
    val config: OdooConfig = BackendConfig.loadOdoo(Env.load(), problems)
        ?: run {
            System.err.println("Configuração inválida (ver backend/.env.example):")
            problems.forEach { System.err.println(" - $it") }
            exitProcess(1)
        }

    if (postar) {
        if (clienteId == null) fail("--postar-nota-de-teste precisa de --cliente <id>")
        if (config.isProduction) {
            fail(
                "Recusado: ODOO_DB é a base de PRODUÇÃO (${config.db}). Notas de teste só numa " +
                    "base de staging do Odoo.sh. Sem --postar-nota-de-teste, o comando so le."
            )
        }
    }

    println("Odoo: ${config.url}  base: ${config.db}  usuário: ${config.user}")
    val client = JsonRpcOdooClient(config, JsonRpcOdooClient.httpClient())
    try {
        runBlocking {
            val uid = client.authenticate()
            println("Login ok. uid = $uid")
            if (clienteId != null) {
                val lead = client.findLead(clienteId)
                if (lead == null) {
                    println("Lead $clienteId não encontrado no Odoo (crm.lead).")
                    exitProcess(3)
                }
                println("Lead: id=${lead.id}  nome=${lead.name}  empresa=${lead.partnerName ?: "-"}")
            }
            if (postar && clienteId != null) {
                val agora = ZonedDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"))
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                val id = client.postNote(
                    VisitCommentService.LEAD_MODEL,
                    clienteId,
                    "Nota de teste do app de rotas ($agora). Pode apagar."
                )
                println("Nota de teste postada: mail.message id = $id")
            }
        }
    } catch (e: OdooException) {
        fail("Falha (${e.kind}): ${e.message}")
    }
    exitProcess(0)
}

private fun Array<String>.valueAfter(flag: String): String? =
    indexOf(flag).takeIf { it >= 0 && it + 1 < size }?.let { this[it + 1] }

private fun fail(message: String): Nothing {
    System.err.println(message)
    exitProcess(2)
}
