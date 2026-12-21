package ru.vik.spindel.feature.brewing.details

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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.feature.brewing.BrewingRoutes
import ru.vik.spindel.feature.brewing.R
import java.time.LocalDateTime
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class BrewDetailsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val brewRepository: BrewRepository = mockk()
    private val savedStateHandle: SavedStateHandle = mockk()
    private lateinit var originalLocale: Locale

    private val brewId = 42L

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        // toRoute внутри Navigation работает через Bundle и недоступен в unit-тестах,
        // поэтому подменяем статический вызов на возврат готового маршрута
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            savedStateHandle.toRoute<BrewingRoutes.Details>()
        } returns BrewingRoutes.Details(brewId)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Locale.setDefault(originalLocale)
        Dispatchers.resetMain()
    }

    private fun createViewModel() = BrewDetailsViewModel(savedStateHandle, brewRepository)

    /**
     * Проверяет извлечение brewId из маршрута навигации:
     * - Дано: SavedStateHandle, из которого извлекается маршрут Details с brewId = 42.
     * - Когда: создается ViewModel.
     * - Ожидаем: свойство brewId равно 42.
     */
    @Test
    @DisplayName("Должен извлекать brewId из маршрута навигации")
    fun shouldExtractBrewIdFromRoute() = runTest(testDispatcher) {
        // Arrange: init запускает загрузку, поэтому заглушки репозитория обязательны
        coEvery { brewRepository.getBrew(brewId) } coAnswers { CompletableDeferred<Result<Brew>>().await() }
        coEvery { brewRepository.getBrewStats(brewId) } coAnswers { CompletableDeferred<Result<BrewStats>>().await() }

        // Act
        val sut = createViewModel()

        // Assert
        assertEquals(brewId, sut.brewId)
    }

    /**
     * Проверяет флаг загрузки во время параллельной загрузки данных:
     * - Дано: репозиторий блокирует загрузку варки и статистики до завершения гейтов.
     * - Когда: создается ViewModel (init запускает загрузку).
     * - Ожидаем: uiState находится в состоянии isLoading = true.
     */
    @Test
    @DisplayName("Должен устанавливать isLoading во время параллельной загрузки данных")
    fun shouldSetLoadingWhileFetchingBrewAndStats() = runTest(testDispatcher) {
        // Arrange
        val brewGate = CompletableDeferred<Result<Brew>>()
        val statsGate = CompletableDeferred<Result<BrewStats>>()
        coEvery { brewRepository.getBrew(brewId) } coAnswers { brewGate.await() }
        coEvery { brewRepository.getBrewStats(brewId) } coAnswers { statsGate.await() }

        // Act
        val sut = createViewModel()

        // Assert
        assertTrue(sut.uiState.value.isLoading)
        assertNull(sut.uiState.value.brew)
        assertNull(sut.uiState.value.details)
    }

    /**
     * Проверяет успешную загрузку деталей варки:
     * - Дано: репозиторий возвращает успешные Result для варки и статистики.
     * - Когда: обе загрузки завершаются успехом.
     * - Ожидаем: isLoading снят, brew и details заполнены и смэплены из доменных моделей.
     */
    @Test
    @DisplayName("Должен заполнять состояние варкой и статистикой после успешной загрузки")
    fun shouldFillStateWithBrewAndStatsWhenLoadSucceeds() = runTest(testDispatcher) {
        // Arrange
        val brew = Brew(brewId, "Hazy IPA", LocalDateTime.of(2024, 3, 5, 18, 30), true)
        val stats = BrewStats(
            brewId = brewId,
            minGravity = 1.045,
            maxGravity = 1.060,
            minTemperature = 18.0,
            maxTemperature = 22.5,
            duration = 14,
        )
        val brewGate = CompletableDeferred<Result<Brew>>()
        val statsGate = CompletableDeferred<Result<BrewStats>>()
        coEvery { brewRepository.getBrew(brewId) } coAnswers { brewGate.await() }
        coEvery { brewRepository.getBrewStats(brewId) } coAnswers { statsGate.await() }
        val sut = createViewModel()

        // Act
        brewGate.complete(Result.success(brew))
        statsGate.complete(Result.success(stats))

        // Assert
        val state = sut.uiState.value
        assertFalse(state.isLoading)
        assertEquals(brewId, state.brew?.id)
        assertEquals("Hazy IPA", state.brew?.name)
        assertTrue(state.brew!!.isActive)
        assertEquals(14, state.details?.duration)
        assertEquals("1.0", state.details?.minGravityText)
        assertEquals("1.1", state.details?.maxGravityText)
    }

    /**
     * Проверяет ошибку при провале обеих загрузок:
     * - Дано: и getBrew, и getBrewStats завершаются ошибкой.
     * - Когда: загрузки завершаются.
     * - Ожидаем: emitted эффект ShowError со строковым ресурсом brewing_details_load_failure, данные не заполнены.
     */
    @Test
    @DisplayName("Должен эмитить ошибку, когда обе загрузки завершаются провалом")
    fun shouldEmitErrorWhenBothLoadsFail() = runTest(testDispatcher) {
        // Arrange
        val brewGate = CompletableDeferred<Result<Brew>>()
        val statsGate = CompletableDeferred<Result<BrewStats>>()
        coEvery { brewRepository.getBrew(brewId) } coAnswers { brewGate.await() }
        coEvery { brewRepository.getBrewStats(brewId) } coAnswers { statsGate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            brewGate.complete(Result.failure(RuntimeException("db error")))
            statsGate.complete(Result.failure(RuntimeException("db error")))
            val effect = awaitItem()
            val message = (effect as BrewDetailsEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.brewing_details_load_failure, (message as UiText.StringResource).resId)
        }
        val state = sut.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.brew)
        assertNull(state.details)
    }

    /**
     * Проверяет частичный сбой: варка загружена, статистика недоступна:
     * - Дано: getBrew завершается успехом, getBrewStats - ошибкой.
     * - Когда: загрузки завершаются.
     * - Ожидаем: варка отображается, details равен null, эффект ошибки emitted.
     */
    @Test
    @DisplayName("Должен показывать варку и ошибку, когда загрузка статистики не удалась")
    fun shouldShowBrewAndEmitErrorWhenStatsLoadFails() = runTest(testDispatcher) {
        // Arrange
        val brew = Brew(brewId, "Stout", LocalDateTime.of(2024, 3, 5, 18, 30), false)
        val brewGate = CompletableDeferred<Result<Brew>>()
        val statsGate = CompletableDeferred<Result<BrewStats>>()
        coEvery { brewRepository.getBrew(brewId) } coAnswers { brewGate.await() }
        coEvery { brewRepository.getBrewStats(brewId) } coAnswers { statsGate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            brewGate.complete(Result.success(brew))
            statsGate.complete(Result.failure(RuntimeException("stats error")))
            val effect = awaitItem()
            assertTrue(effect is BrewDetailsEffect.ShowError)
        }
        val state = sut.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Stout", state.brew?.name)
        assertNull(state.details)
    }
}