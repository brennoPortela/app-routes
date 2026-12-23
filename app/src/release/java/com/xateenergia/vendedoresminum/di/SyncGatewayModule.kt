package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.data.sync.ServerSyncGateway
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * APK de release: envia pelo servidor preenchido em Configuracoes. Sem ele, nada
 * sai do aparelho e os itens ficam na fila. O envio simulado nunca entra aqui.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncGatewayModule {
    @Provides
    @Singleton
    fun provideSyncGateway(server: ServerSyncGateway): SyncGateway = server
}
