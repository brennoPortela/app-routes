package com.xateenergia.vendedoresminum.data.repository

import android.content.Context
import com.xateenergia.vendedoresminum.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Entrega a chave do Google usada no cálculo de rota.
 *
 * BACKEND SIMULADO: por enquanto a chave vem do `local.properties`
 * (`GOOGLE_MAPS_API_KEY`), embutida no APK. Ainda não foi decidido como o
 * backend vai guardar e entregar essa chave; quando for, troque só esta
 * implementação (por exemplo, uma Cloud Function que devolve a chave ou que
 * faz o próprio cálculo da rota).
 */
interface RoutesCredentialsProvider {
    suspend fun googleApiKey(): String
}

@Singleton
class SimulatedBackendCredentialsProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : RoutesCredentialsProvider {
    override suspend fun googleApiKey(): String {
        return context.getString(R.string.google_maps_api_key).trim()
    }
}
