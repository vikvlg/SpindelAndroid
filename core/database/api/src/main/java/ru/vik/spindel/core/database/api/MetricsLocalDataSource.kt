package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric

/** Локальный источник данных для работы с метриками. **/
interface MetricsLocalDataSource {
    /**
     * Наблюдает за метриками.
     *
     * @param brewId Идентификатор варки; `null` — метрики, не привязанные ни к одной варке.
     */
    fun observeMetrics(brewId: Long?): Flow<List<Metric>>

    /**
     * Сохраняет метрики, привязывая их к варке.
     *
     * @param brewId Идентификатор варки; `null` — метрики, не привязанные ни к одной варке.
     * @param list Сохраняемые метрики.
     */
    suspend fun addMetrics(brewId: Long?, list: List<Metric>)

    /**
     * Удаляет метрики по списку идентификаторов.
     *
     * @param ids Идентификаторы удаляемых метрик.
     */
    suspend fun removeMetrics(ids: List<Long>)

    /**
     * Изменяет варку, к которой привязаны метрики, по списку идентификаторов.
     *
     * @param ids Идентификаторы метрик для изменения привязки.
     * @param brewId Новое значение идентификатора варки; `null` — метрики не привязаны ни к одной варке.
     */
    suspend fun updateBrewId(ids: List<Long>, brewId: Long?)

    /** Наблюдает за количеством метрик по варкам. */
    fun observeCountsByBrew(): Flow<List<BrewMetricCount>>
}