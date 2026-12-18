package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.data.sync.SyncTestSettings
import com.xateenergia.vendedoresminum.shared.field.SimulatedSyncGateway
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** APK de debug: envio simulado, confirma em alguns segundos ou falha quando pedido. */
@Module
@InstallIn(SingletonComponent::class)
object SyncGatewayModule {
    @Provides
    @Singleton
    fun provideSyncGateway(settings: SyncTestSettings): SyncGateway =
        SimulatedSyncGateway { settings.simulateFailure.value }
}
