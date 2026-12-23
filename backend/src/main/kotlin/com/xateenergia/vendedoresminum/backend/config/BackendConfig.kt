package com.xateenergia.vendedoresminum.backend.config

import java.io.File

/** Acesso ao Odoo. A chave nunca aparece em [toString] (logs, mensagens de erro). */
data class OdooConfig(
    val url: String,
    val db: String,
    val user: String,
    val apiKey: String
) {
    val endpoint: String get() = url.trimEnd('/') + "/jsonrpc"

    /** Base de producao do Odoo.sh: nela o teste manual nunca posta notas. */
    val isProduction: Boolean get() = db == PRODUCTION_DB || "-production-" in db

    override fun toString(): String = "OdooConfig(url=$url, db=$db, user=$user, apiKey=***)"

    companion object {
        const val PRODUCTION_DB = "minum-org-minum-odoo-sh-production-18323094"
    }
}

data class BackendConfig(
    val odoo: OdooConfig,
    val appToken: String,
    val postNotes: Boolean,
    val port: Int
) {
    override fun toString(): String =
        "BackendConfig(odoo=$odoo, postNotes=$postNotes, port=$port, appToken=***)"

    companion object {
        const val MIN_TOKEN_LENGTH = 24

        fun load(env: Env = Env.load()): BackendConfig {
            val problems = mutableListOf<String>()
            val odoo = loadOdoo(env, problems)
            val token = env["APP_TOKEN_TESTE"].orEmpty()
            if (token.length < MIN_TOKEN_LENGTH) {
                problems += "APP_TOKEN_TESTE precisa ter pelo menos $MIN_TOKEN_LENGTH caracteres"
            }
            val post = when (val raw = env["ODOO_POSTAR_NOTAS"]?.lowercase()) {
                null, "", "false" -> false
                "true" -> true
                else -> { problems += "ODOO_POSTAR_NOTAS deve ser true ou false (veio '$raw')"; false }
            }
            val port = env["PORT"]?.takeIf { it.isNotBlank() }?.let {
                it.toIntOrNull() ?: run { problems += "PORT invalida"; 8080 }
            } ?: 8080
            if (problems.isNotEmpty()) throw ConfigException(problems)
            return BackendConfig(odoo!!, token, post, port)
        }

        fun loadOdoo(env: Env, problems: MutableList<String>): OdooConfig? {
            fun required(name: String): String =
                env[name]?.trim().orEmpty().also { if (it.isEmpty()) problems += "$name nao definida" }

            val url = required("ODOO_URL")
            val db = required("ODOO_DB")
            val user = required("ODOO_USER")
            val key = required("ODOO_API_KEY")
            if (url.isNotEmpty() && !url.startsWith("https://")) {
                problems += "ODOO_URL precisa comecar com https://"
            }
            return if (problems.isEmpty()) OdooConfig(url, db, user, key) else null
        }
    }
}

/** Configuracao ausente ou invalida. Lista so os nomes das variaveis, nunca os valores. */
class ConfigException(val problems: List<String>) :
    IllegalStateException("Configuracao invalida: " + problems.joinToString("; "))

/**
 * Variaveis de ambiente, com o arquivo `.env` da pasta atual como reserva
 * (para rodar no computador). A variavel de ambiente sempre ganha do arquivo.
 */
class Env(private val values: Map<String, String>) {
    operator fun get(name: String): String? = values[name]

    companion object {
        fun load(file: File = File(".env"), system: Map<String, String> = System.getenv()): Env =
            Env(parseDotEnv(file) + system)

        fun parseDotEnv(file: File): Map<String, String> {
            if (!file.isFile) return emptyMap()
            return parseDotEnv(file.readText())
        }

        fun parseDotEnv(text: String): Map<String, String> =
            text.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }
                .associate { line ->
                    val name = line.substringBefore('=').trim().removePrefix("export ").trim()
                    val value = line.substringAfter('=').trim().let {
                        if (it.length >= 2 && it.first() == it.last() && it.first() in "\"'") {
                            it.substring(1, it.length - 1)
                        } else {
                            it
                        }
                    }
                    name to value
                }
                .filterValues { it.isNotEmpty() }
    }
}
