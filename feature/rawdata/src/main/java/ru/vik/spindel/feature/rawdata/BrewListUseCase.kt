package ru.vik.spindel.feature.rawdata

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.metrics.api.MetricsRepository

/** Сборные данные по варкам и метрикам. **/
class BrewListUseCase @Inject constructor(
    private val brewRepository: BrewRepository,
    private val metricsRepository: MetricsRepository,
) {
    operator fun invoke(): Flow<BrewListTuple> = brewRepository.observeBrews()
            .combine(metricsRepository.observeCountsByBrew()) { brews, brewMetrics ->
                val unassignedCount = brewMetrics.firstOrNull { it.brewId == null }?.count ?: 0
                val counts = brewMetrics.associate { it.brewId to it.count }
                BrewListTuple(
                    unassignedCount,
                    brews.map { brew -> brew.toBrewUi(counts[brew.id] ?: 0) }
                )
            }
}

/** Кортеж данных по метрикам варок. **/
data class BrewListTuple(
    /** Количество метрик, не привязанных ни к одной варке. **/
    val unassignedCount: Int,
    /** Список варок. **/
    val brews: List<BrewUi>,
)
