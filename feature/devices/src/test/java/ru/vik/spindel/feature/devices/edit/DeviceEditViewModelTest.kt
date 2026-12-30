package ru.vik.spindel.feature.devices.edit

import app.cash.turbine.test
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.designsystem.component.picker.PickerSelection
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceException
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.feature.devices.DevicesRoutes
import ru.vik.spindel.feature.devices.R
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceEditViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val deviceRepository: DeviceRepository = mockk()
    private val brewRepository: BrewRepository = mockk()
    private val savedStateHandle: SavedStateHandle = mockk()

    private val deviceId = 5L
    private val deviceDate = LocalDateTime.of(2024, 3, 5, 18, 0)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        // toRoute внутри Navigation работает через Bundle и недоступен в unit-тестах,
        // поэтому подменяем статический вызов на возврат готового маршрута
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every { savedStateHandle.toRoute<DevicesRoutes.Edit>() } returns DevicesRoutes.Edit(deviceId)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    /** Заглушка: устройство загружается успешно. */
    private fun stubDevice(device: Device = Device(deviceId, "Spindel", brewId = 3L)) {
        coEvery { deviceRepository.getDevice(deviceId) } returns Result.success(device)
    }

    /** Заглушка: репозиторий варок наблюдает за заданным списком. */
    private fun stubBrews(brews: List<Brew> = emptyList()): MutableStateFlow<List<Brew>> {
        val flow = MutableStateFlow(brews)
        every { brewRepository.observeBrews() } returns flow
        return flow
    }

    private fun createViewModel() =
        DeviceEditViewModel(savedStateHandle, deviceRepository, brewRepository)

    /**
     * Проверяет успешную загрузку устройства:
     * - Дано: getDevice возвращает устройство с именем и привязанной варкой.
     * - Когда: ViewModel инициализируется.
     * - Ожидаем: состояние содержит устройство, черновик имени и выбор варки Item(3), isLoading снят.
     */
    @Test
    @DisplayName("Должен заполнять состояние устройством и выбором варки после успешной загрузки")
    fun shouldFillStateWithDeviceAndBrewSelectionWhenLoadSucceeds() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        val sut = createViewModel()

        // Act & Assert
        val state = sut.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Spindel", state.device?.name)
        assertEquals("Spindel", state.nameDraft)
        assertEquals(PickerSelection.Item(3L), state.brewSelection)
    }

    /**
     * Проверяет загрузку устройства без привязки к варке:
     * - Дано: getDevice возвращает устройство с brewId = null.
     * - Когда: ViewModel инициализируется.
     * - Ожидаем: выбор варки равен Unassigned.
     */
    @Test
    @DisplayName("Должен выбирать Unassigned для устройства без привязки к варке")
    fun shouldSelectUnassignedWhenDeviceHasNoBrew() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Free Sensor", brewId = null))
        stubBrews()
        val sut = createViewModel()

        // Act & Assert
        assertEquals(PickerSelection.Unassigned, sut.uiState.value.brewSelection)
    }

    /**
     * Проверяет эффект ошибки при сбое загрузки:
     * - Дано: getDevice завершается ошибкой с сообщением.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: эмитится эффект ShowError с DynamicString и текстом исключения.
     */
    @Test
    @DisplayName("Должен эмитить ошибку с текстом исключения при сбое загрузки устройства")
    fun shouldEmitDynamicStringErrorWhenLoadDeviceFails() = runTest(testDispatcher) {
        // Arrange
        val gate = CompletableDeferred<Result<Device>>()
        coEvery { deviceRepository.getDevice(deviceId) } coAnswers { gate.await() }
        stubBrews()
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException("Load failed")))
            val message = (awaitItem() as DeviceEditEffect.ShowError).message
            assertEquals("Load failed", (message as UiText.DynamicString).value)
        }
    }

    /**
     * Проверяет fallback-ошибку при сбое загрузки:
     * - Дано: getDevice завершается ошибкой без сообщения.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: эмитится эффект ShowError с ресурсом devices_edit_save_failure.
     */
    @Test
    @DisplayName("Должен эмитить fallback-ошибку при сбое загрузки без сообщения")
    fun shouldEmitFallbackResourceErrorWhenLoadFailsWithoutMessage() = runTest(testDispatcher) {
        // Arrange
        val gate = CompletableDeferred<Result<Device>>()
        coEvery { deviceRepository.getDevice(deviceId) } coAnswers { gate.await() }
        stubBrews()
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException()))
            val message = (awaitItem() as DeviceEditEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(
                R.string.devices_edit_save_failure,
                (message as UiText.StringResource).resId
            )
        }
    }

    /**
     * Проверяет обновление черновика имени:
     * - Дано: устройство загружено.
     * - Когда: пользователь отправляет интент NameChanged.
     * - Ожидаем: nameDraft в состоянии обновлен.
     */
    @Test
    @DisplayName("Должен обновлять черновик имени при интенте NameChanged")
    fun shouldUpdateNameDraftWhenNameChanged() = runTest(testDispatcher) {
        // Arrange
        stubDevice()
        stubBrews()
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.NameChanged("New Name"))

        // Assert
        assertEquals("New Name", sut.uiState.value.nameDraft)
    }

    /**
     * Проверяет отсутствие сохранения при отсутствии изменений:
     * - Дано: устройство загружено, изменения не вносились.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: updateDevice не вызывается.
     */
    @Test
    @DisplayName("Должен пропускать сохранение, когда нет изменений")
    fun shouldNotSaveWhenNothingChanged() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 0) { deviceRepository.updateDevice(any()) }
    }

    /**
     * Проверяет отсутствие сохранения при пустом новом имени:
     * - Дано: устройство загружено, имя заменено на пробелы.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: updateDevice не вызывается, имя в домене не меняется.
     */
    @Test
    @DisplayName("Должен пропускать сохранение, когда новое имя состоит из пробелов")
    fun shouldNotSaveWhenNewNameIsBlank() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.NameChanged("   "))
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 0) { deviceRepository.updateDevice(any()) }
    }

    /**
     * Проверяет сохранение с обрезанным именем:
     * - Дано: устройство загружено, имя изменено с лишними пробелами.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: updateDevice вызывается с обрезанным именем и прежним brewId,
     *   состояние содержит обновленное устройство.
     */
    @Test
    @DisplayName("Должен сохранять устройство с обрезанным именем и обновлять состояние")
    fun shouldSaveDeviceWithTrimmedNameAndUpdateState() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        coEvery { deviceRepository.updateDevice(any()) } returns
            Result.success(Device(deviceId, "New Name", brewId = 3L))
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.NameChanged("  New Name  "))
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 1) { deviceRepository.updateDevice(Device(deviceId, "New Name", 3L)) }
        assertEquals("New Name", sut.uiState.value.device?.name)
        assertFalse(sut.uiState.value.isSaving)
    }

    /**
     * Проверяет сохранение без привязки к варке:
     * - Дано: устройство с варкой загружено, выбран пункт "Без привязки", имя изменено.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: updateDevice вызывается с brewId = null.
     */
    @Test
    @DisplayName("Должен сохранять устройство с brewId = null после выбора Без привязки")
    fun shouldSaveDeviceWithNullBrewIdWhenUnassignedSelected() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        coEvery { deviceRepository.updateDevice(any()) } returns
            Result.success(Device(deviceId, "New Name", brewId = null))
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.NameChanged("New Name"))
        sut.handleIntent(DeviceEditIntent.BrewSelected(PickerSelection.Unassigned))
        assertEquals(PickerSelection.Unassigned, sut.uiState.value.brewSelection)
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 1) { deviceRepository.updateDevice(Device(deviceId, "New Name", null)) }
    }

    /**
     * Проверяет выбор конкретной варки и сохранение только по варке:
     * - Дано: устройство с варкой 3 загружено, выбрана варка 7, имя не менялось.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: выбор равен Item(7), updateDevice вызывается с прежним именем и новым brewId.
     */
    @Test
    @DisplayName("Должен сохранять устройство при изменении только привязки к варке")
    fun shouldSaveDeviceWhenOnlyBrewChanged() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        coEvery { deviceRepository.updateDevice(any()) } returns
            Result.success(Device(deviceId, "Spindel", brewId = 7L))
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.BrewSelected(PickerSelection.Item(7L)))
        assertEquals(PickerSelection.Item(7L), sut.uiState.value.brewSelection)
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 1) { deviceRepository.updateDevice(Device(deviceId, "Spindel", 7L)) }
    }

    /**
     * Проверяет сохранение Selection.Item в состоянии:
     * - Дано: устройство загружено без варки.
     * - Когда: пользователь выбирает варку через интент BrewSelected с Item.
     * - Ожидаем: brewSelection в состоянии равен выбранному Item.
     */
    @Test
    @DisplayName("Должен обновлять выбор варки при интенте BrewSelected.Item")
    fun shouldUpdateBrewSelectionWhenItemSelected() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = null))
        stubBrews()
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.BrewSelected(PickerSelection.Item(11L)))

        // Assert
        assertEquals(PickerSelection.Item(11L), sut.uiState.value.brewSelection)
    }

    /**
     * Проверяет отсутствие сохранения без загруженного устройства:
     * - Дано: getDevice завершается ошибкой, устройство в состоянии отсутствует.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: updateDevice не вызывается.
     */
    @Test
    @DisplayName("Должен пропускать сохранение, когда устройство не загружено")
    fun shouldNotSaveWhenDeviceIsNotLoaded() = runTest(testDispatcher) {
        // Arrange
        coEvery { deviceRepository.getDevice(deviceId) } returns
            Result.failure(DeviceException.NotFound(deviceId))
        stubBrews()
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.SaveDevice)

        // Assert
        coVerify(exactly = 0) { deviceRepository.updateDevice(any()) }
    }

    /**
     * Проверяет сохранение выбора при интенте None:
     * - Дано: устройство с варкой загружено, отправлен интент BrewSelected с None.
     * - Когда: состояние проверяется после изменения имени.
     * - Ожидаем: выбор варки не изменился (Item(3)).
     */
    @Test
    @DisplayName("Должен сохранять текущий выбор варки при интенте BrewSelected.None")
    fun shouldKeepBrewSelectionWhenNoneSelected() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        coEvery { deviceRepository.updateDevice(any()) } returns
            Result.success(Device(deviceId, "Spindel", brewId = 3L))
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.BrewSelected(PickerSelection.None))

        // Assert
        assertEquals(PickerSelection.Item(3L), sut.uiState.value.brewSelection)
    }

    /**
     * Проверяет флаг сохранения в процессе выполнения:
     * - Дано: updateDevice не завершается сразу, имя изменено.
     * - Когда: пользователь отправляет интент SaveDevice, затем разблокирует репозиторий.
     * - Ожидаем: во время сохранения isSaving равен true, после завершения — false.
     */
    @Test
    @DisplayName("Должен поднимать и опускать флаг isSaving при сохранении")
    fun shouldToggleSavingFlagDuringSave() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        val gate = CompletableDeferred<Result<Device>>()
        coEvery { deviceRepository.updateDevice(any()) } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceEditIntent.NameChanged("New Name"))
        sut.handleIntent(DeviceEditIntent.SaveDevice)
        assertTrue(sut.uiState.value.isSaving)

        gate.complete(Result.success(Device(deviceId, "New Name", brewId = 3L)))

        // Assert
        assertFalse(sut.uiState.value.isSaving)
    }

    /**
     * Проверяет эффект ошибки при сбое сохранения:
     * - Дано: updateDevice завершается ошибкой DeviceException.Storage.
     * - Когда: пользователь отправляет интент SaveDevice.
     * - Ожидаем: эмитится эффект ShowError с ресурсом devices_error_storage.
     */
    @Test
    @DisplayName("Должен эмитить ошибку хранилища при сбое сохранения")
    fun shouldEmitStorageErrorWhenSaveFails() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = 3L))
        stubBrews()
        coEvery { deviceRepository.updateDevice(any()) } returns
            Result.failure(DeviceException.Storage(null))
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            sut.handleIntent(DeviceEditIntent.NameChanged("New Name"))
            sut.handleIntent(DeviceEditIntent.SaveDevice)
            val message = (awaitItem() as DeviceEditEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.devices_error_storage, (message as UiText.StringResource).resId)
        }
    }

    /**
     * Проверяет сортировку и маппинг списка варок:
     * - Дано: репозиторий варок эмитит список варок в произвольном порядке дат.
     * - Когда: состояние экрана читается.
     * - Ожидаем: список brews отсортирован по убыванию даты (самая свежая сверху).
     */
    @Test
    @DisplayName("Должен сортировать варки по убыванию даты и маппить в UI-модель")
    fun shouldSortBrewsByDescendingDateAndMapToUi() = runTest(testDispatcher) {
        // Arrange
        val oldBrew = Brew(1L, "Old Lager", LocalDateTime.of(2023, 1, 1, 10, 0), false)
        val newBrew = Brew(2L, "New Stout", deviceDate, true)
        stubDevice()
        stubBrews(listOf(oldBrew, newBrew))
        val sut = createViewModel()

        // Act
        val brews = sut.uiState.value.brews

        // Assert
        assertEquals(2, brews.size)
        assertEquals(2L, brews.first().id)
        assertEquals(1L, brews.last().id)
        assertEquals(true, brews.first().isActive)
        assertTrue(brews.first().dateText.isNotBlank())
    }

    /**
     * Проверяет эффект ошибки при сбое наблюдения за списком варок:
     * - Дано: поток варок завершается исключением с сообщением.
     * - Когда: подписчик на effect получает ошибку источника данных.
     * - Ожидаем: эмитится эффект ShowError с DynamicString, экран не падает.
     */
    @Test
    @DisplayName("Должен эмитить ошибку при сбое потока варок и не ронять экран")
    fun shouldEmitErrorWhenBrewObservationFails() = runTest(testDispatcher) {
        // Arrange
        stubDevice(Device(deviceId, "Spindel", brewId = null))
        val gate = CompletableDeferred<Unit>()
        every { brewRepository.observeBrews() } returns flow {
            // Ошибка источника возникнет только после открытия подписки на effect
            gate.await()
            throw RuntimeException("Brew stream broken")
        }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Unit)
            val message = (awaitItem() as DeviceEditEffect.ShowError).message
            assertEquals("Brew stream broken", (message as UiText.DynamicString).value)
            // Состояние устройства при этом сохранено
            assertEquals("Spindel", sut.uiState.value.device?.name)
        }
    }

    /**
     * Проверяет маппинг ошибки устройства NotFound:
     * - Дано: getDevice завершается ошибкой DeviceException.NotFound с сообщением.
     * - Когда: подписчик на effect получает результат загрузки.
     * - Ожидаем: эмитится эффект ShowError с DynamicString и текстом исключения.
     */
    @Test
    @DisplayName("Должен эмитить текст DeviceException.NotFound при отсутствии устройства")
    fun shouldEmitNotFoundErrorTextWhenDeviceNotFound() = runTest(testDispatcher) {
        // Arrange
        val gate = CompletableDeferred<Result<Device>>()
        coEvery { deviceRepository.getDevice(deviceId) } coAnswers { gate.await() }
        stubBrews()
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(DeviceException.NotFound(deviceId)))
            val message = (awaitItem() as DeviceEditEffect.ShowError).message
            assertTrue(message is UiText.DynamicString)
            assertTrue((message as UiText.DynamicString).value.contains(deviceId.toString()))
        }
    }
}