package ru.vik.spindel.feature.brewing.list

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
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
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.feature.brewing.R
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class BrewListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val repository: BrewRepository = mockk()
    private lateinit var observeBrewsFlow: MutableStateFlow<List<Brew>>

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = BrewListViewModel(repository)

    /**
     * Проверяет успешную первичную загрузку списка:
     * - Дано: репозиторий наблюдает за списком из одной варки, refreshBrews завершается успехом.
     * - Когда: список подписывается на uiState, а загрузка завершается успехом.
     * - Ожидаем: состояние содержит варку, флаги загрузки сняты.
     */
    @Test
    @DisplayName("Должен эмитит загруженный список и снять флаги загрузки после успешной загрузки")
    fun shouldEmitLoadedListAndClearLoadingFlagsWhenFirstLoadSucceeds() = runTest(testDispatcher) {
        // Arrange
        val brew = Brew(1L, "Stout", LocalDateTime.of(2024, 3, 5, 18, 0), false)
        observeBrewsFlow = MutableStateFlow(listOf(brew))
        every { repository.observeBrews() } returns observeBrewsFlow
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshBrews() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.uiState.test {
            gate.complete(Result.success(Unit))
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertFalse(state.isFirstLoading)
            assertEquals(1, state.brewList.size)
            assertEquals(1L, state.brewList.first().id)
            assertEquals("Stout", state.brewList.first().name)
        }
    }

    /**
     * Проверяет смену флага загрузки при повторном обновлении списка:
     * - Дано: первичная загрузка уже завершена успехом.
     * - Когда: пользователь запрашивает повторное обновление, а репозиторий завершается успехом.
     * - Ожидаем: во время обновления isLoading равен true, после завершения - false.
     */
    @Test
    @DisplayName("Должен поднимать и опускать флаг isLoading при повторном обновлении списка")
    fun shouldToggleLoadingFlagDuringManualRefresh() = runTest(testDispatcher) {
        // Arrange
        observeBrewsFlow = MutableStateFlow(emptyList())
        every { repository.observeBrews() } returns observeBrewsFlow
        val gate = CompletableDeferred<Result<Unit>>()
        var callCount = 0
        coEvery { repository.refreshBrews() } coAnswers {
            callCount++
            if (callCount == 1) Result.success(Unit) else gate.await()
        }
        val sut = createViewModel()

        // Act & Assert
        sut.uiState.test {
            // Первичная загрузка (init) уже успешно завершена
            expectMostRecentItem()

            sut.handleIntent(BrewListIntent.RefreshBrewList)
            assertTrue(expectMostRecentItem().isLoading)

            gate.complete(Result.success(Unit))
            assertFalse(expectMostRecentItem().isLoading)
        }
    }

    /**
     * Проверяет обновление списка данных из репозитория:
     * - Дано: поток репозитория с одним элементом.
     * - Когда: в поток репозитория приходит новый список варок.
     * - Ожидаем: uiState эмитит обновленный список.
     */
    @Test
    @DisplayName("Должен обновлять список в uiState при изменении данных репозитория")
    fun shouldUpdateBrewListWhenRepositoryEmitsNewData() = runTest(testDispatcher) {
        // Arrange
        val firstBrew = Brew(1L, "Stout", LocalDateTime.of(2024, 3, 5, 18, 0), false)
        val secondBrew = Brew(2L, "Lager", LocalDateTime.of(2024, 4, 10, 12, 0), true)
        observeBrewsFlow = MutableStateFlow(listOf(firstBrew))
        every { repository.observeBrews() } returns observeBrewsFlow
        coEvery { repository.refreshBrews() } returns Result.success(Unit)
        val sut = createViewModel()

        // Act & Assert
        sut.uiState.test {
            observeBrewsFlow.value = listOf(firstBrew, secondBrew)
            val state = expectMostRecentItem()
            assertEquals(2, state.brewList.size)
            assertEquals(2L, state.brewList.last().id)
        }
    }

    /**
     * Проверяет эффект ошибки с текстом из исключения:
     * - Дано: refreshBrews завершается ошибкой с сообщением.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: emitted эффект ShowError с DynamicString и текстом исключения.
     */
    @Test
    @DisplayName("Должен эмитит ошибку с текстом исключения при сбое обновления")
    fun shouldEmitDynamicStringErrorWhenRefreshFailsWithMessage() = runTest(testDispatcher) {
        // Arrange
        observeBrewsFlow = MutableStateFlow(emptyList())
        every { repository.observeBrews() } returns observeBrewsFlow
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshBrews() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException("Network timeout")))
            val effect = awaitItem()
            assertTrue(effect is BrewListEffect.ShowError)
            val message = (effect as BrewListEffect.ShowError).message
            assertEquals("Network timeout", (message as UiText.DynamicString).value)
        }
    }

    /**
     * Проверяет эффект ошибки без текста из исключения:
     * - Дано: refreshBrews завершается ошибкой без сообщения.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: emitted эффект ShowError со строковым ресурсом brewing_list_load_failure.
     */
    @Test
    @DisplayName("Должен эмитит ошибку со строковым ресурсом, когда у исключения нет сообщения")
    fun shouldEmitResourceErrorWhenRefreshFailsWithoutMessage() = runTest(testDispatcher) {
        // Arrange
        observeBrewsFlow = MutableStateFlow(emptyList())
        every { repository.observeBrews() } returns observeBrewsFlow
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshBrews() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException()))
            val effect = awaitItem()
            val message = (effect as BrewListEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.brewing_list_load_failure, (message as UiText.StringResource).resId)
        }
    }
}