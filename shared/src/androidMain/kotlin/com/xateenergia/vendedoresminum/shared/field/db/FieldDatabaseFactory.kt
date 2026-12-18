package com.xateenergia.vendedoresminum.shared.field.db

import android.content.Context
import androidx.room.Room

/** Banco do campo no armazenamento privado do app (fora do backup, ver data_extraction_rules). */
fun createFieldDatabase(context: Context): FieldDatabase {
    val appContext = context.applicationContext
    val file = appContext.getDatabasePath(FieldDatabase.FILE_NAME)
    return Room.databaseBuilder<FieldDatabase>(
        context = appContext,
        name = file.absolutePath
    ).buildFieldDatabase()
}
