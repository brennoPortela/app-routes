package com.xateenergia.vendedoresminum.di

import com.xateenergia.vendedoresminum.data.repository.SharedRouteRepository
import com.xateenergia.vendedoresminum.data.repository.TestRouteSharedRouteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** APK de debug: a rota do modo de teste aparece em "Meu dia". */
@Module
@InstallIn(SingletonComponent::class)
abstract class SharedRouteModule {
    @Binds
    @Singleton
    abstract fun bindSharedRouteRepository(impl: TestRouteSharedRouteRepository): SharedRouteRepository
}
