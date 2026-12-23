package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.data.sync.ServerSyncGateway
import com.xateenergia.vendedoresminum.data.sync.SyncTestSettings
import com.xateenergia.vendedoresminum.shared.field.SimulatedSyncGateway
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * APK de debug: com o servidor preenchido em Configuracoes, envia de verdade.
 * Sem servidor (ou com "Simular falha" ligado), o envio e simulado.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncGatewayModule {
    @Provides
    @Singleton
    fun provideSyncGateway(settings: SyncTestSettings, server: ServerSyncGateway): SyncGateway {
        val simulated = SimulatedSyncGateway { settings.simulateFailure.value }
        return SyncGateway { kind, key, payload ->
            val target = if (server.isConfigured && !settings.simulateFailure.value) server else simulated
            target.send(kind, key, payload)
        }
    }
}
