package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.shared.field.SendResult
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * APK de release: o backend ainda nao existe, entao nada sai do aparelho e
 * os itens ficam "Pendente de envio". O envio simulado nunca entra aqui.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncGatewayModule {
    @Provides
    @Singleton
    fun provideSyncGateway(): SyncGateway =
        SyncGateway { _, _, _ -> SendResult.Retry("Envio ainda não configurado") }
}
