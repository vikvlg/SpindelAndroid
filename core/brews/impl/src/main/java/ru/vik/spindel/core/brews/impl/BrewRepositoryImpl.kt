package ru.vik.spindel.core.brews.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewException
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.network.api.BrewsRemoteDataSource

class BrewRepositoryImpl @Inject constructor(
    private val brewsLocalDs: BrewsLocalDataSource,
    private val brewsRemoteDs: BrewsRemoteDataSource,
) : BrewRepository {
    override fun observeBrews(): Flow<List<Brew>> = brewsLocalDs.observeBrews()

    override suspend fun refreshBrews(): Result<Unit> = suspendRunCatching {
        val brews = brewsRemoteDs.getBrewList().getOrElse { throw BrewException.Network(it) }
        saveBrews(brews)
    }

    override suspend fun getBrew(brewId: Long): Result<Brew> = suspendRunCatching {
        brewsLocalDs.getBrew(brewId) ?: throw BrewException.NotFound(brewId)
    }

    override suspend fun getBrewStats(brewId: Long): Result<BrewStats> = suspendRunCatching {
        brewsLocalDs.getBrewDetails(brewId) ?: throw BrewException.StatsNotFound(brewId)
    }

    private suspend fun saveBrews(brews: List<Brew>) = suspendRunCatching {
            brewsLocalDs.addBrews(brews)
        }.onFailure { e ->
            throw BrewException.Storage(e)
        }
}