package com.xateenergia.vendedoresminum.shared.route

import com.xateenergia.vendedoresminum.shared.geo.Coordinate

/**
 * Parada de uma rota. Pode vir do Odoo ou de outra fonte, completa ou parcial:
 * so a coordenada e obrigatoria. Um registro de medidor, por exemplo, pode ter
 * apenas a coordenada e o consumo em kWh, sem nome, endereco ou telefone.
 *
 * Textos vazios e valores crus ("null", "undefined") contam como ausentes.
 */
data class RouteStop(
    val id: String,
    val order: Int,
    val coordinate: Coordinate,
    val customerName: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val reference: String? = null,
    val meterCode: String? = null,
    val consumptionKwh: Double? = null,
    /** ID do cliente no Odoo, que e o ID do lead (crm.lead). */
    val odooLeadId: Long? = null
) {
    /** Como a parada aparece na tela: nome, referencia, medidor ou o numero da parada. */
    val title: String
        get() = clean(customerName)
            ?: clean(reference)
            ?: clean(meterCode)?.let { "Medidor $it" }
            ?: "Parada $order"

    val displayAddress: String? get() = clean(address)
    val displayPhone: String? get() = clean(phone)
    val displayReference: String? get() = clean(reference)
    val displayMeterCode: String? get() = clean(meterCode)
    val displayConsumptionKwh: Double? get() = consumptionKwh?.takeIf { it.isFinite() && it >= 0.0 }

    /** Dados de contato que faltam, para a tela dizer com clareza o que nao existe. */
    val missingFields: List<StopField>
        get() = buildList {
            if (clean(customerName) == null) add(StopField.NAME)
            if (displayAddress == null) add(StopField.ADDRESS)
            if (displayPhone == null) add(StopField.PHONE)
        }

    val isPartial: Boolean get() = missingFields.isNotEmpty()

    companion object {
        private val RAW_EMPTY = setOf("null", "undefined", "none", "nan", "-")

        fun clean(value: String?): String? =
            value?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() !in RAW_EMPTY }
    }
}

enum class StopField(val label: String) {
    NAME("Sem nome"),
    ADDRESS("Sem endereço"),
    PHONE("Sem telefone")
}
