package com.xateenergia.vendedoresminum.data.sync

import android.content.Context
import android.content.pm.ApplicationInfo
import com.xateenergia.vendedoresminum.shared.field.ServerAddress
import com.xateenergia.vendedoresminum.shared.field.ServerConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Servidor de envio, digitado em Configuracoes. Fica so na area privada do app
 * (o backup esta desligado no manifesto); nada disso vai no APK nem no Git.
 * O codigo de acesso e o login unico de teste do backend, nao a chave do Odoo.
 */
@Singleton
class ServerSettings @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("server", Context.MODE_PRIVATE)

    /** http:// so no APK de debug (servidor na mesma rede Wi-Fi). */
    private val allowHttp = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    private val _config = MutableStateFlow(
        ServerConfig(
            baseUrl = preferences.getString(KEY_URL, null).orEmpty(),
            accessToken = preferences.getString(KEY_TOKEN, null).orEmpty(),
            sellerName = preferences.getString(KEY_SELLER, null).orEmpty()
        )
    )
    val config: StateFlow<ServerConfig> = _config.asStateFlow()

    /** Grava e devolve null, ou devolve o que precisa ser corrigido sem gravar nada. */
    fun save(sellerName: String, address: String, accessToken: String): String? {
        val token = accessToken.trim()
        val baseUrl = when {
            address.isBlank() -> ""
            else -> ServerAddress.normalize(address, allowHttp)
                ?: return "Endereço inválido. Exemplo: https://servidor.exemplo.com.br"
        }
        if (baseUrl.isBlank() != token.isBlank()) return "Preencha o endereço e o código de acesso"
        if (baseUrl.isNotBlank() && sellerName.isBlank()) return "Preencha seu nome: ele aparece na nota do Odoo"

        val updated = ServerConfig(baseUrl, token, sellerName.trim().take(MAX_SELLER_NAME))
        preferences.edit()
            .putString(KEY_URL, updated.baseUrl)
            .putString(KEY_TOKEN, updated.accessToken)
            .putString(KEY_SELLER, updated.sellerName)
            .apply()
        _config.value = updated
        return null
    }

    private companion object {
        const val KEY_URL = "base_url"
        const val KEY_TOKEN = "access_token"
        const val KEY_SELLER = "seller_name"
        const val MAX_SELLER_NAME = 120
    }
}
