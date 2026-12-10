package com.xateenergia.vendedoresminum.di

import android.content.Context
import com.xateenergia.vendedoresminum.R
import com.xateenergia.vendedoresminum.data.repository.GoogleRoutesRepository
import com.xateenergia.vendedoresminum.data.repository.MapboxDirectionsRepository
import com.xateenergia.vendedoresminum.data.repository.RoutesCredentialsProvider
import com.xateenergia.vendedoresminum.data.repository.SimulatedBackendCredentialsProvider
import com.xateenergia.vendedoresminum.data.repository.SimulatedDirectionsRepository
import com.xateenergia.vendedoresminum.domain.repository.DirectionsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Escolhe quem calcula a rota, pelo `ROUTES_PROVIDER` do `local.properties`:
 * `google` (padrão), `mapbox` (o cálculo antigo, mantido enquanto o Google é
 * validado) ou `simulado` (linhas retas, para demonstração).
 */
@Module
@InstallIn(SingletonComponent::class)
object DirectionsModule {
    @Provides
    @Singleton
    fun provideDirectionsRepository(
        @ApplicationContext context: Context,
        google: Provider<GoogleRoutesRepository>,
        mapbox: Provider<MapboxDirectionsRepository>,
        simulated: Provider<SimulatedDirectionsRepository>
    ): DirectionsRepository {
        return when (context.getString(R.string.routes_provider).trim().lowercase()) {
            "mapbox" -> mapbox.get()
            "simulado" -> simulated.get()
            else -> google.get()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RoutesCredentialsModule {
    @Binds
    abstract fun bindRoutesCredentialsProvider(
        impl: SimulatedBackendCredentialsProvider
    ): RoutesCredentialsProvider
}
