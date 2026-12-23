package ru.vik.spindel.core.database.fake

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.database.api.BrewsLocalDataSource
import ru.vik.spindel.core.metrics.testdata.generateFermentationMetrics
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

class BrewsLocalDataSourceFake @Inject constructor() : BrewsLocalDataSource {
    private var brewKey: Long = 0
    private val brewList: List<Brew> = listOf(
        Brew(++brewKey, "Рождественский грог", LocalDateTime.of(2026, 1, 7, 12, 0, 0), false),
        Brew(++brewKey, "Стаут", LocalDateTime.of(2026, 1, 28, 12, 0, 0), false),
        Brew(++brewKey, "Milkshake", LocalDateTime.of(2026, 2, 14, 12, 0, 0), false),
        Brew(++brewKey, "Первомайская варка", LocalDateTime.of(2026, 5, 1, 12, 0, 0), false),
        Brew(++brewKey, "Майская варка", LocalDateTime.of(2026, 5, 20, 12, 0, 0), false),
        Brew(++brewKey, "Быстролагер", LocalDateTime.of(2026, 6, 3, 12, 0, 0), false),
    )
    private val brewsState = MutableStateFlow(brewList)
    private val mutex = Mutex()

    override fun observeBrews(): Flow<List<Brew>> =
        brewsState
            .asStateFlow()
            .onStart {
                simulateDbDelay()
            }

    override suspend fun addBrews(list: List<Brew>) {
        mutex.withLock {
            val currentList = brewsState.value
            val updatedList = list
                // Простенький фильтр дублей по имени
                .filter { brew ->
                    currentList.none { other -> other.name == brew.name }
                }.map { brew ->
                    brew.copy(id = ++brewKey)
                }

            brewsState.update { currentList ->
                currentList + updatedList
            }
        }
    }

    override suspend fun getBrew(brewId: Long): Brew? {
        simulateDbDelay()
        return mutex.withLock {
            brewsState.value.find { brew -> brew.id == brewId }
        }
    }

    override suspend fun getBrewDetails(brewId: Long): BrewStats? {
        simulateDbDelay()
        return mutex.withLock {
            val brew = brewsState.value.find { brew -> brew.id == brewId } ?: return@withLock null
            // Те же детерминированные данные, что и в MetricsLocalDataSourceFake,
            // поэтому статистика согласована с тем, что показывает экран метрик.
            val metrics = generateFermentationMetrics(brew.date, Random(brewId))
            BrewStats(
                brewId = brewId,
                minGravity = metrics.minOf { it.gravity },
                maxGravity = metrics.maxOf { it.gravity },
                minTemperature = metrics.minOf { it.temperature },
                maxTemperature = metrics.maxOf { it.temperature },
                duration = ChronoUnit.DAYS.between(
                    metrics.minOf { it.date },
                    metrics.maxOf { it.date }
                ).toInt(),
            )
        }
    }
}