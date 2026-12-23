package com.xateenergia.vendedoresminum.shared.field

import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopProgress
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Resultado de uma parada encerrada, como fica guardado na fila de envio.
 *
 * E o registro interno do app; [HttpSyncGateway] converte para o formato do backend.
 */
@Serializable
data class VisitRecord(
    @SerialName("record_id") val recordId: String,
    @SerialName("route_id") val routeId: String,
    @SerialName("stop_id") val stopId: String,
    /** "visited" (check-out com feedback) ou "absent" (visita nao realizada). */
    val outcome: String,
    @SerialName("check_in_at") val checkInAtMillis: Long? = null,
    @SerialName("check_out_at") val checkOutAtMillis: Long? = null,
    @SerialName("stay_seconds") val staySeconds: Long? = null,
    val feedback: String? = null,
    val reason: String? = null,
    @SerialName("reason_note") val reasonNote: String? = null,
    @SerialName("photo_ids") val photoIds: List<String> = emptyList(),
    @SerialName("closed_at") val closedAtMillis: Long,
    /** 1 na primeira ida; 2, 3... quando o vendedor volta a um cliente ausente. */
    val attempt: Int = 1,
    /** ID do lead no Odoo quando a visita foi encerrada; null se a parada nao tinha. */
    @SerialName("odoo_lead_id") val odooLeadId: Long? = null
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val KIND = "visit_closed"

        private val json = Json { encodeDefaults = true }

        fun fromJson(value: String): VisitRecord = json.decodeFromString(serializer(), value)

        /**
         * Uma chave por tentativa: encerrar de novo a mesma tentativa nunca gera um
         * segundo envio. A primeira tentativa mantem a chave antiga, sem sufixo, para
         * nao duplicar o que ja estava na fila antes desta regra.
         */
        fun keyFor(routeId: String, stopId: String, attempt: Int = 1): String =
            if (attempt <= 1) "visit:$routeId:$stopId" else "visit:$routeId:$stopId:$attempt"

        /** null quando a parada ainda nao foi encerrada. */
        fun from(
            routeId: String,
            stopId: String,
            progress: StopProgress,
            photoIds: List<String>,
            odooLeadId: Long? = null
        ): VisitRecord? {
            val closedAt = progress.closedAtMillis ?: return null
            val outcome = when (progress.phase) {
                StopPhase.VISITED -> "visited"
                StopPhase.ABSENT -> "absent"
                else -> return null
            }
            return VisitRecord(
                recordId = keyFor(routeId, stopId, progress.attempt),
                routeId = routeId,
                stopId = stopId,
                outcome = outcome,
                checkInAtMillis = progress.checkInAtMillis.takeIf { outcome == "visited" },
                checkOutAtMillis = progress.checkOutAtMillis,
                staySeconds = progress.stayDurationSeconds,
                feedback = progress.feedback,
                reason = progress.reason?.wireValue,
                reasonNote = progress.reasonNote,
                photoIds = photoIds,
                closedAtMillis = closedAt,
                attempt = progress.attempt,
                odooLeadId = odooLeadId
            )
        }
    }
}
