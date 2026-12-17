package com.xateenergia.vendedoresminum.domain.session

/**
 * Quem esta usando o app. Nesta etapa nao ha login: o app nunca bloqueia o
 * vendedor por falta de sessao. Quando o backend existir, uma implementacao
 * nova entrega o usuario autenticado (o token do usuario segue para o gateway,
 * que deriva dele o X-User-UID; o app nunca carrega o SERVICE_API_TOKEN).
 */
interface SessionProvider {
    fun currentUser(): SessionUser
}

data class SessionUser(
    /** Identificador estavel do usuario; sem login, o do proprio aparelho. */
    val uid: String,
    val displayName: String?,
    /** false enquanto nao houver login real. */
    val isAuthenticated: Boolean
) {
    /** Nome para exibir, sem valor cru quando nao ha nome. */
    val displayLabel: String
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Vendedor"
}

/** Onde a sessao local guarda o identificador do aparelho. */
interface SessionStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

/** Sessao sem login: um identificador gerado uma vez e mantido no aparelho. */
class LocalDeviceSession(
    private val store: SessionStore,
    private val newId: () -> String
) : SessionProvider {
    override fun currentUser(): SessionUser {
        val uid = store.read(DEVICE_ID_KEY) ?: newId().also { store.write(DEVICE_ID_KEY, it) }
        return SessionUser(uid = uid, displayName = null, isAuthenticated = false)
    }

    private companion object {
        const val DEVICE_ID_KEY = "device_session_id"
    }
}
