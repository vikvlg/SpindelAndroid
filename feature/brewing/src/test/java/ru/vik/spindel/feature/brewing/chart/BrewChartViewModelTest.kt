package ru.vik.spindel.feature.brewing.chart

import app.cash.turbine.test
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.api.MetricsRepository
import ru.vik.spindel.feature.brewing.BrewingRoutes
import ru.vik.spindel.feature.brewing.R
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class BrewChartViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val repository: MetricsRepository = mockk()
    private val savedStateHandle: SavedStateHandle = mockk()

    private val brewId = 42L

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        // toRoute внутри Navigation работает через Bundle и недоступен в unit-тестах,
        // поэтому подменяем статический вызов на возврат готового маршрута
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            savedStateHandle.toRoute<BrewingRoutes.Chart>()
        } returns BrewingRoutes.Chart(brewId)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    /**
     * Проверяет извлечение brewId из маршрута навигации:
     * - Дано: SavedStateHandle, из которого извлекается маршрут Chart с brewId = 42.
     * - Когда: создается ViewModel.
     * - Ожидаем: свойство brewId равно 42.
     */
    @Test
    @DisplayName("Должен извлекать brewId из маршрута навигации")
    fun shouldExtractBrewIdFromRoute() = runTest(testDispatcher) {
        // Arrange
        every { repository.observeMetrics(brewId) } returns MutableStateFlow(emptyList())
        coEvery { repository.refreshMetrics(brewId) } returns Result.success(Unit)

        // Act
        val sut = BrewChartViewModel(savedStateHandle, repository)

        // Assert
        assertEquals(brewId, sut.brewId)
    }

    /**
     * Проверяет цепочку построения состояния графика:
     * - Дано: репозиторий эмитит список метрик, refreshMetrics завершается успехом.
     * - Когда: uiState подписывается на обновление, затем в поток репозитория приходят новые метрики.
     * - Ожидаем: сначала эмитится состояние загрузки, затем состояние с метриками, затем обновленные метрики.
     */
    @Test
    @DisplayName("Должен сначала показывать загрузку, затем метрики и их обновления")
    fun shouldEmitLoadingThenMetricsAndUpdates() = runTest(testDispatcher) {
        // Arrange
        val metric1 = Metric(1L, LocalDateTime.of(2024, 3, 5, 12, 0), 1.045, 19.0)
        val metric2 = Metric(2L, LocalDateTime.of(2024, 3, 6, 12, 0), 1.030, 20.0)
        val metricsFlow = MutableStateFlow(listOf(metric1))
        every { repository.observeMetrics(brewId) } returns metricsFlow
        coEvery { repository.refreshMetrics(brewId) } returns Result.success(Unit)
        val sut = BrewChartViewModel(savedStateHandle, repository)

        // Act & Assert
        sut.uiState.test {
            // Пропускаем все состояния загрузки (onStart + initialValue)
            var state = awaitItem()
            while (state.isLoading) {
                assertTrue(state.metrics.isEmpty())
                state = awaitItem()
            }
            assertEquals(listOf(metric1), state.metrics)

            metricsFlow.value = listOf(metric1, metric2)
            val updated = expectMostRecentItem()
            assertFalse(updated.isLoading)
            assertEquals(listOf(metric1, metric2), updated.metrics)
        }
    }

    /**
     * Проверяет эффект ошибки при сбое первичной загрузки:
     * - Дано: refreshMetrics блокируется гейтом, затем завершается ошибкой.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: emitted эффект ShowError со строковым ресурсом brewing_chart_load_failure.
     */
    @Test
    @DisplayName("Должен эмитить ошибку при сбое первичной загрузки метрик")
    fun shouldEmitErrorWhenRefreshMetricsFails() = runTest(testDispatcher) {
        // Arrange
        every { repository.observeMetrics(brewId) } returns MutableStateFlow(emptyList())
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshMetrics(brewId) } coAnswers { gate.await() }
        val sut = BrewChartViewModel(savedStateHandle, repository)

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException("db error")))
            val effect = awaitItem()
            val message = (effect as BrewChartEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.brewing_chart_load_failure, (message as UiText.StringResource).resId)
        }
    }

    /**
     * Проверяет отсутствие эффекта при успешной загрузке:
     * - Дано: refreshMetrics блокируется гейтом, затем завершается успехом.
     * - Когда: загрузка завершается успехом.
     * - Ожидаем: никаких эффектов не emitted.
     */
    @Test
    @DisplayName("Не должен эмитить эффекты при успешной загрузке метрик")
    fun shouldNotEmitEffectWhenRefreshMetricsSucceeds() = runTest(testDispatcher) {
        // Arrange
        every { repository.observeMetrics(brewId) } returns MutableStateFlow(emptyList())
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshMetrics(brewId) } coAnswers { gate.await() }
        val sut = BrewChartViewModel(savedStateHandle, repository)

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.success(Unit))
            expectNoEvents()
        }
    }
}