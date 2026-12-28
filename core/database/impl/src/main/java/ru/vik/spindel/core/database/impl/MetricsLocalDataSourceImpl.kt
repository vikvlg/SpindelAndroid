package ru.vik.spindel.core.database.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.vik.spindel.core.database.api.MetricsLocalDataSource
import ru.vik.spindel.core.database.impl.model.BrewMetricCountTuple
import ru.vik.spindel.core.database.impl.model.MetricDto
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric

class MetricsLocalDataSourceImpl @Inject internal constructor(
    private val metricDao: MetricDao,
) : MetricsLocalDataSource {
    override fun observeMetrics(brewId: Long?): Flow<List<Metric>> {
        return metricDao.observe(brewId).map(List<MetricDto>::toMetricDomain)
    }

    override suspend fun addMetrics(
        brewId: Long?,
        list: List<Metric>
    ) {
        val dtoList = list.map { it.toMetricDto(brewId) }
        metricDao.upsertAll(dtoList)
    }

    override suspend fun removeMetrics(ids: List<Long>) {
        metricDao.deleteByIds(ids)
    }

    override suspend fun updateBrewId(ids: List<Long>, brewId: Long?) {
        metricDao.updateBrewId(ids, brewId)
    }

    override fun observeCountsByBrew(): Flow<List<BrewMetricCount>> {
        return metricDao.observeMetricCounts().map(List<BrewMetricCountTuple>::toBrewMetricCountDomain)
    }
}