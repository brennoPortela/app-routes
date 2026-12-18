package com.xateenergia.vendedoresminum.shared.field.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Banco do trabalho de campo, igual no Android e no iOS: paradas do dia,
 * etapa de cada parada, rascunhos, fotos e a fila de envio.
 * Tudo funciona sem internet; a fila envia quando houver conexao.
 */
@Database(
    entities = [
        FieldStopEntity::class,
        StopProgressEntity::class,
        VisitDraftEntity::class,
        VisitPhotoEntity::class,
        OutboxEntity::class
    ],
    version = 1,
    exportSchema = true
)
@ConstructedBy(FieldDatabaseConstructor::class)
abstract class FieldDatabase : RoomDatabase() {
    abstract fun stopDao(): FieldStopDao
    abstract fun progressDao(): StopProgressDao
    abstract fun draftDao(): VisitDraftDao
    abstract fun photoDao(): VisitPhotoDao
    abstract fun outboxDao(): OutboxDao

    companion object {
        const val FILE_NAME = "campo.db"
    }
}

/** O Room gera a implementacao de cada plataforma. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object FieldDatabaseConstructor : RoomDatabaseConstructor<FieldDatabase> {
    override fun initialize(): FieldDatabase
}

/** Termina de montar o banco com o mesmo SQLite nas duas plataformas. */
fun RoomDatabase.Builder<FieldDatabase>.buildFieldDatabase(): FieldDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.Default)
        .build()
