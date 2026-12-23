package ru.vik.spindel.core.database.api

/**
 * Конфигурация хранилища.
 * Формат значения [connectionString] определяет конкретную имплементацию.
 */
interface StorageConfig {
    /** Строка подключения, например "room:brews.db". */
    val connectionString: String
}

/** Схемы строки подключения, поддерживаемые имплементациями хранилища. */
object StorageScheme {
    /** База данных Room: "room:<имя файла БД>". */
    const val ROOM = "room"
}