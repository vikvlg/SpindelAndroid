package ru.vik.spindel.core.metrics.api

/**
 * Количество метрик по варке.
 *
 * @property brewId Идентификатор варки; `null` — метрики, не привязанные ни к одной варке.
 * @property count Количество метрик.
 */
data class BrewMetricCount(
    val brewId: Long?,
    val count: Int,
)