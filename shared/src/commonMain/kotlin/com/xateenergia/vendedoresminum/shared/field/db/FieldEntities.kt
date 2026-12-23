package com.xateenergia.vendedoresminum.shared.field.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Parada de uma rota do dia, guardada no aparelho. So a coordenada e obrigatoria. */
@Entity(tableName = "field_stops", primaryKeys = ["routeId", "stopId"])
data class FieldStopEntity(
    val routeId: String,
    val stopId: String,
    val position: Int,
    val latitude: Double,
    val longitude: Double,
    val customerName: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val reference: String? = null,
    val meterCode: String? = null,
    val consumptionKwh: Double? = null,
    /** ID do lead (crm.lead) no Odoo. Coluna nova na versao 3 do banco. */
    val odooLeadId: Long? = null
)

/** Etapa de cada parada (ver StopProgress). Sobrevive a fechar o app e a reiniciar o aparelho. */
@Entity(tableName = "stop_progress", primaryKeys = ["routeId", "stopId"])
data class StopProgressEntity(
    val routeId: String,
    val stopId: String,
    val phase: String,
    val checkInAtMillis: Long? = null,
    val checkOutAtMillis: Long? = null,
    val feedback: String? = null,
    val reason: String? = null,
    val reasonNote: String? = null,
    val closedAtMillis: Long? = null,
    val updatedAtMillis: Long,
    /** Tentativa atual (StopProgress.attempt). Coluna nova na versao 2 do banco. */
    @ColumnInfo(defaultValue = "1") val attempt: Int = 1
)

/** Rascunho da visita, salvo enquanto o vendedor escreve ou dita. */
@Entity(tableName = "visit_drafts", primaryKeys = ["routeId", "stopId"])
data class VisitDraftEntity(
    val routeId: String,
    val stopId: String,
    val feedback: String = "",
    val reason: String? = null,
    val reasonNote: String? = null,
    val updatedAtMillis: Long
)

/**
 * Foto da visita (opcional, ate 3 por tentativa). O arquivo fica no aparelho; aqui
 * so o caminho. As fotos de uma ausencia nao contam para a tentativa seguinte.
 */
@Entity(
    tableName = "visit_photos",
    indices = [Index(value = ["routeId", "stopId"])]
)
data class VisitPhotoEntity(
    @PrimaryKey val id: String,
    val routeId: String,
    val stopId: String,
    val filePath: String,
    val createdAtMillis: Long,
    /** Tentativa em que a foto foi tirada. Coluna nova na versao 2 do banco. */
    @ColumnInfo(defaultValue = "1") val attempt: Int = 1
)

/**
 * Fila de envio. [id] e a chave de idempotencia: reenviar o mesmo item nao
 * duplica nada do outro lado, entao a fila pode tentar de novo sem medo.
 */
@Entity(
    tableName = "outbox",
    indices = [Index(value = ["status", "createdAtMillis"])]
)
data class OutboxEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val routeId: String,
    val stopId: String,
    val payloadJson: String,
    val status: String,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val sentAtMillis: Long? = null
)
