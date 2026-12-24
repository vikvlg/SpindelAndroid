package ru.vik.spindel.core.metrics.api

import java.time.LocalDateTime

/**
 * Измерение сусла.
 *
 * @property id Идентификатор метрики.
 * @property date Время измерения.
 * @property gravity Плотность сусла, в %.
 * @property temperature Температура сусла, в градусах Цельсия.
 */
data class Metric(
    val id: Long,
    val date: LocalDateTime,
    val gravity: Double,
    val temperature: Double,
)