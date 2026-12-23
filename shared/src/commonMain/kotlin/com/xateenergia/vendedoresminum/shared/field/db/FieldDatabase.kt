package com.xateenergia.vendedoresminum.shared.field.db

import androidx.room.AutoMigration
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
    version = 3,
    exportSchema = true,
    // 1 -> 2: coluna "attempt" em stop_progress e visit_photos (retorno ao cliente
    // ausente). Quem ja tinha dados fica na tentativa 1.
    // 2 -> 3: coluna "odooLeadId" em field_stops (nota no lead do Odoo).
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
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
