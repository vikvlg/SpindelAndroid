package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewStats

/** Локальный источник данных для работы с варками. **/
interface BrewsLocalDataSource {
    /** Наблюдает за списком варок. */
    fun observeBrews(): Flow<List<Brew>>

    /** Добавляет или обновляет список варок. */
    suspend fun addBrews(list: List<Brew>)

    /** Возвращает варку по идентификатору или `null`, если она не найдена. */
    suspend fun getBrew(brewId: Long): Brew?

    /** Возвращает статистику по варке или `null`, если данных о ней нет. */
    suspend fun getBrewDetails(brewId: Long): BrewStats?
}