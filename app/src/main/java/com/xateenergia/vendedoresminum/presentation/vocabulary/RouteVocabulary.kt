package com.xateenergia.vendedoresminum.presentation.vocabulary

import com.xateenergia.vendedoresminum.presentation.theme.MinumRouteLimits
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import java.text.Normalizer
import java.util.Locale

/** Rotulo exibido ao vendedor e o tom da pilula correspondente. */
data class StatusLabel(val label: String, val tone: MinumTone)

/**
 * Vocabulario de rotas compartilhado com o backoffice (mockups de Rotas e
 * modulo `Rotas::` do fleet-routes-service). So traduz valores gravados em
 * rotulos e cores: nao altera nem interpreta regras de negocio.
 */
object RouteVocabulary {

    // Status da rota ------------------------------------------------------------

    val Planned = StatusLabel("Planejada", MinumTone.Neutral)
    val Assigned = StatusLabel("Atribuída", MinumTone.Info)
    val InProgress = StatusLabel("Em andamento", MinumTone.Mint)
    val Completed = StatusLabel("Concluída", MinumTone.Good)
    val NotCompleted = StatusLabel("Não realizada", MinumTone.Bad)

    /** Opcoes dos filtros de situacao, na mesma ordem do Historico do backoffice. */
    val RouteStatusFilters: List<StatusLabel> = listOf(Planned, Assigned, InProgress, Completed, NotCompleted)

    /**
     * Converte o status gravado (`planned`, `assigned`, `in_progress`,
     * `completed`, `not_completed` e as variantes antigas em portugues) no
     * rotulo do backoffice. Quando o status nao vem preenchido, usa os campos de
     * conclusao da rota, como o aplicativo ja fazia.
     */
    fun routeStatus(
        status: String?,
        isCompleted: Boolean = false,
        notCompletedReason: String? = null
    ): StatusLabel = when (normalize(status)) {
        "planned", "planejada" -> fallback(isCompleted, notCompletedReason, Planned)
        "assigned", "atribuida" -> Assigned
        "in_progress", "em_andamento", "started", "running" -> InProgress
        "completed", "concluida", "done" -> Completed
        "not_completed", "nao_concluida", "nao_realizada", "notdone" -> NotCompleted
        else -> fallback(isCompleted, notCompletedReason, Planned)
    }

    private fun fallback(isCompleted: Boolean, reason: String?, default: StatusLabel): StatusLabel = when {
        isCompleted -> Completed
        !reason.isNullOrBlank() -> NotCompleted
        else -> default
    }

    // Atendimento da parada -----------------------------------------------------

    val Visited = StatusLabel("Visitado", MinumTone.Good)
    val NotVisited = StatusLabel("Não visitado", MinumTone.Bad)
    val InVisit = StatusLabel("Em visita", MinumTone.Mint)
    val AwaitingFeedback = StatusLabel("Aguardando feedback", MinumTone.Caution)
    val Pending = StatusLabel("Pendente", MinumTone.Neutral)

    fun stopStatus(status: String?): StatusLabel = when (normalize(status)) {
        "visited", "visitado" -> Visited
        "not_visited", "nao_visitado" -> NotVisited
        "in_progress" -> InVisit
        "awaiting_feedback" -> AwaitingFeedback
        else -> Pending
    }

    // Proximidade do GPS a parada -------------------------------------------------

    /** Limites de `Rotas::HaversineDistance`, em metros. */
    const val PROXIMITY_ON_SITE_METERS = 150.0
    const val PROXIMITY_NEARBY_METERS = 500.0
    const val PROXIMITY_DISTANT_METERS = 1_500.0

    val Near = StatusLabel("Próximo", MinumTone.Good)
    val Nearby = StatusLabel("Nas proximidades", MinumTone.Info)
    val Distant = StatusLabel("Distante", MinumTone.Caution)
    val VeryDistant = StatusLabel("Muito distante", MinumTone.Bad)
    val Unavailable = StatusLabel("Indisponível", MinumTone.Neutral)

    fun proximity(meters: Double?): StatusLabel = when {
        meters == null || meters.isNaN() || meters.isInfinite() -> Unavailable
        meters <= PROXIMITY_ON_SITE_METERS -> Near
        meters <= PROXIMITY_NEARBY_METERS -> Nearby
        meters <= PROXIMITY_DISTANT_METERS -> Distant
        else -> VeryDistant
    }

    // Limite de paradas -------------------------------------------------------------

    const val MAX_STOPS = MinumRouteLimits.MAX_STOPS_PER_ROUTE

    /** Contador "X/24" usado onde o vendedor monta a sequencia, como em Criar rota. */
    fun stopCounter(count: Int): String = "$count/$MAX_STOPS"

    fun isOverStopLimit(count: Int): Boolean = count > MAX_STOPS

    // Trava de auditoria --------------------------------------------------------------

    private val executedRouteStatuses = setOf(
        "in_progress", "em_andamento", "started", "running",
        "completed", "concluida", "done",
        "not_completed", "nao_concluida", "nao_realizada", "notdone"
    )
    private val executedStopStatuses = setOf(
        "in_progress", "visited", "visitado", "not_visited", "nao_visitado", "awaiting_feedback"
    )

    /**
     * Mesma regra visual de `Rotas::Route#recorded_execution?`: ha execucao
     * registrada quando a rota ja saiu do planejamento ou alguma parada recebeu
     * check-in ou resultado. O backoffice trava essas rotas para auditoria.
     */
    fun hasRecordedExecution(
        routeStatus: String?,
        isCompleted: Boolean = false,
        notCompletedReason: String? = null,
        stopStatuses: Collection<String?> = emptyList()
    ): Boolean = isCompleted ||
        !notCompletedReason.isNullOrBlank() ||
        normalize(routeStatus) in executedRouteStatuses ||
        stopStatuses.any { normalize(it) in executedStopStatuses }

    const val AUDIT_LOCK_TITLE = "Rota com execução registrada (trava de auditoria)."
    const val AUDIT_LOCK_MESSAGE =
        "Já existe navegação, check-in ou feedback. Vendedor e paradas ficam protegidos " +
            "e a rota não pode ser alterada nem excluída."

    private fun normalize(value: String?): String {
        if (value.isNullOrBlank()) return ""
        val withoutAccents = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return withoutAccents.lowercase(Locale.ROOT).replace(Regex("[\\s-]+"), "_")
    }
}
