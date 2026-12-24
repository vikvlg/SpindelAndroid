package ru.vik.spindel.core.brews.api

/**
 * Статистика по варке: экстремальные значения измеряемых параметров.
 *
 * @property brewId Идентификатор варки.
 * @property minGravity Минимальная плотность сусла, в %.
 * @property maxGravity Максимальная плотность сусла, в %.
 * @property minTemperature Минимальная температура ферментации, в градусах Цельсия.
 * @property maxTemperature Максимальная температура ферментации, в градусах Цельсия.
 * @property duration Продолжительность ферментации, в днях.
 */
data class BrewStats(
    val brewId: Long,
    val minGravity: Double,
    val maxGravity: Double,
    val minTemperature: Double,
    val maxTemperature: Double,
    val duration: Int,
)
