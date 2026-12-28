package ru.vik.spindel.feature.rawdata

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.api.MetricsRepository
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class RawDataViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val metricsRepository: MetricsRepository = mockk()
    private val brewListUseCase: BrewListUseCase = mockk()
    private lateinit var sut: RawDataViewModel

    private val brew = BrewUi(
        id = 10L,
        name = "Hazy IPA",
        date = LocalDateTime.of(2026, 9, 1, 12, 0),
        dateText = "Sep 1, 2026",
        isActive = true,
        metricsCount = 2,
    )
    private val otherBrew = brew.copy(id = 20L, name = "Sour Ale")

    private val metric1 = Metric(1L, LocalDateTime.of(2026, 9, 1, 12, 0), 1.05, 20.0)
    private val metric2 = Metric(2L, LocalDateTime.of(2026, 9, 1, 13, 0), 1.06, 20.5)
    private val metric3 = Metric(3L, LocalDateTime.of(2026, 9, 1, 14, 0), 1.07, 21.0)
    private val unknownMetric = MetricUi(id = 999L, dateText = "", gravityText = "", temperatureText = "")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { brewListUseCase() } returns flowOf(BrewListTuple(unassignedCount = 0, brews = emptyList()))
        every { metricsRepository.observeMetrics(any()) } returns flowOf(emptyList())
        coEvery { metricsRepository.refreshMetrics(any()) } returns Result.success(Unit)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Создаёт ViewModel и загружает указанные метрики для варки [targetBrew].
     * Эмулирует поведение репозитория: список метрик публикуется после refresh.
     */
    private fun createSutWithMetrics(vararg metrics: Metric, targetBrew: BrewUi = brew): RawDataViewModel {
        val metricsFlow = MutableStateFlow<List<Metric>>(emptyList())
        every { metricsRepository.observeMetrics(targetBrew.id) } returns metricsFlow
        coEvery { metricsRepository.refreshMetrics(targetBrew.id) } coAnswers {
            metricsFlow.value = metrics.toList()
            Result.success(Unit)
        }
        val viewModel = RawDataViewModel(metricsRepository, brewListUseCase)
        viewModel.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(targetBrew)))
        return viewModel
    }

    @Nested
    inner class BrewListAndSelection {

        /**
         * Проверяет начальную загрузку списка варок:
         * - Дано: use case эмитит список варок и счётчик unassigned.
         * - Когда: создаётся ViewModel.
         * - Ожидаем: список варок и счётчик попадают в uiState.
         */
        @Test
        @DisplayName("Должен загрузить список варок при создании ViewModel")
        fun shouldLoadBrewListOnStart() = runTest(testDispatcher) {
            // Arrange
            every { brewListUseCase() } returns flowOf(BrewListTuple(unassignedCount = 2, brews = listOf(brew, otherBrew)))

            // Act
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Assert
            assertEquals(listOf(brew, otherBrew), sut.uiState.value.brewPicker.brews)
            assertEquals(2, sut.uiState.value.brewPicker.unassignedCount)
        }

        /**
         * Проверяет, что при невыбранной варке подписка на метрики не выполняется:
         * - Дано: выбор варки - NotSelected (начальное состояние).
         * - Когда: создаётся ViewModel.
         * - Ожидаем: observeMetrics не вызывается.
         */
        @Test
        @DisplayName("Не должен подписываться на метрики, пока варка не выбрана")
        fun shouldNotSubscribeToMetricsWhileBrewNotSelected() = runTest(testDispatcher) {
            // Act
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Assert
            verify(exactly = 0) { metricsRepository.observeMetrics(any()) }
        }

        /**
         * Проверяет запрос unassigned-метрик:
         * - Дано: выбрана опция Unassigned.
         * - Когда: обрабатывается интент SelectBrew(Unassigned).
         * - Ожидаем: refreshMetrics вызван с brewId = null.
         */
        @Test
        @DisplayName("Должен запрашивать метрики без привязки к варке при выборе Unassigned")
        fun shouldRequestUnassignedMetricsOnUnassignedSelection() = runTest(testDispatcher) {
            // Arrange
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Unassigned))

            // Assert
            coVerify(exactly = 1) { metricsRepository.refreshMetrics(null) }
        }

        /**
         * Проверяет переподписку на источник метрик при смене варки:
         * - Дано: последовательно выбираются Unassigned и конкретная варка.
         * - Когда: обрабатываются интенты SelectBrew.
         * - Ожидаем: observeMetrics вызван отдельно для null и для id варки.
         */
        @Test
        @DisplayName("Должен переподписываться на метрики при смене выбора варки")
        fun shouldSubscribeToFreshMetricsFlowWhenSelectionChanges() = runTest(testDispatcher) {
            // Arrange
            every { metricsRepository.observeMetrics(null) } returns flowOf(emptyList())
            every { metricsRepository.observeMetrics(brew.id) } returns flowOf(emptyList())
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Unassigned))
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(brew)))

            // Assert
            verify(exactly = 1) { metricsRepository.observeMetrics(null) }
            verify(exactly = 1) { metricsRepository.observeMetrics(brew.id) }
        }

        /**
         * Проверяет отображение метрик после выбора варки:
         * - Дано: репозиторий публикует метрики после refresh.
         * - Когда: выбирается варка и завершается refresh.
         * - Ожидаем: список метрик маппится в MetricUi и попадает в uiState.
         */
        @Test
        @DisplayName("Должен отображать отмапленные метрики выбранной варки")
        fun shouldDisplayMappedMetricsAfterRefresh() = runTest(testDispatcher) {
            // Arrange & Act
            sut = createSutWithMetrics(metric1, metric2)

            // Assert
            val expected = listOf(metric1.toMetricUi(), metric2.toMetricUi())
            assertEquals(expected, sut.uiState.value.metrics.list)
            assertEquals(false, sut.uiState.value.metrics.isLoading)
        }

        /**
         * Проверяет сброс выделения при переключении на другую варку:
         * - Дано: загружены метрики, одна строка выделена.
         * - Когда: выбирается другая варка с новыми метриками.
         * - Ожидаем: список метрик заменён, выделение очищено.
         */
        @Test
        @DisplayName("Должен сбрасывать выделение строк при переключении на другую варку")
        fun shouldResetSelectionWhenSwitchingBrew() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))
            assertEquals(setOf(1L), sut.uiState.value.metrics.selected)

            val otherMetricsFlow = MutableStateFlow<List<Metric>>(emptyList())
            every { metricsRepository.observeMetrics(otherBrew.id) } returns otherMetricsFlow
            coEvery { metricsRepository.refreshMetrics(otherBrew.id) } coAnswers {
                otherMetricsFlow.value = listOf(metric3)
                Result.success(Unit)
            }

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(otherBrew)))

            // Assert
            assertEquals(listOf(metric3.toMetricUi()), sut.uiState.value.metrics.list)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет сброс режима выделения по диапазону при смене варки:
         * - Дано: загружены метрики, активен режим диапазона.
         * - Когда: выбирается другая варка с новыми метриками.
         * - Ожидаем: режим диапазона сброшен в NotActive.
         */
        @Test
        @DisplayName("Должен сбрасывать режим выделения по диапазону при смене варки")
        fun shouldResetRangeModeWhenSwitchingBrew() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowLongClick(metric1.toMetricUi()))
            assertIsRangeActive(sut.uiState.value.rangeSelection)

            val otherMetricsFlow = MutableStateFlow<List<Metric>>(emptyList())
            every { metricsRepository.observeMetrics(otherBrew.id) } returns otherMetricsFlow
            coEvery { metricsRepository.refreshMetrics(otherBrew.id) } coAnswers {
                otherMetricsFlow.value = listOf(metric3)
                Result.success(Unit)
            }

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(otherBrew)))

            // Assert
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
        }

        /**
         * Проверяет очистку метрик при снятии выбора варки:
         * - Дано: метрики выбранной варки загружены в uiState.
         * - Когда: обрабатывается интент SelectBrew(NotSelected).
         * - Ожидаем: список метрик очищен.
         */
        @Test
        @DisplayName("Должен очищать список метрик при выборе NotSelected")
        fun shouldClearMetricsWhenSelectionCleared() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1)

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.NotSelected))

            // Assert
            assertEquals(emptyList<MetricUi>(), sut.uiState.value.metrics.list)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }
    }

    @Nested
    inner class RowSelection {

        /**
         * Проверяет построчное переключение выделения:
         * - Дано: загружены три метрики.
         * - Когда: клики по строкам (выбор, повторный клик, выбор другой строки).
         * - Ожидаем: выделение строки добавляется и снимается повторным кликом.
         */
        @Test
        @DisplayName("Должен переключать выделение строки повторным кликом")
        fun shouldToggleRowSelectionOnRepeatedClicks() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)

            // Act
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Assert
            assertEquals(setOf(1L), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет устойчивость к клику по отсутствующей метрике:
         * - Дано: загружены метрики.
         * - Когда: RowClick с метрикой, которой нет в списке.
         * - Ожидаем: состояние выделения не изменилось.
         */
        @Test
        @DisplayName("Не должен изменять выделение при клике по неизвестной метрике")
        fun shouldIgnoreRowClickOnUnknownMetric() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)

            // Act
            sut.handleIntent(RawDataIntent.RowClick(unknownMetric))

            // Assert
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет вход в режим диапазона по незаранее выделенной строке:
         * - Дано: загружены метрики, целевая строка не выделена.
         * - Когда: RowLongClick по строке.
         * - Ожидаем: режим Active с якорем по индексу строки и expandSelection = true.
         */
        @Test
        @DisplayName("Входит в режим диапазона с расширением выделения для невыделенной строки")
        fun shouldEnterRangeModeWithExpandForUnselectedRow() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)

            // Act
            sut.handleIntent(RawDataIntent.RowLongClick(metric3.toMetricUi()))

            // Assert
            val rangeSelection = assertIsRangeActive(sut.uiState.value.rangeSelection)
            assertEquals(2, rangeSelection.anchorIndex)
            assertEquals(2, rangeSelection.lastIndex)
            assertEquals(true, rangeSelection.expandSelection)
        }

        /**
         * Проверяет вход в режим диапазона по уже выделенной строке:
         * - Дано: строка m1 выделена.
         * - Когда: RowLongClick по этой же строке.
         * - Ожидаем: expandSelection = false (диапазон будет снимать выделение).
         */
        @Test
        @DisplayName("Входит в режим диапазона со снятием выделения для выделенной строки")
        fun shouldEnterRangeModeWithoutExpandForSelectedRow() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.RowLongClick(metric1.toMetricUi()))

            // Assert
            val rangeSelection = assertIsRangeActive(sut.uiState.value.rangeSelection)
            assertEquals(0, rangeSelection.anchorIndex)
            assertEquals(false, rangeSelection.expandSelection)
        }

        /**
         * Проверяет устойчивость к долгому клику по отсутствующей метрике:
         * - Дано: загружены метрики.
         * - Когда: RowLongClick с неизвестной метрикой.
         * - Ожидаем: режим диапазона не активирован.
         */
        @Test
        @DisplayName("Не активирует режим диапазона при долгом клике по неизвестной метрике")
        fun shouldIgnoreLongClickOnUnknownMetric() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)

            // Act
            sut.handleIntent(RawDataIntent.RowLongClick(unknownMetric))

            // Assert
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
        }

        /**
         * Проверяет изменение границы диапазона кликом в режиме выделения:
         * - Дано: активен режим диапазона с якорем на m2.
         * - Когда: RowClick по m3.
         * - Ожидаем: lastIndex обновлён, диапазон 1..3.
         */
        @Test
        @DisplayName("Обновляет последнюю границу диапазона кликом по строке в режиме выделения")
        fun shouldUpdateRangeBoundaryOnRowClickInRangeMode() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowLongClick(metric2.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.RowClick(metric3.toMetricUi()))

            // Assert
            val rangeSelection = assertIsRangeActive(sut.uiState.value.rangeSelection)
            assertEquals(1, rangeSelection.anchorIndex)
            assertEquals(2, rangeSelection.lastIndex)
            assertEquals(1..2, rangeSelection.selectRange)
        }
    }

    @Nested
    inner class RangeModeConfirmation {

        /**
         * Проверяет отмену режима диапазона:
         * - Дано: активен режим диапазона, одна строка выделена.
         * - Когда: ExitRangeMode(cancel = true).
         * - Ожидаем: диапазон сброшен, выделение не изменилось.
         */
        @Test
        @DisplayName("Сбрасывает режим диапазона при отмене без изменения выделения")
        fun shouldCancelRangeModeWithoutChangingSelection() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowLongClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric3.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = true))

            // Assert
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
            assertEquals(setOf(2L), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет подтверждение диапазона с расширением выделения:
         * - Дано: активен режим диапазона 0..2 с expandSelection = true, выделения нет.
         * - Когда: ExitRangeMode(cancel = false).
         * - Ожидаем: выделение содержит id всех строк диапазона.
         */
        @Test
        @DisplayName("Добавляет диапазон к выделению при подтверждении с расширением")
        fun shouldExpandSelectionWithConfirmedRange() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowLongClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric3.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = false))

            // Assert
            assertEquals(setOf(1L, 2L, 3L), sut.uiState.value.metrics.selected)
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
        }

        /**
         * Проверяет подтверждение диапазона со снятием выделения:
         * - Дано: все строки выделены, якорь - выделенная строка (expandSelection = false).
         * - Когда: диапазон 0..2 подтверждён.
         * - Ожидаем: выделение пустое (id диапазона удалены).
         */
        @Test
        @DisplayName("Убирает диапазон из выделения при подтверждении со снятием")
        fun shouldShrinkSelectionWithConfirmedRange() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric3.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowLongClick(metric3.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = false))

            // Assert
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет нормализацию диапазона при обратном порядке строк:
         * - Дано: якорь - строка с индексом 2, клик по строке с индексом 0.
         * - Когда: диапазон подтверждён.
         * - Ожидаем: применён нормализованный диапазон 0..2, все id добавлены к выделению.
         */
        @Test
        @DisplayName("Применяет нормализованный диапазон при обратном порядке строк")
        fun shouldApplyNormalizedRangeWhenClickedBackwards() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowLongClick(metric3.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = false))

            // Assert
            assertEquals(setOf(1L, 2L, 3L), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет клик по неизвестной метрике внутри режима диапазона:
         * - Дано: активен режим диапазона с якорем на первой строке.
         * - Когда: RowClick с метрикой, которой нет в списке (index = -1).
         * - Ожидаем: границы диапазона не изменились, исключений нет.
         */
        @Test
        @DisplayName("Игнорирует клик по неизвестной метрике в режиме диапазона")
        fun shouldIgnoreRowClickOnUnknownMetricInRangeMode() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowLongClick(metric1.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.RowClick(unknownMetric))

            // Assert
            val rangeSelection = assertIsRangeActive(sut.uiState.value.rangeSelection)
            assertEquals(rangeSelection.anchorIndex, rangeSelection.lastIndex)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет подтверждение диапазона с устаревшими индексами:
         * - Дано: активен режим диапазона с якорем на последней строке (index = 2),
         *   затем источник данных выдал пустой список метрик (индексы устарели).
         * - Когда: ExitRangeMode(cancel = false).
         * - Ожидаем: выходящие за границы индексы отбрасываются (getOrNull = null),
         *   режим сброшен, выделение не изменилось, исключений нет.
         */
        @Test
        @DisplayName("Отбрасывает индексы диапазона, выходящие за границы обновлённого списка")
        fun shouldDropRangeIndexesOutOfBoundsAfterListShrink() = runTest(testDispatcher) {
            // Arrange
            val metricsFlow = MutableStateFlow<List<Metric>>(emptyList())
            every { metricsRepository.observeMetrics(brew.id) } returns metricsFlow
            coEvery { metricsRepository.refreshMetrics(brew.id) } coAnswers {
                metricsFlow.value = listOf(metric1, metric2, metric3)
                Result.success(Unit)
            }
            sut = RawDataViewModel(metricsRepository, brewListUseCase)
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(brew)))
            assertEquals(3, sut.uiState.value.metrics.list.size)

            sut.handleIntent(RawDataIntent.RowLongClick(metric3.toMetricUi()))
            // Источник данных выдал пустой список: rangeSelection остался с устаревшими индексами.
            metricsFlow.value = emptyList()

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = false))

            // Assert
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }
    }

    @Nested
    inner class BatchActions {

        /**
         * Проверяет удаление выделенных метрик:
         * - Дано: загружены метрики, две из них выделены, репозиторий успешен.
         * - Когда: обрабатывается интент BatchAction(Delete).
         * - Ожидаем: removeMetrics вызван с id выделенных строк, выделение очищено, ошибок нет.
         */
        @Test
        @DisplayName("Должен удалять выделенные метрики и очищать выделение при успехе")
        fun shouldDeleteSelectedMetricsAndClearSelectionOnSuccess() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            coEvery { metricsRepository.removeMetrics(any()) } returns Result.success(Unit)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.BatchAction(BatchActionType.Delete))
                expectNoEvents()
            }

            coVerify(exactly = 1) { metricsRepository.removeMetrics(listOf(1L, 2L)) }
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет обработку ошибки удаления:
         * - Дано: репозиторий вернул Result.failure на removeMetrics.
         * - Когда: обрабатывается интент BatchAction(Delete).
         * - Ожидаем: показан эффект ошибки удаления, выделение сохранено.
         */
        @Test
        @DisplayName("Показывает ошибку и сохраняет выделение, когда удаление вернуло failure")
        fun shouldShowErrorAndKeepSelectionWhenDeleteReturnsFailure() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)
            coEvery { metricsRepository.removeMetrics(any()) } returns Result.failure(RuntimeException("network error"))
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.BatchAction(BatchActionType.Delete))
                assertShowError(awaitItem(), R.string.rawdata_error_metrics_delete)
            }

            assertEquals(setOf(1L), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет защиту от удаления при пустом выделении:
         * - Дано: метрики загружены, ни одна строка не выделена.
         * - Когда: обрабатывается интент BatchAction(Delete).
         * - Ожидаем: removeMetrics не вызывался.
         */
        @Test
        @DisplayName("Не вызывает удаление, когда выделение пусто")
        fun shouldNotDeleteWhenSelectionIsEmpty() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)

            // Act
            sut.handleIntent(RawDataIntent.BatchAction(BatchActionType.Delete))

            // Assert
            coVerify(exactly = 0) { metricsRepository.removeMetrics(any()) }
        }

        /**
         * Проверяет очистку выделения через пакетное действие:
         * - Дано: загружены метрики, несколько строк выделено.
         * - Когда: обрабатывается интент BatchAction(ClearSelection).
         * - Ожидаем: выделение очищено, репозиторий не вызывался.
         */
        @Test
        @DisplayName("Очищает выделение при пакетном действии ClearSelection")
        fun shouldClearSelectionOnBatchClearSelection() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2, metric3)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric3.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.BatchAction(BatchActionType.ClearSelection))

            // Assert
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
            coVerify(exactly = 0) { metricsRepository.removeMetrics(any()) }
        }

        /**
         * Проверяет смену варки выделенных метрик:
         * - Дано: метрики загружены, две строки выделены, репозиторий успешен.
         * - Когда: обрабатывается интент BatchChangeBrew с выбором варки.
         * - Ожидаем: updateBrewId вызван с id выделенных строк и id варки, выделение очищено.
         */
        @Test
        @DisplayName("Должен менять варку выделенных метрик при успехе")
        fun shouldChangeBrewOfSelectedMetricsOnSuccess() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)
            coEvery { metricsRepository.updateBrewId(any(), any()) } returns Result.success(Unit)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))
            sut.handleIntent(RawDataIntent.RowClick(metric2.toMetricUi()))

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.BatchChangeBrew(BrewSelection.Brew(otherBrew)))
                expectNoEvents()
            }

            coVerify(exactly = 1) { metricsRepository.updateBrewId(listOf(1L, 2L), otherBrew.id) }
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет смену варки с отвязкой метрик от варки:
         * - Дано: метрики загружены, одна строка выделена, репозиторий успешен.
         * - Когда: обрабатывается интент BatchChangeBrew с выбором Unassigned.
         * - Ожидаем: updateBrewId вызван с brewId = null.
         */
        @Test
        @DisplayName("Отвязывает метрики от варки при выборе Unassigned")
        fun shouldUnassignBrewWhenSelectionIsUnassigned() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)
            coEvery { metricsRepository.updateBrewId(any(), any()) } returns Result.success(Unit)
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act
            sut.handleIntent(RawDataIntent.BatchChangeBrew(BrewSelection.Unassigned))

            // Assert
            coVerify(exactly = 1) { metricsRepository.updateBrewId(listOf(1L), null) }
        }

        /**
         * Проверяет обработку ошибки смены варки:
         * - Дано: репозиторий вернул Result.failure на updateBrewId.
         * - Когда: обрабатывается интент BatchChangeBrew.
         * - Ожидаем: показан эффект ошибки смены варки, выделение сохранено.
         */
        @Test
        @DisplayName("Показывает ошибку и сохраняет выделение, когда смена варки вернула failure")
        fun shouldShowErrorAndKeepSelectionWhenChangeBrewReturnsFailure() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)
            coEvery { metricsRepository.updateBrewId(any(), any()) } returns Result.failure(RuntimeException("network error"))
            sut.handleIntent(RawDataIntent.RowClick(metric1.toMetricUi()))

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.BatchChangeBrew(BrewSelection.Brew(otherBrew)))
                assertShowError(awaitItem(), R.string.rawdata_error_metrics_change_brew)
            }

            assertEquals(setOf(1L), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет защиту от смены варки при пустом выделении:
         * - Дано: метрики загружены, ни одна строка не выделена.
         * - Когда: обрабатывается интент BatchChangeBrew.
         * - Ожидаем: updateBrewId не вызывался.
         */
        @Test
        @DisplayName("Не вызывает смену варки, когда выделение пусто")
        fun shouldNotChangeBrewWhenSelectionIsEmpty() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1, metric2)

            // Act
            sut.handleIntent(RawDataIntent.BatchChangeBrew(BrewSelection.Brew(otherBrew)))

            // Assert
            coVerify(exactly = 0) { metricsRepository.updateBrewId(any(), any()) }
        }
    }

    @Nested
    inner class StabilityAndErrors {

        /**
         * Проверяет устойчивость к сбою источника списка варок:
         * - Дано: поток observeBrews завершается исключением (например, БД закрыта).
         * - Когда: создаётся ViewModel и подписывается на список варок.
         * - Ожидаем: приложение не падает, состояние остаётся дефолтным.
         */
        @Test
        @DisplayName("Не падает при ошибке потока списка варок")
        fun shouldNotCrashWhenBrewListFlowThrows() = runTest(testDispatcher) {
            // Arrange
            every { brewListUseCase() } returns flow { throw IllegalStateException("db closed") }

            // Act
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Assert
            assertEquals(BrewSelection.NotSelected, sut.uiState.value.brewPicker.selection)
            assertEquals(emptyList<BrewUi>(), sut.uiState.value.brewPicker.brews)
        }

        /**
         * Проверяет устойчивость к сбою источника метрик выбранной варки:
         * - Дано: поток observeMetrics завершается исключением после выбора варки.
         * - Когда: обрабатывается интент SelectBrew.
         * - Ожидаем: приложение не падает, список метрик пуст.
         */
        @Test
        @DisplayName("Не падает при ошибке потока метрик выбранной варки")
        fun shouldNotCrashWhenMetricsFlowThrows() = runTest(testDispatcher) {
            // Arrange
            every { metricsRepository.observeMetrics(brew.id) } returns flow { throw IllegalStateException("db closed") }
            coEvery { metricsRepository.refreshMetrics(brew.id) } returns Result.success(Unit)
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(brew)))

                assertShowError(awaitItem(), R.string.rawdata_error_metrics_load)
            }
            assertEquals(emptyList<MetricUi>(), sut.uiState.value.metrics.list)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет обработку неудачного refresh:
         * - Дано: refreshMetrics вернул Result.failure.
         * - Когда: выбирается варка и выполняется загрузка метрик.
         * - Ожидаем: флаг isLoading сброшен (вечного спиннера нет).
         */
        @Test
        @DisplayName("Снимает флаг загрузки, когда refresh вернул failure")
        fun shouldStopLoadingWhenRefreshReturnsFailure() = runTest(testDispatcher) {
            // Arrange
            every { metricsRepository.observeMetrics(brew.id) } returns flowOf(emptyList())
            coEvery { metricsRepository.refreshMetrics(brew.id) } returns Result.failure(RuntimeException("network error"))
            sut = RawDataViewModel(metricsRepository, brewListUseCase)

            // Act & Assert
            sut.effect.test {
                sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(brew)))

                assertShowError(awaitItem(), R.string.rawdata_error_metrics_refresh)
            }
            assertEquals(false, sut.uiState.value.metrics.isLoading)
        }

        /**
         * Проверяет устойчивость к выходу из режима диапазона вне режима:
         * - Дано: режим диапазона не активен.
         * - Когда: приходят интенты ExitRangeMode (подтверждение и отмена).
         * - Ожидаем: состояние не изменилось, исключений нет.
         */
        @Test
        @DisplayName("Игнорирует выход из режима диапазона, когда режим не активен")
        fun shouldIgnoreExitRangeModeWhenNotActive() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1)

            // Act
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = false))
            sut.handleIntent(RawDataIntent.ExitRangeMode(cancel = true))

            // Assert
            assertEquals(RangeSelectionState.NotActive, sut.uiState.value.rangeSelection)
            assertEquals(emptySet<Long>(), sut.uiState.value.metrics.selected)
        }

        /**
         * Проверяет защиту от повторной подписки при повторном выборе той же варки:
         * - Дано: варка уже выбрана, метрики загружены.
         * - Когда: приходит повторный интент SelectBrew с той же варкой.
         * - Ожидаем: повторной подписки на observeMetrics нет (distinctUntilChanged).
         */
        @Test
        @DisplayName("Не переподписывается на метрики при повторном выборе той же варки")
        fun shouldKeepSingleSubscriptionWhenSameBrewSelectedTwice() = runTest(testDispatcher) {
            // Arrange
            sut = createSutWithMetrics(metric1)

            // Act
            sut.handleIntent(RawDataIntent.SelectBrew(BrewSelection.Brew(brew)))

            // Assert
            verify(exactly = 1) { metricsRepository.observeMetrics(brew.id) }
        }
    }

    private fun assertIsRangeActive(state: RangeSelectionState): RangeSelectionState.Active {
        assert(state is RangeSelectionState.Active) { "Режим диапазона должен быть активен" }
        return state as RangeSelectionState.Active
    }

    /** Проверяет, что эффект является ShowError с ожидаемым строковым ресурсом. **/
    private fun assertShowError(effect: RawDataEffect?, expectedResId: Int) {
        assertTrue(effect is RawDataEffect.ShowError) { "Ожидался эффект ShowError" }
        val message = (effect as RawDataEffect.ShowError).message
        assertTrue(message is UiText.StringResource) { "Ожидался текст из строкового ресурса" }
        assertEquals(expectedResId, (message as UiText.StringResource).resId)
    }
}