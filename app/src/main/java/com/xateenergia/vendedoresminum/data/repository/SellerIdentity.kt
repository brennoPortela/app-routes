package com.xateenergia.vendedoresminum.data.repository

/**
 * Identidade do vendedor autenticado. O UID seleciona sua projecao privada de clientes;
 * nome e e-mail permanecem disponiveis apenas para exibicao e metadados de visita.
 */
data class SellerIdentity(
    val uid: String,
    val name: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val state: String? = null
) {
    val displayLabel: String
        get() = name?.takeIf { it.isNotBlank() }
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: email?.takeIf { it.isNotBlank() }
            ?: "vendedor"

    fun hasAssignmentIdentifier(): Boolean {
        return listOf(name, displayName, email).any { !it.isNullOrBlank() }
    }
}
