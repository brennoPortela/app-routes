package com.xateenergia.vendedoresminum.di

import android.content.Context
import com.xateenergia.vendedoresminum.shared.field.FieldVisitRepository
import com.xateenergia.vendedoresminum.shared.field.db.FieldDatabase
import com.xateenergia.vendedoresminum.shared.field.db.createFieldDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.UUID
import javax.inject.Singleton

/** Banco do campo (modulo comum) e o repositorio que aplica as regras da visita. */
@Module
@InstallIn(SingletonComponent::class)
object FieldModule {
    @Provides
    @Singleton
    fun provideFieldDatabase(@ApplicationContext context: Context): FieldDatabase =
        createFieldDatabase(context)

    @Provides
    @Singleton
    fun provideFieldVisitRepository(database: FieldDatabase): FieldVisitRepository =
        FieldVisitRepository(
            stopDao = database.stopDao(),
            progressDao = database.progressDao(),
            draftDao = database.draftDao(),
            photoDao = database.photoDao(),
            outboxDao = database.outboxDao(),
            now = System::currentTimeMillis,
            newId = { UUID.randomUUID().toString() }
        )
}
