package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric

/** Локальный источник данных для работы с метриками. **/
interface MetricsLocalDataSource {
    fun observeMetrics(brewId: Long?): Flow<List<Metric>>
    suspend fun addMetrics(brewId: Long?, list: List<Metric>)
    fun observeCountsByBrew(): Flow<List<BrewMetricCount>>
}