package com.xateenergia.vendedoresminum.data.mappers

import com.google.firebase.database.DataSnapshot
import com.xateenergia.vendedoresminum.data.entities.CustomerEntity
import com.xateenergia.vendedoresminum.utils.StateUtils
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * Converte a entidade local de cliente para um mapa simples aceito pelo Firebase Realtime Database.
 */
fun CustomerEntity.toFirebaseMap(): Map<String, Any?> {
    return mapOf(
        "id" to id,
        "name" to name,
        "address" to address,
        "city" to city,
        "state" to state,
        "latitude" to latitude,
        "longitude" to longitude,
        "navigationLatitude" to navigationLatitude,
        "navigationLongitude" to navigationLongitude,
        "coordinatePrecisionLevel" to coordinatePrecisionLevel,
        "coordinateStatus" to coordinateStatus,
        "coordinateSource" to coordinateSource,
        "phone" to phone,
        "segment" to segment,
        "status" to status,
        "notes" to notes,
        "importedAt" to importedAt,
        "active" to active,
        "opportunity" to opportunity,
        "cnpjCpf" to cnpjCpf,
        "externalId" to externalId,
        "minumCode" to minumCode,
        "odooLeadId" to odooLeadId,
        "odooExternalId" to odooExternalId,
        "email" to email,
        "responsavel" to responsavel,
        "responsible" to responsavel,
        "ultimaAtualizacao" to ultimaAtualizacao,
        "distributor" to distributor,
        "responsableSalesperson" to responsableSalesperson,
        "responsibleSalesperson" to responsableSalesperson,
        "tags" to tags,
        "expectedRevenue" to expectedRevenue,
        "origem" to origem,
        "pipelineStage" to pipelineStage,
        "clientName" to clientName,
        "country" to country
    )
}

/**
 * Converte um snapshot de customers/{id} para CustomerEntity com suporte aos novos campos de navegação.
 */
fun DataSnapshot.toCustomerEntity(): CustomerEntity? {
    val firebaseKey = key.orEmpty()
    val latitude = child("latitude").asDouble() ?: return null
    val longitude = child("longitude").asDouble() ?: return null
    val opportunity = child("opportunity").asString()
    val name = opportunity
        ?: child("name").asString()
        ?: child("clientName").asString()
        ?: "Cliente $firebaseKey"

    return CustomerEntity(
        id = child("id").asLong() ?: stableLongFromKey(firebaseKey),
        name = name,
        address = child("address").asString(),
        city = child("city").asString(),
        state = StateUtils.normalizeUf(firstString("state", "uf", "estado", "clientState", "client-state", "Client - State")),
        latitude = latitude,
        longitude = longitude,
        navigationLatitude = child("navigationLatitude").asDouble()
            ?: child("geocoding").child("navigationCoordinate").child("latitude").asDouble()
            ?: latitude,
        navigationLongitude = child("navigationLongitude").asDouble()
            ?: child("geocoding").child("navigationCoordinate").child("longitude").asDouble()
            ?: longitude,
        coordinatePrecisionLevel = child("coordinatePrecisionLevel").asString()
            ?: child("geocoding").child("accuracy").asString()
            ?: "unknown",
        coordinateStatus = child("coordinateStatus").asString()
            ?: child("geocoding").child("status").asString()
            ?: "legacy_unverified",
        coordinateSource = child("coordinateSource").asString()
            ?: child("geocoding").child("provider").asString(),
        phone = child("phone").asString(),
        segment = child("segment").asString(),
        status = child("status").asString(),
        notes = child("notes").asString(),
        importedAt = child("importedAt").asLong() ?: System.currentTimeMillis(),
        active = child("active").asBoolean() ?: true,
        opportunity = opportunity,
        cnpjCpf = child("cnpjCpf").asString(),
        externalId = child("externalId").asString()
            ?: child("minumCode").asString()
            ?: firebaseKey.takeIf { it.isNotBlank() },
        minumCode = child("minumCode").asString()
            ?: child("externalId").asString()
            ?: firebaseKey.takeIf { it.isNotBlank() },
        odooLeadId = child("odooLeadId").asLong()?.takeIf { it > 0L },
        odooExternalId = child("odooExternalId").asString(),
        email = child("email").asString(),
        responsavel = firstString("responsavel", "responsible", "responsable", "owner"),
        ultimaAtualizacao = child("ultimaAtualizacao").asString(),
        distributor = child("distributor").asString(),
        responsableSalesperson = firstString(
            "responsableSalesperson",
            "responsibleSalesperson",
            "salesperson",
            "vendedor"
        ),
        tags = child("tags").asString(),
        expectedRevenue = child("expectedRevenue").asString(),
        origem = child("origem").asString(),
        pipelineStage = child("pipelineStage").asString(),
        clientName = child("clientName").asString(),
        country = child("country").asString()
    )
}

private fun DataSnapshot.asString(): String? {
    return when (val rawValue = value) {
        is String -> rawValue.trim().takeIf { it.isNotBlank() }
        is Number, is Boolean -> rawValue.toString()
        else -> null
    }
}

private fun DataSnapshot.firstString(vararg keys: String): String? {
    return keys.asSequence()
        .mapNotNull { key -> child(key).asString() }
        .firstOrNull { it.isNotBlank() }
}

private fun DataSnapshot.asDouble(): Double? {
    return when (val rawValue = value) {
        is Number -> rawValue.toDouble()
        is String -> rawValue.trim().replace(",", ".").toDoubleOrNull()
        else -> null
    }
}

private fun DataSnapshot.asLong(): Long? {
    return when (val rawValue = value) {
        is Number -> rawValue.toLong()
        is String -> rawValue.trim().toLongOrNull()
        else -> null
    }
}

private fun DataSnapshot.asBoolean(): Boolean? {
    return when (val rawValue = value) {
        is Boolean -> rawValue
        is Number -> rawValue.toInt() != 0
        is String -> when (rawValue.trim().lowercase(Locale.ROOT)) {
            "true", "sim", "s", "1", "ativo", "active" -> true
            "false", "nao", "n", "0", "inativo", "inactive" -> false
            else -> null
        }
        else -> null
    }
}

private fun stableLongFromKey(key: String): Long {
    if (key.isBlank()) return 0L

    var hash = 1125899906842597L
    key.forEach { char -> hash = 31 * hash + char.code }
    return hash.absoluteValue
}
