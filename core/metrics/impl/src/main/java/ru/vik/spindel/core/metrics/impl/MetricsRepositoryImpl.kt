package ru.vik.spindel.core.metrics.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.api.MetricLocalDataSource
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.api.MetricsRepository
import ru.vik.spindel.core.network.api.NetworkRepository

class MetricsRepositoryImpl @Inject constructor(
    private val dataSource: MetricLocalDataSource,
    private val network: NetworkRepository
) : MetricsRepository {
    override fun observeMetrics(brewId: Long?): Flow<List<Metric>> = dataSource.observeMetrics(brewId)

    override suspend fun refreshMetrics(brewId: Long?): Result<Unit> {
        return network.getMetricList(brewId).mapCatching { list ->
            dataSource.addMetrics(brewId, list)
        }
    }

    override fun observeCountsByBrew(): Flow<List<BrewMetricCount>> = dataSource.observeCountsByBrew()
}