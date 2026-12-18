package com.xateenergia.vendedoresminum.shared.field.db

import androidx.room.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Banco do campo na pasta Documents do app. */
@OptIn(ExperimentalForeignApi::class)
fun createFieldDatabase(): FieldDatabase {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    val path = requireNotNull(documents?.path) { "Pasta Documents indisponivel" } +
        "/" + FieldDatabase.FILE_NAME
    return Room.databaseBuilder<FieldDatabase>(name = path).buildFieldDatabase()
}
