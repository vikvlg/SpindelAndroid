package ru.vik.spindel.core.metrics.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.api.MetricsLocalDataSource
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.api.MetricsException
import ru.vik.spindel.core.metrics.api.MetricsRepository
import ru.vik.spindel.core.network.api.MetricsRemoteDataSource

class MetricsRepositoryImpl @Inject constructor(
    private val metricsLocalDs: MetricsLocalDataSource,
    private val metricsRemoteDs: MetricsRemoteDataSource,
) : MetricsRepository {
    override fun observeMetrics(brewId: Long?): Flow<List<Metric>> = metricsLocalDs.observeMetrics(brewId)

    override suspend fun refreshMetrics(brewId: Long?): Result<Unit> = suspendRunCatching {
        val metrics = metricsRemoteDs.getMetricList(brewId).getOrElse { throw MetricsException.Network(it) }
        saveMetrics(brewId, metrics)
    }

    override fun observeCountsByBrew(): Flow<List<BrewMetricCount>> = metricsLocalDs.observeCountsByBrew()

    private suspend fun saveMetrics(brewId: Long?, metrics: List<Metric>) = suspendRunCatching {
        metricsLocalDs.addMetrics(brewId, metrics)
    }.onFailure { e ->
        throw MetricsException.Storage(e)
    }
}