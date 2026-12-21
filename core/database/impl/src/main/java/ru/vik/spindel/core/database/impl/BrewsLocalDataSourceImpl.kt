package ru.vik.spindel.core.database.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.database.impl.model.BrewDto

class BrewsLocalDataSourceImpl @Inject internal constructor(
    private val brewDao: BrewDao,
    private val metricDao: MetricDao,
) : BrewsLocalDataSource {
    override fun observeBrews(): Flow<List<Brew>> {
        return brewDao.observeAll().map(List<BrewDto>::toBrewDomain)
    }

    override suspend fun addBrews(list: List<Brew>) {
        val dtoList = list.map { it.toBrewDto() }
        brewDao.upsertAll(dtoList)
    }

    override suspend fun getBrew(brewId: Long): Brew? {
        return brewDao.get(brewId)?.toBrewDomain()
    }

    override suspend fun getBrewDetails(brewId: Long): BrewStats? {
        return metricDao.getBrewMetricStats(brewId)?.toBrewStats()
    }
}