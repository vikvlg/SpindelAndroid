package ru.vik.spindel.core.network.api

import ru.vik.spindel.core.metrics.api.Metric

/** Удаленный источник данных для работы с метриками. **/
interface MetricsRemoteDataSource {
    suspend fun getMetricList(brewId: Long?): Result<List<Metric>>
//    fun setMetricBrew(metricId: Long, brewId: Long?)
//    fun setMetricBrew(metricIds: List<Long>, brewId: Long?)
}