package ru.vik.spindel.core.database.fake

import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.database.api.MetricsLocalDataSource
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.testdata.generateFermentationMetrics
import ru.vik.spindel.core.metrics.testdata.generateTrashMetrics
import java.time.LocalDateTime
import kotlin.random.Random

class MetricsLocalDataSourceFake @Inject constructor(
    private val brewsDs: BrewsLocalDataSource
) : MetricsLocalDataSource {
    private val metricsState: MutableMap<Long?, MutableStateFlow<List<Metric>>> = mutableMapOf()
    private val mutex = Mutex()

    init {
        addNewMetrics(brewId = null)
    }

    override fun observeMetrics(brewId: Long?): Flow<List<Metric>> = flow {
        simulateDbDelay()

        val state = mutex.withLock {
            metricsState[brewId] ?: run {
                val brew = if (brewId == null) null else brewsDs.getBrew(brewId)
                addNewMetrics(brewId, brew?.date)
            }
        }
        emitAll(state)
    }

    override suspend fun addMetrics(brewId: Long?, list: List<Metric>) {
        // Для фейк-данных нам это пока не нужно.
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCountsByBrew(): Flow<List<BrewMetricCount>> {
        return brewsDs.observeBrews()
            .onStart { simulateDbDelay() }
            .mapLatest { list ->
                // Доступ к metricsState только под мьютексом: addNewMetrics мутирует карту,
                // а mapLatest выполняет трансформацию в корутине, где withLock допустим.
                mutex.withLock {
                    list.map { brew ->
                        val state = metricsState[brew.id] ?: addNewMetrics(brew.id, brew.date)
                        BrewMetricCount(brew.id, state.value.size)
                    } + BrewMetricCount(null, metricsState[null]?.value?.size ?: 0)
                }
            }
    }

    private fun addNewMetrics(brewId: Long?, startTime: LocalDateTime? = null): MutableStateFlow<List<Metric>> {
        val startBrewTime = startTime ?: LocalDateTime.now()
        val list = if (brewId == null) {
            generateTrashMetrics(startBrewTime, Random(-1))
        } else {
            generateFermentationMetrics(startBrewTime, Random(brewId))
        }
        val state = MutableStateFlow(list)
        metricsState[brewId] = state
        return state
    }
}