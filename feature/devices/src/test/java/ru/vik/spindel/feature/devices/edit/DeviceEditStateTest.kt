package ru.vik.spindel.feature.devices.edit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.designsystem.component.picker.PickerSelection

class DeviceEditStateTest {

    /**
     * Проверяет значения состояния по умолчанию:
     * - Дано: конструктор DeviceEditState без параметров.
     * - Когда: создаётся состояние.
     * - Ожидаем: флаги выключены, устройство и имя пусты,
     *   список варок пуст, выбор варки равен Unassigned.
     */
    @Test
    @DisplayName("Должен содержать значения по умолчанию для начального состояния")
    fun shouldHaveDefaultValuesForInitialState() {
        // Arrange
        val state = DeviceEditState()

        // Act & Assert
        assertFalse(state.isLoading)
        assertFalse(state.isSaving)
        assertNull(state.device)
        assertEquals("", state.nameDraft)
        assertEquals(emptyList<ru.vik.spindel.feature.devices.brew.BrewUi>(), state.brews)
        assertEquals(PickerSelection.Unassigned, state.brewSelection)
    }

    /**
     * Проверяет копирование состояния с изменением полей:
     * - Дано: состояние с загруженным устройством и флагами.
     * - Когда: вызывается copy с изменением имени и флага сохранения.
     * - Ожидаем: изменённые поля обновлены, остальные сохранены.
     */
    @Test
    @DisplayName("Должен сохранять неизменённые поля при копировании с изменением")
    fun shouldKeepUnchangedFieldsWhenCopying() {
        // Arrange
        val state = DeviceEditState(
            isLoading = false,
            isSaving = false,
            device = ru.vik.spindel.feature.devices.model.DeviceUi(
                id = 1L,
                name = "One",
                brewId = null,
            ),
            nameDraft = "One",
            brewSelection = PickerSelection.Item(7L),
        )

        // Act
        val copied = state.copy(isSaving = true, nameDraft = "Two")

        // Assert
        assertTrue(copied.isSaving)
        assertEquals("Two", copied.nameDraft)
        assertEquals("One", copied.device?.name)
        assertEquals(PickerSelection.Item(7L), copied.brewSelection)
    }
}