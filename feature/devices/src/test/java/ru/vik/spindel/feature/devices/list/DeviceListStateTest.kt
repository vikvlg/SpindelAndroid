package ru.vik.spindel.feature.devices.list

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.feature.devices.model.DeviceUi

class DeviceListStateTest {

    /**
     * Проверяет значения состояния по умолчанию:
     * - Дано: конструктор DeviceListState без параметров.
     * - Когда: создаётся состояние.
     * - Ожидаем: isFirstLoading = true, isLoading = false, список устройств пуст.
     */
    @Test
    @DisplayName("Должен содержать значения по умолчанию для начального состояния")
    fun shouldHaveDefaultValuesForInitialState() {
        // Arrange
        val state = DeviceListState()

        // Act & Assert
        assertTrue(state.isFirstLoading)
        assertFalse(state.isLoading)
        assertEquals(emptyList<DeviceUi>(), state.deviceList)
    }

    /**
     * Проверяет копирование состояния с изменением полей:
     * - Дано: состояние с заполненными полями.
     * - Когда: вызывается copy с изменением флага загрузки и списка.
     * - Ожидаем: изменённые поля обновлены, остальные сохранены.
     */
    @Test
    @DisplayName("Должен сохранять неизменённые поля при копировании с изменением")
    fun shouldKeepUnchangedFieldsWhenCopying() {
        // Arrange
        val devices = listOf(DeviceUi(id = 1L, name = "One", brewId = null))
        val state = DeviceListState(
            isFirstLoading = false,
            isLoading = false,
            deviceList = devices,
        )

        // Act
        val copied = state.copy(isLoading = true)

        // Assert
        assertTrue(copied.isLoading)
        assertFalse(copied.isFirstLoading)
        assertEquals(devices, copied.deviceList)
    }
}