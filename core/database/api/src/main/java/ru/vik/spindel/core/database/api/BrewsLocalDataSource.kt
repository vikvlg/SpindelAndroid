package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.brews.api.Brew

/** Локальный источник данных для работы с варками. **/
interface BrewsLocalDataSource {
    fun observeBrews(): Flow<List<Brew>>
    suspend fun addBrews(list: List<Brew>)
    suspend fun getBrew(brewId: Long): Brew?
}