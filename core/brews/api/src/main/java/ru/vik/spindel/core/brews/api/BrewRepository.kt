package ru.vik.spindel.core.brews.api

import kotlinx.coroutines.flow.Flow

interface BrewRepository {
    /** Наблюдает за списком варок из локального источника данных. */
    fun observeBrews(): Flow<List<Brew>>

    /** Синхронизирует список варок с удалённым источником данных. */
    suspend fun refreshBrews(): Result<Unit>

    /** Возвращает варку по идентификатору из локального источника данных. */
    suspend fun getBrew(brewId: Long): Result<Brew>

    /** Возвращает статистику по варке из локального источника данных. */
    suspend fun getBrewStats(brewId: Long): Result<BrewStats>
}