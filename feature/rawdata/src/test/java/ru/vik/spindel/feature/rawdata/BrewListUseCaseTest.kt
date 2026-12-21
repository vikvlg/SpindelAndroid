package ru.vik.spindel.feature.rawdata

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import app.cash.turbine.test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.metrics.api.BrewMetricCount
import ru.vik.spindel.core.metrics.api.MetricsRepository
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class BrewListUseCaseTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val brewRepository: BrewRepository = mockk()
    private val metricsRepository: MetricsRepository = mockk()

    private val brewA = Brew(1L, "Hazy IPA", LocalDateTime.of(2026, 9, 1, 12, 0), isActive = true)
    private val brewB = Brew(2L, "Stout", LocalDateTime.of(2026, 8, 15, 10, 0), isActive = false)

    private fun createUseCase(): BrewListUseCase = BrewListUseCase(brewRepository, metricsRepository)

    /**
     * Проверяет объединение варок и счётчиков метрик:
     * - Дано: репозиторий варок отдаёт два Brew, счётчики содержат unassigned и счётчик одной варки.
     * - Когда: UseCase собирает combine-поток.
     * - Ожидаем: unassignedCount взят из записи с null brewId, count подставлен по id варке,
     *   для варки без записи счётчик равен 0.
     */
    @Test
    @DisplayName("Должен объединять варки и счётчики метрик, подставляя 0 для отсутствующих")
    fun shouldCombineBrewsWithCounts() = runTest(testDispatcher) {
        // Arrange
        every { brewRepository.observeBrews() } returns MutableStateFlow(listOf(brewA, brewB))
        every { metricsRepository.observeCountsByBrew() } returns MutableStateFlow(
            listOf(BrewMetricCount(brewId = null, count = 3), BrewMetricCount(brewId = 1L, count = 5))
        )

        // Act & Assert
        createUseCase().invoke().test {
            val result = awaitItem()
            assertEquals(3, result.unassignedCount)
            assertEquals(5, result.brews[0].metricsCount)
            assertEquals(0, result.brews[1].metricsCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет обновление результата при изменении счётчиков:
     * - Дано: исходные потоки с начальными данными.
     * - Когда: счётчики меняются (unassigned исчез, счётчик перешёл к другой варке).
     * - Ожидаем: UseCase эмитит обновлённый BrewListTuple.
     */
    @Test
    @DisplayName("Должен обновлять результат при изменении счётчиков метрик")
    fun shouldUpdateResultWhenCountsChange() = runTest(testDispatcher) {
        // Arrange
        val counts = MutableStateFlow(
            listOf(BrewMetricCount(brewId = null, count = 3), BrewMetricCount(brewId = 1L, count = 5))
        )
        every { brewRepository.observeBrews() } returns MutableStateFlow(listOf(brewA, brewB))
        every { metricsRepository.observeCountsByBrew() } returns counts

        // Act & Assert
        createUseCase().invoke().test {
            val first = awaitItem()
            assertEquals(3, first.unassignedCount)

            counts.value = listOf(BrewMetricCount(brewId = 2L, count = 7))
            val second = expectMostRecentItem()
            assertEquals(0, second.unassignedCount)
            assertEquals(0, second.brews[0].metricsCount)
            assertEquals(7, second.brews[1].metricsCount)

            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет маппинг полей Brew в BrewUi с сохранением порядка:
     * - Дано: репозиторий варок отдаёт список Brew.
     * - Когда: UseCase собирает поток.
     * - Ожидаем: порядок и поля варок (id, name, isActive, дата) сохранены в BrewUi.
     */
    @Test
    @DisplayName("Должен сохранять порядок и поля варок при маппинге в BrewUi")
    fun shouldPreserveBrewOrderAndFieldsWhenMapping() = runTest(testDispatcher) {
        // Arrange
        every { brewRepository.observeBrews() } returns MutableStateFlow(listOf(brewB, brewA))
        every { metricsRepository.observeCountsByBrew() } returns MutableStateFlow(emptyList())

        // Act & Assert
        createUseCase().invoke().test {
            val result = awaitItem()
            assertEquals(listOf(2L, 1L), result.brews.map { it.id })
            assertEquals("Hazy IPA", result.brews[1].name)
            assertEquals(true, result.brews[1].isActive)
            assertEquals(false, result.brews[0].isActive)
            assertEquals(0, result.unassignedCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет проброс ошибки источника варок:
     * - Дано: поток observeBrews завершается исключением.
     * - Когда: собирается поток UseCase.
     * - Ожидаем: поток завершается тем же исключением (UseCase не глотает ошибки,
     *   за обработку отвечает подписчик).
     */
    @Test
    @DisplayName("Пробрасывает ошибку репозитория варок в поток результата")
    fun shouldPropagateBrewRepositoryFailure() = runTest(testDispatcher) {
        // Arrange
        every { brewRepository.observeBrews() } returns flow { throw IllegalStateException("db closed") }
        every { metricsRepository.observeCountsByBrew() } returns flowOf(emptyList())

        // Act & Assert
        createUseCase().invoke().test {
            val error = awaitError()
            assertTrue(error is IllegalStateException)
            assertEquals("db closed", error.message)
        }
    }

    /**
     * Проверяет граничный случай отсутствия варок:
     * - Дано: репозиторий варок пуст, есть unassigned-метрики.
     * - Когда: собирается поток UseCase.
     * - Ожидаем: пустой список варок и корректный unassignedCount.
     */
    @Test
    @DisplayName("Возвращает пустой список варок при пустом репозитории")
    fun shouldEmitEmptyBrewListWhenRepositoryEmpty() = runTest(testDispatcher) {
        // Arrange
        every { brewRepository.observeBrews() } returns flowOf(emptyList())
        every { metricsRepository.observeCountsByBrew() } returns flowOf(listOf(BrewMetricCount(brewId = null, count = 5)))

        // Act & Assert
        createUseCase().invoke().test {
            val result = awaitItem()
            assertEquals(emptyList<BrewUi>(), result.brews)
            assertEquals(5, result.unassignedCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}