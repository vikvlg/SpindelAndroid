package ru.vik.spindel.core.network.fake

import jakarta.inject.Inject
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.testdata.generateFermentationMetrics
import ru.vik.spindel.core.metrics.testdata.generateTrashMetrics
import ru.vik.spindel.core.network.api.BrewsRemoteDataSource
import ru.vik.spindel.core.network.api.MetricsRemoteDataSource
import java.time.LocalDateTime
import kotlin.random.Random

/** Удаленный источник фейковых данных для работы с метриками. **/
class MetricsRemoteDataSourceFake @Inject constructor(
    private val brewDs: BrewsRemoteDataSource
) : MetricsRemoteDataSource {
    override suspend fun getMetricList(brewId: Long?): Result<List<Metric>> = suspendRunCatching {
        simulateNetDelay()
        val startBrewTime = if (brewId != null) {
            var date: LocalDateTime? = null
            brewDs.getBrew(brewId).onSuccess { date = it.date }
            date
        } else {
            null
        } ?: LocalDateTime.of(2026, 9, 1, 12, 0, 0)
        val list = if (brewId == null) {
            generateTrashMetrics(startBrewTime, Random(-1))
        } else {
            generateFermentationMetrics(startBrewTime, Random(brewId))
        }

        val baseIndex = if (brewId == null) 0 else (brewId + 1) * 1_000_000
        val reIdList = list.mapIndexed { index, metric ->
            metric.copy(id = baseIndex + index)
        }

        reIdList
    }

    override suspend fun removeMetrics(ids: List<Long>): Result<Unit> = suspendRunCatching {
        simulateNetDelay()
        // THINKING 2026.12.28: Дополнить функцию если понадобится для тестов.
    }

    override suspend fun updateBrewId(ids: List<Long>, brewId: Long?): Result<Unit> = suspendRunCatching {
        simulateNetDelay()
        // THINKING 2026.12.28: Дополнить функцию если понадобится для тестов.
    }
}