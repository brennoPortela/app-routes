package com.xateenergia.vendedoresminum.presentation.screens.settings

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xateenergia.vendedoresminum.data.repository.CustomerRepository
import com.xateenergia.vendedoresminum.data.repository.PlannedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.SettingsRepository
import com.xateenergia.vendedoresminum.data.sync.OutboxScheduler
import com.xateenergia.vendedoresminum.data.sync.ServerSettings
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.OutboxSummary
import com.xateenergia.vendedoresminum.shared.field.ServerConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val customerRepository: CustomerRepository,
    private val plannedRouteRepository: PlannedRouteRepository,
    private val fieldVisitRepository: FieldVisitRepository,
    private val serverSettings: ServerSettings
) : ViewModel() {
    private val transient = MutableStateFlow(SettingsTransientState())
    private val sending = combine(
        serverSettings.config,
        fieldVisitRepository.observeOutboxSummary()
    ) { server, outbox -> server to outbox }

    val state: StateFlow<SettingsUiState> = combine(
        settingsRepository.defaultRadiusKm,
        settingsRepository.mapMode,
        settingsRepository.onlyActiveByDefault,
        transient,
        sending
    ) { radius, mapMode, onlyActive, transientState, (server, outbox) ->
        SettingsUiState(
            defaultRadiusKm = radius,
            mapMode = mapMode,
            onlyActiveByDefault = onlyActive,
            isClearing = transientState.isClearing,
            message = transientState.message,
            server = server,
            outbox = outbox
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setDefaultRadius(radiusKm: Double) {
        viewModelScope.launch {
            settingsRepository.setDefaultRadiusKm(radiusKm)
        }
    }

    fun setMapMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setMapMode(mode)
        }
    }

    fun setOnlyActiveByDefault(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.setOnlyActiveByDefault(value)
        }
    }

    fun saveServer(sellerName: String, address: String, accessToken: String) {
        val problem = serverSettings.save(sellerName, address, accessToken)
        if (problem == null) OutboxScheduler.scheduleNow(context)
        transient.update { it.copy(message = problem ?: "Dados de envio salvos.") }
    }

    /** Tenta agora tudo o que esta parado, inclusive o que o servidor recusou. */
    fun resendQueue() {
        viewModelScope.launch {
            fieldVisitRepository.retryRejected()
            OutboxScheduler.scheduleNow(context)
            transient.update { it.copy(message = "Envio pedido. Com internet, as visitas saem em instantes.") }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            transient.update { it.copy(isClearing = true, message = null) }
            runCatching {
                plannedRouteRepository.deleteAll()
                customerRepository.deleteAll()
            }.onSuccess {
                transient.update { it.copy(isClearing = false, message = "Rotas planejadas e clientes apagados. As visitas do campo continuam guardadas.") }
            }.onFailure { throwable ->
                Log.w("Settings", "Falha ao apagar os dados locais", throwable)
                transient.update {
                    it.copy(
                        isClearing = false,
                        message = "Não foi possível apagar os dados. Tente novamente."
                    )
                }
            }
        }
    }

    fun clearMessage() {
        transient.update { it.copy(message = null) }
    }
}

data class SettingsUiState(
    val defaultRadiusKm: Double = 5.0,
    val mapMode: String = "NORMAL",
    val onlyActiveByDefault: Boolean = true,
    val isClearing: Boolean = false,
    val message: String? = null,
    val server: ServerConfig = ServerConfig(),
    val outbox: OutboxSummary = OutboxSummary()
)

private data class SettingsTransientState(
    val isClearing: Boolean = false,
    val message: String? = null
)

