package com.xateenergia.vendedoresminum.presentation.screenshots

import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.FirebaseRouteStopSummary
import com.xateenergia.vendedoresminum.domain.model.FirebaseRouteSummary
import com.xateenergia.vendedoresminum.domain.model.NearbyCustomer
import com.xateenergia.vendedoresminum.domain.model.RouteInstruction
import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import com.xateenergia.vendedoresminum.domain.model.SharedRouteStop
import com.xateenergia.vendedoresminum.domain.model.VisitAttendance
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus

/**
 * Dados ficticios para as capturas de tela. Nomes, telefones e enderecos sao
 * inventados; nenhum dado vem do Firebase ou da carteira real.
 */
internal object ScreenshotFixtures {

    /** 10/12/2026 09:30 (horario de Brasilia), fixo para as capturas nao variarem. */
    const val NOW_MILLIS = 1_796_905_800_000L
    const val TODAY = "2026-12-10"

    val origin = Coordinate(-3.7319, -38.5267)

    val customers: List<Customer> = listOf(
        customer(1, "Padaria Pão Dourado", "Av. Santos Dumont, 1500", "Aldeota", "Varejo alimentar", "(85) 3224-1010"),
        customer(2, "Mercadinho Boa Vista", "Rua Barbosa de Freitas, 820", "Meireles", "Varejo alimentar", "(85) 3261-2020"),
        customer(3, "Farmácia Vida Plena", "Rua Tibúrcio Cavalcante, 310", "Aldeota", "Farmácia", "(85) 3244-3030"),
        customer(4, "Oficina Dois Irmãos", "Rua José Vilar, 95", "Dionísio Torres", "Serviços automotivos", null),
        customer(5, "Restaurante Sabor do Sertão", "Av. Dom Luís, 1200", "Meireles", "Alimentação", "(85) 3267-5050"),
        customer(6, "Lavanderia Bem Limpo", "Rua Silva Paulet, 450", "Aldeota", "Serviços", "(85) 3224-6060"),
        customer(7, "Academia Corpo Ativo", "Av. Desembargador Moreira, 2100", "Dionísio Torres", "Academia", "(85) 3272-7070"),
        customer(8, "Pet Shop Amigo Fiel", "Rua Canuto de Aguiar, 600", "Meireles", "Pet", "(85) 3242-8080")
    )

    private fun customer(
        id: Long,
        name: String,
        address: String,
        district: String,
        segment: String,
        phone: String?
    ) = Customer(
        id = id,
        name = name,
        address = "$address - $district",
        city = "Fortaleza",
        state = "CE",
        latitude = origin.latitude + id * 0.0011,
        longitude = origin.longitude - id * 0.0009,
        phone = phone,
        segment = segment,
        status = "Ativo",
        importedAt = NOW_MILLIS,
        clientName = "Responsável ${name.substringBefore(' ')}",
        cnpjCpf = "12.345.678/0001-${10 + id}",
        minumCode = "MN-${1000 + id}",
        email = "contato${id}@exemplo.com.br",
        responsableSalesperson = "Vendedor de teste",
        pipelineStage = "Proposta enviada",
        expectedRevenue = "R$ 12.500,00",
        distributor = "Enel CE"
    )

    private fun stop(index: Int, status: String, outcome: String? = null) = SharedRouteStop(
        id = "stop-$index",
        customer = customers[index],
        order = index + 1,
        status = status,
        feedback = if (status == "visited") "Cliente pediu proposta atualizada." else null,
        commercialOutcome = outcome
    )

    val routeInProgress = SharedRouteAssignment(
        id = "route-aldeota",
        name = "Aldeota e Meireles - quinta",
        sellerUid = "seller",
        sellerName = "Vendedor de teste",
        state = "CE",
        dueDate = TODAY,
        targetCompletionPercent = 80,
        notes = "Priorize os clientes com proposta enviada. Leve o material da campanha de dezembro.",
        estimatedDistanceMeters = 18_400.0,
        estimatedDurationSeconds = 3_300.0,
        status = "in_progress",
        startedAt = NOW_MILLIS - 75 * 60_000L,
        stops = listOf(
            stop(0, "visited", "Interessado"),
            stop(1, "visited", "Proposta solicitada"),
            stop(2, "not_visited"),
            stop(3, "assigned"),
            stop(4, "assigned"),
            stop(5, "assigned"),
            stop(6, "assigned")
        )
    )

    val routeAssigned = SharedRouteAssignment(
        id = "route-dionisio",
        name = "Dionísio Torres - sexta",
        sellerUid = "seller",
        dueDate = "2026-12-11",
        targetCompletionPercent = 90,
        estimatedDistanceMeters = 9_800.0,
        estimatedDurationSeconds = 2_100.0,
        status = "assigned",
        stops = listOf(stop(3, "assigned"), stop(6, "assigned"), stop(7, "assigned"))
    )

    val routeCompleted = SharedRouteAssignment(
        id = "route-centro",
        name = "Centro - segunda",
        sellerUid = "seller",
        dueDate = "2026-12-07",
        estimatedDistanceMeters = 12_100.0,
        estimatedDurationSeconds = 2_700.0,
        status = "completed",
        completedAt = NOW_MILLIS - 3 * 86_400_000L,
        stops = listOf(stop(0, "visited"), stop(1, "visited"), stop(4, "visited"))
    )

    val sharedRoutes = listOf(routeInProgress, routeAssigned, routeCompleted)

    val historyRoutes = listOf(
        FirebaseRouteSummary(
            id = "h1", name = "Aldeota - manhã", mainCustomerName = "Padaria Pão Dourado",
            radiusKm = 5.0, createdAt = NOW_MILLIS - 86_400_000L, isCompleted = true,
            notCompletedReason = null, stopCount = 4, status = "completed",
            distanceMeters = 14_200.0, durationSeconds = 3_000.0
        ),
        FirebaseRouteSummary(
            id = "h2", name = "Meireles - tarde", mainCustomerName = "Mercadinho Boa Vista",
            radiusKm = 2.0, createdAt = NOW_MILLIS - 2 * 86_400_000L, isCompleted = false,
            notCompletedReason = "Chuva forte, clientes fechados", stopCount = 3, status = "not_completed",
            distanceMeters = 6_900.0, durationSeconds = 1_500.0
        ),
        FirebaseRouteSummary(
            id = "h3", name = "Dionísio Torres", mainCustomerName = "Oficina Dois Irmãos",
            radiusKm = 5.0, createdAt = NOW_MILLIS - 3 * 3_600_000L, isCompleted = false,
            notCompletedReason = null, stopCount = 3, status = "in_progress",
            distanceMeters = 9_100.0, durationSeconds = 2_200.0
        )
    )

    val historyStops: Map<String, List<FirebaseRouteStopSummary>> = mapOf(
        "h1" to listOf(
            historyStop("h1", 1, 0, "visited", "Cliente interessado, pediu simulação."),
            historyStop("h1", 2, 1, "visited", "Proposta entregue ao responsável."),
            historyStop("h1", 3, 2, "not_visited", "Estabelecimento fechado."),
            historyStop("h1", 4, 4, "visited", null)
        ),
        "h2" to listOf(
            historyStop("h2", 1, 1, "not_visited", "Responsável ausente."),
            historyStop("h2", 2, 5, "pending", null),
            historyStop("h2", 3, 7, "pending", null)
        ),
        "h3" to listOf(
            historyStop("h3", 1, 3, "visited", "Retornar na próxima semana."),
            historyStop("h3", 2, 6, "pending", null),
            historyStop("h3", 3, 7, "pending", null)
        )
    )

    /** [order] comeca em 1, como o SavePlannedRouteUseCase grava. */
    private fun historyStop(routeId: String, order: Int, index: Int, status: String, feedback: String?) =
        FirebaseRouteStopSummary(
            routeId = routeId,
            customerId = customers[index].id.toString(),
            orderIndex = order,
            distanceMeters = 850.0 + index * 420,
            visitStatus = status,
            feedback = feedback,
            feedbackAt = feedback?.let { NOW_MILLIS - 86_400_000L + index * 1_800_000L },
            feedbackLatitude = null,
            feedbackLongitude = null,
            customerName = customers[index].clientName,
            companyName = customers[index].name,
            phone = customers[index].phone
        )

    val nearby: List<NearbyCustomer> = customers.mapIndexed { index, customer ->
        NearbyCustomer(customer = customer, distanceMeters = 140.0 + index * 380.0)
    }

    val optimized: List<NearbyCustomer> = listOf(0, 2, 1, 4, 5).mapIndexed { order, index ->
        nearby[index].copy(selected = true, routeOrder = order + 1)
    }

    val instructions = listOf(
        RouteInstruction("Siga pela Av. Santos Dumont em direção ao leste", 1_200.0, 240.0),
        RouteInstruction("Vire à direita na Rua Barbosa de Freitas", 650.0, 120.0),
        RouteInstruction("Na rotatória, pegue a 2ª saída", 900.0, 180.0),
        RouteInstruction("O destino estará à esquerda", 300.0, 60.0)
    )

    val nearCustomerLocation = Coordinate(customers[0].latitude + 0.0009, customers[0].longitude)

    fun attendance(
        status: VisitAttendanceStatus,
        checkInMinutesAgo: Int,
        durationMinutes: Long? = null,
        feedback: String? = null,
        outcome: String? = null,
        nextAction: String? = null
    ) = VisitAttendance(
        id = "att-$checkInMinutesAgo",
        routeId = "route-aldeota",
        stopId = "stop-0",
        customerId = customers[0].id,
        customerName = customers[0].name,
        status = status,
        checkInAt = NOW_MILLIS - checkInMinutesAgo * 60_000L,
        checkInLocation = nearCustomerLocation,
        checkInAccuracyMeters = 12f,
        checkInDistanceToCustomerMeters = 96.0,
        checkOutAt = durationMinutes?.let { NOW_MILLIS - (checkInMinutesAgo - it) * 60_000L },
        checkOutLocation = durationMinutes?.let { nearCustomerLocation },
        checkOutAccuracyMeters = durationMinutes?.let { 10f },
        checkOutDistanceToCustomerMeters = durationMinutes?.let { 88.0 },
        visitDurationSeconds = durationMinutes?.let { it * 60 },
        feedback = feedback,
        commercialOutcome = outcome,
        nextAction = nextAction,
        nextActionDueDate = nextAction?.let { "2026-12-17" }
    )
}
