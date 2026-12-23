package com.xateenergia.vendedoresminum.shared.field

/** Servidor (backend) para onde a fila envia. Digitado no app; nada disso vai no APK. */
data class ServerConfig(
    val baseUrl: String = "",
    val accessToken: String = "",
    val sellerName: String = ""
) {
    /** Com endereco e codigo de acesso, o envio de verdade fica ligado. */
    val isConfigured: Boolean get() = baseUrl.isNotBlank() && accessToken.isNotBlank()

    /** O codigo de acesso nunca aparece em logs. */
    override fun toString(): String = "ServerConfig(baseUrl=$baseUrl, sellerName=$sellerName, accessToken=***)"
}

object ServerAddress {
    private val ADDRESS = Regex("^https?://[A-Za-z0-9.-]+(:[0-9]{1,5})?(/[^\\s?#]*)?$")

    /**
     * Endereco pronto para uso (sem barra no fim) ou null quando nao vale.
     * http:// so no APK de debug, para um servidor na mesma rede.
     */
    fun normalize(text: String, allowHttp: Boolean): String? {
        val address = text.trim().trimEnd('/')
        if (!ADDRESS.matches(address)) return null
        return address.takeIf { allowHttp || it.startsWith("https://") }
    }
}
