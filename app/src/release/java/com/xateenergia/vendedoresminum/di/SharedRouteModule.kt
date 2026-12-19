package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.data.repository.NoSharedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.SharedRouteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** APK de release: sem backend, nenhuma rota atribuida. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SharedRouteModule {
    @Binds
    @Singleton
    abstract fun bindSharedRouteRepository(impl: NoSharedRouteRepository): SharedRouteRepository
}
