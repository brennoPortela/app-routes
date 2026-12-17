package com.xateenergia.vendedoresminum.shared.visit

/**
 * Motivos de "cliente ausente / visita nao realizada", usados tambem ao pular
 * uma parada. [wireValue] e o valor gravado e enviado; [label] e o texto da tela.
 */
enum class StopReason(val wireValue: String, val label: String) {
    CLIENT_ABSENT("client_absent", "Cliente ausente"),
    PLACE_CLOSED("place_closed", "Estabelecimento fechado"),
    ADDRESS_NOT_FOUND("address_not_found", "Endereço não encontrado"),
    CLIENT_REFUSED("client_refused", "Cliente recusou atendimento"),
    OTHER("other", "Outro");

    /** "Outro" so vale com uma explicacao escrita. */
    val requiresNote: Boolean get() = this == OTHER

    /** O que falta para o motivo valer; null quando vale. */
    fun problemWith(note: String?): String? =
        if (requiresNote && note.isNullOrBlank()) "Explique o motivo em poucas palavras" else null

    companion object {
        fun fromWire(value: String?): StopReason? = entries.firstOrNull { it.wireValue == value }
    }
}
