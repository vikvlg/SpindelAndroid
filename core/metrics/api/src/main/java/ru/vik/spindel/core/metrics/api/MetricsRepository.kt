package ru.vik.spindel.core.metrics.api

import kotlinx.coroutines.flow.Flow

interface MetricsRepository {
    /**
     * Наблюдает за метриками из локального источника данных.
     *
     * @param brewId Идентификатор варки; `null` — метрики, не привязанные ни к одной варке.
     */
    fun observeMetrics(brewId: Long?): Flow<List<Metric>>

    /**
     * Синхронизирует метрики с удалённым источником данных.
     *
     * @param brewId Идентификатор варки; `null` — метрики, не привязанные ни к одной варке.
     */
    suspend fun refreshMetrics(brewId: Long?): Result<Unit>

    /** Наблюдает за количеством метрик по варкам из локального источника данных. */
    fun observeCountsByBrew(): Flow<List<BrewMetricCount>>
}