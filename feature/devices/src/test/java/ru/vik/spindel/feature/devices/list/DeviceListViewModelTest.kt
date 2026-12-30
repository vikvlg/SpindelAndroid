package ru.vik.spindel.feature.devices.list

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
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
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceException
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.feature.devices.R

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val deviceRepository: DeviceRepository = mockk()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = DeviceListViewModel(deviceRepository)

    /**
     * Проверяет успешную первичную загрузку списка:
     * - Дано: репозиторий наблюдает за списком из одного устройства, refreshDevices завершается успехом.
     * - Когда: список подписывается на uiState, а загрузка завершается успехом.
     * - Ожидаем: состояние содержит устройство, флаги загрузки сняты.
     */
    @Test
    @DisplayName("Должен эмитить загруженный список и снять флаги загрузки после успешной первичной загрузки")
    fun shouldEmitLoadedListAndClearFlagsWhenFirstLoadSucceeds() = runTest(testDispatcher) {
        // Arrange
        val device = Device(id = 1L, name = "Spindel One", brewId = null)
        every { deviceRepository.observeDevices() } returns MutableStateFlow(listOf(device))
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        val sut = createViewModel()

        // Act & Assert
        sut.uiState.test {
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertFalse(state.isFirstLoading)
            assertEquals(1, state.deviceList.size)
            assertEquals(1L, state.deviceList.first().id)
            assertEquals("Spindel One", state.deviceList.first().name)
        }
    }

    /**
     * Проверяет обновление списка данных из репозитория:
     * - Дано: поток репозитория с одним устройством.
     * - Когда: в поток репозитория приходит новый список устройств.
     * - Ожидаем: uiState эмитит обновленный список.
     */
    @Test
    @DisplayName("Должен обновлять список устройств при изменении данных репозитория")
    fun shouldUpdateDeviceListWhenRepositoryEmitsNewData() = runTest(testDispatcher) {
        // Arrange
        val firstDevice = Device(id = 1L, name = "One", brewId = null)
        val secondDevice = Device(id = 2L, name = "Two", brewId = 5L)
        val devicesFlow = MutableStateFlow(listOf(firstDevice))
        every { deviceRepository.observeDevices() } returns devicesFlow
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        val sut = createViewModel()

        // Act & Assert
        sut.uiState.test {
            devicesFlow.value = listOf(firstDevice, secondDevice)
            val state = expectMostRecentItem()
            assertEquals(2, state.deviceList.size)
            assertEquals(2L, state.deviceList.last().id)
            assertEquals(5L, state.deviceList.last().brewId)
        }
    }

    /**
     * Проверяет эффект ошибки с текстом из исключения при сбое обновления:
     * - Дано: refreshDevices завершается ошибкой с сообщением.
     * - Когда: подписчик на effect получает результат обновления.
     * - Ожидаем: эмитится эффект ShowError с DynamicString и текстом исключения.
     */
    @Test
    @DisplayName("Должен эмитить ошибку с текстом исключения при сбое обновления списка")
    fun shouldEmitDynamicStringErrorWhenRefreshFailsWithMessage() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { deviceRepository.refreshDevices() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException("Network timeout")))
            val effect = awaitItem()
            assertTrue(effect is DeviceListEffect.ShowError)
            val message = (effect as DeviceListEffect.ShowError).message
            assertEquals("Network timeout", (message as UiText.DynamicString).value)
        }
    }

    /**
     * Проверяет маппинг сетевой ошибки при сбое обновления:
     * - Дано: refreshDevices завершается ошибкой DeviceException.Network.
     * - Когда: подписчик на effect получает результат обновления.
     * - Ожидаем: эмитится эффект ShowError с ресурсом devices_error_network.
     */
    @Test
    @DisplayName("Должен эмитить ошибку устройства с сервера при DeviceException.Network")
    fun shouldEmitNetworkErrorResourceWhenRefreshFailsWithNetworkException() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { deviceRepository.refreshDevices() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(DeviceException.Network(null)))
            val message = (awaitItem() as DeviceListEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.devices_error_network, (message as UiText.StringResource).resId)
        }
    }

    /**
     * Проверяет fallback-ошибку при сбое обновления:
     * - Дано: refreshDevices завершается ошибкой без сообщения.
     * - Когда: подписчик на effect получает результат обновления.
     * - Ожидаем: эмитится эффект ShowError со строковым ресурсом devices_list_load_failure.
     */
    @Test
    @DisplayName("Должен эмитить fallback-ошибку, когда у исключения обновления нет сообщения")
    fun shouldEmitFallbackResourceErrorWhenRefreshFailsWithoutMessage() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { deviceRepository.refreshDevices() } coAnswers { gate.await() }
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            gate.complete(Result.failure(RuntimeException()))
            val message = (awaitItem() as DeviceListEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.devices_list_load_failure, (message as UiText.StringResource).resId)
        }
    }

    /**
     * Проверяет добавление устройства с обрезкой пробелов:
     * - Дано: первичная загрузка завершена, репозиторий Создает устройство.
     * - Когда: пользователь отправляет интент AddDevice с именем из пробелов.
     * - Ожидаем: createDevice вызывается с обрезанным именем, ошибка не эмитится.
     */
    @Test
    @DisplayName("Должен создавать устройство с обрезанным именем")
    fun shouldCreateDeviceWithTrimmedName() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        coEvery { deviceRepository.createDevice(any(), any()) } returns
            Result.success(Device(id = 9L, name = "New Device", brewId = null))
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceListIntent.AddDevice("  New Device  "))

        // Assert
        coVerify(exactly = 1) { deviceRepository.createDevice("New Device", null) }
    }

    /**
     * Проверяет игнорирование пустого имени при добавлении:
     * - Дано: первичная загрузка завершена.
     * - Когда: пользователь отправляет интент AddDevice с пустым или пробельным именем.
     * - Ожидаем: createDevice не вызывается.
     */
    @Test
    @DisplayName("Должен игнорировать добавление устройства с пустым именем")
    fun shouldNotCreateDeviceWhenNameIsBlank() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceListIntent.AddDevice(""))
        sut.handleIntent(DeviceListIntent.AddDevice("   "))

        // Assert
        coVerify(exactly = 0) { deviceRepository.createDevice(any(), any()) }
    }

    /**
     * Проверяет эффект ошибки при сбое добавления:
     * - Дано: createDevice завершается ошибкой с сообщением.
     * - Когда: пользователь отправляет интент AddDevice.
     * - Ожидаем: эмитится эффект ShowError с текстом исключения.
     */
    @Test
    @DisplayName("Должен эмитить ошибку с текстом исключения при сбое создания устройства")
    fun shouldEmitErrorWhenCreateDeviceFails() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        coEvery { deviceRepository.createDevice(any(), any()) } returns
            Result.failure(RuntimeException("Create failed"))
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            sut.handleIntent(DeviceListIntent.AddDevice("New Device"))
            val message = (awaitItem() as DeviceListEffect.ShowError).message
            assertEquals("Create failed", (message as UiText.DynamicString).value)
        }
    }

    /**
     * Проверяет удаление устройства по идентификатору:
     * - Дано: первичная загрузка завершена, deleteDevice завершается успехом.
     * - Когда: пользователь отправляет интент DeleteDevice.
     * - Ожидаем: deleteDevice вызывается с тем же идентификатором, ошибка не эмитится.
     */
    @Test
    @DisplayName("Должен удалять устройство по идентификатору")
    fun shouldDeleteDeviceById() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        coEvery { deviceRepository.deleteDevice(any()) } returns Result.success(Unit)
        val sut = createViewModel()

        // Act
        sut.handleIntent(DeviceListIntent.DeleteDevice(deviceId = 7L))

        // Assert
        coVerify(exactly = 1) { deviceRepository.deleteDevice(7L) }
    }

    /**
     * Проверяет эффект ошибки при сбое удаления:
     * - Дано: deleteDevice завершается ошибкой DeviceException.Storage.
     * - Когда: пользователь отправляет интент DeleteDevice.
     * - Ожидаем: эмитится эффект ShowError с ресурсом devices_error_storage.
     */
    @Test
    @DisplayName("Должен эмитить ошибку хранилища при сбое удаления устройства")
    fun shouldEmitStorageErrorWhenDeleteDeviceFails() = runTest(testDispatcher) {
        // Arrange
        every { deviceRepository.observeDevices() } returns MutableStateFlow(emptyList())
        coEvery { deviceRepository.refreshDevices() } returns Result.success(Unit)
        coEvery { deviceRepository.deleteDevice(any()) } returns
            Result.failure(DeviceException.Storage(null))
        val sut = createViewModel()

        // Act & Assert
        sut.effect.test {
            sut.handleIntent(DeviceListIntent.DeleteDevice(deviceId = 7L))
            val message = (awaitItem() as DeviceListEffect.ShowError).message
            assertTrue(message is UiText.StringResource)
            assertEquals(R.string.devices_error_storage, (message as UiText.StringResource).resId)
        }
    }
}