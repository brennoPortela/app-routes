package com.xateenergia.vendedoresminum.di

import android.content.Context
import com.xateenergia.vendedoresminum.data.sync.OutboxScheduler
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.OutboxProcessor
import com.xateenergia.vendedoresminum.shared.field.SyncGateway
import com.xateenergia.vendedoresminum.shared.field.db.FieldDatabase
import com.xateenergia.vendedoresminum.shared.field.db.createFieldDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.UUID
import javax.inject.Singleton

/**
 * Banco do campo (modulo comum), o repositorio que aplica as regras da visita
 * e a fila de envio. O [SyncGateway] vem de SyncGatewayModule, um por tipo de
 * build: os dois enviam pelo backend configurado; sem ele, o debug simula.
 */
@Module
@InstallIn(SingletonComponent::class)
object FieldModule {
    @Provides
    @Singleton
    fun provideFieldDatabase(@ApplicationContext context: Context): FieldDatabase =
        createFieldDatabase(context)

    @Provides
    @Singleton
    fun provideFieldVisitRepository(
        @ApplicationContext context: Context,
        database: FieldDatabase
    ): FieldVisitRepository =
        FieldVisitRepository(
            stopDao = database.stopDao(),
            progressDao = database.progressDao(),
            draftDao = database.draftDao(),
            photoDao = database.photoDao(),
            outboxDao = database.outboxDao(),
            now = System::currentTimeMillis,
            newId = { UUID.randomUUID().toString() },
            onOutboxChanged = { OutboxScheduler.schedule(context) }
        )

    @Provides
    @Singleton
    fun provideOutboxProcessor(database: FieldDatabase, gateway: SyncGateway): OutboxProcessor =
        OutboxProcessor(
            outboxDao = database.outboxDao(),
            gateway = gateway,
            now = System::currentTimeMillis
        )
}
