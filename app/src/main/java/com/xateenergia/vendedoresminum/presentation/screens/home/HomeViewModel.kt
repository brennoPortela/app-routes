package com.xateenergia.vendedoresminum.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xateenergia.vendedoresminum.data.repository.CustomerRepository
import com.xateenergia.vendedoresminum.data.repository.PlannedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.SharedRouteRepository
import com.xateenergia.vendedoresminum.domain.model.SharedRouteAssignment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Painel inicial com os numeros guardados no aparelho. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    customerRepository: CustomerRepository,
    plannedRouteRepository: PlannedRouteRepository,
    sharedRouteRepository: SharedRouteRepository
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        customerRepository.observeCount().catch { emit(0) },
        plannedRouteRepository.observeSummaries()
            .map { it.size }
            .catch { emit(0) },
        sharedRouteRepository.observeAssignedRoutes().catch { emit(emptyList()) }
    ) { customerCount, routeCount, sharedRoutes ->
        HomeUiState(
            customerCount = customerCount,
            plannedRoutesCount = routeCount,
            sharedRoutes = sharedRoutes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}

data class HomeUiState(
    val customerCount: Int = 0,
    val plannedRoutesCount: Int = 0,
    val sharedRoutes: List<SharedRouteAssignment> = emptyList(),
    val isSyncingCustomers: Boolean = false,
    val syncMessage: String? = null
) {
    /** Rotas que ainda precisam ser cumpridas ou retomadas pelo vendedor. */
    val activeSharedRoutes: List<SharedRouteAssignment>
        get() = sharedRoutes.filter { route ->
            route.status.lowercase() !in setOf("completed", "concluida", "not_completed", "nao_concluida")
        }

    val assignedStopsCount: Int
        get() = activeSharedRoutes.sumOf { it.stops.size }
}
