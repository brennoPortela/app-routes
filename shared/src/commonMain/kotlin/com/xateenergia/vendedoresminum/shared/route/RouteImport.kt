package com.xateenergia.vendedoresminum.shared.route

import com.xateenergia.vendedoresminum.shared.geo.Coordinate
import com.xateenergia.vendedoresminum.shared.geo.isPlausible
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

data class ImportedRoute(
    val routeId: String,
    val name: String?,
    val stops: List<RouteStop>,
    val rejected: List<RejectedStop>
)

/** Parada recusada na importacao: [position] conta a partir de 1, como no arquivo. */
data class RejectedStop(val position: Int, val reason: String)

sealed interface RouteImportResult {
    data class Success(val route: ImportedRoute) : RouteImportResult
    data class Invalid(val message: String) : RouteImportResult
}

/**
 * Le uma rota em JSON (o arquivo de exemplo do modo de teste). O formato do
 * backend ainda nao existe; este e o formato do proprio app:
 *
 * { "route_id": "...", "name": "...", "stops": [ { "id", "latitude", "longitude",
 *   "customer_name", "address", "phone", "reference", "meter_code", "consumption_kwh",
 *   "odoo_lead_id" } ] }
 *
 * So a coordenada e obrigatoria. Numeros podem vir como texto, com ponto ou
 * virgula. Parada sem coordenada valida e recusada com o motivo.
 */
object RouteImport {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): RouteImportResult {
        val root = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: IllegalArgumentException) {
            return RouteImportResult.Invalid("Arquivo de rota ilegível")
        }
        val stopsElement = root["stops"] as? JsonArray
            ?: return RouteImportResult.Invalid("Arquivo sem a lista \"stops\"")

        val stops = mutableListOf<RouteStop>()
        val rejected = mutableListOf<RejectedStop>()
        val seenIds = mutableSetOf<String>()
        stopsElement.forEachIndexed { index, element ->
            val position = index + 1
            val item = element as? JsonObject
            if (item == null) {
                rejected += RejectedStop(position, "Parada em formato desconhecido")
                return@forEachIndexed
            }
            val latitude = item.number("latitude", "lat")
            val longitude = item.number("longitude", "lng", "lon")
            if (latitude == null || longitude == null) {
                rejected += RejectedStop(position, "Sem coordenada")
                return@forEachIndexed
            }
            val coordinate = Coordinate(latitude, longitude)
            if (!coordinate.isPlausible()) {
                rejected += RejectedStop(position, "Coordenada inválida")
                return@forEachIndexed
            }
            // ID repetido apagaria a parada anterior no banco (mesma chave).
            val id = item.text("id") ?: "parada-$position"
            if (!seenIds.add(id)) {
                rejected += RejectedStop(position, "ID repetido ($id)")
                return@forEachIndexed
            }
            stops += RouteStop(
                id = id,
                order = stops.size + 1,
                coordinate = coordinate,
                customerName = item.text("customer_name", "name"),
                address = item.text("address"),
                phone = item.text("phone"),
                reference = item.text("reference"),
                meterCode = item.text("meter_code"),
                consumptionKwh = item.number("consumption_kwh"),
                odooLeadId = item.text("odoo_lead_id")?.toLongOrNull()?.takeIf { it > 0 }
            )
        }

        return RouteImportResult.Success(
            ImportedRoute(
                routeId = root.text("route_id") ?: "rota-importada",
                name = root.text("name"),
                stops = stops,
                rejected = rejected
            )
        )
    }

    private fun JsonObject.text(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        (this[key] as? JsonPrimitive)?.contentOrNull?.let { RouteStop.clean(it) }
    }

    private fun JsonObject.number(vararg keys: String): Double? =
        text(*keys)?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it.isFinite() }
}
