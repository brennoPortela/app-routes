package com.xateenergia.vendedoresminum.data.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Chave do modo de teste: faz o envio simulado falhar, para ver a fila
 * "Pendente de envio" e a nova tentativa. So o APK de debug le esta chave.
 */
@Singleton
class SyncTestSettings @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("sync_test", Context.MODE_PRIVATE)
    private val _simulateFailure = MutableStateFlow(preferences.getBoolean(KEY_SIMULATE_FAILURE, false))
    val simulateFailure: StateFlow<Boolean> = _simulateFailure.asStateFlow()

    fun setSimulateFailure(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_SIMULATE_FAILURE, enabled).apply()
        _simulateFailure.value = enabled
    }

    private companion object {
        const val KEY_SIMULATE_FAILURE = "simulate_failure"
    }
}
