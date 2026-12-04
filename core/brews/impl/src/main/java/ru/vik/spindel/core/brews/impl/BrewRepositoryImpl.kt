package ru.vik.spindel.core.brews.impl

import jakarta.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.network.api.BrewsRemoteDataSource

class BrewRepositoryImpl @Inject constructor(
    private val brewsLocalDs: BrewsLocalDataSource,
    private val brewsRemoteDs: BrewsRemoteDataSource,
) : BrewRepository {
    override fun observeBrews(): Flow<List<Brew>> = brewsLocalDs.observeBrews()

    override suspend fun refreshBrews(): Result<Unit> {
        return brewsRemoteDs.getBrewList().mapCatching { list ->
            brewsLocalDs.addBrews(list)
        }
    }

    override suspend fun getBrew(brewId: Long): Result<Brew> {
        try {
            val brew = brewsLocalDs.getBrew(brewId) ?: return Result.failure(Exception("Not found"))
            return Result.success(brew)
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            return Result.failure(ex)
        }
    }
}