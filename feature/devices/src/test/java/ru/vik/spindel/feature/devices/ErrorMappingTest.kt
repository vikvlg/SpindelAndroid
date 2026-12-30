package ru.vik.spindel.feature.devices

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.DeviceException

class ErrorMappingTest {

    /**
     * Проверяет маппинг сетевой ошибки в UI-текст:
     * - Дано: исключение DeviceException.Network.
     * - Когда: вызывается toUiText.
     * - Ожидаем: UiText.StringResource с ресурсом devices_error_network.
     */
    @Test
    @DisplayName("Должен маппить DeviceException.Network в ресурс devices_error_network")
    fun shouldMapNetworkExceptionToNetworkErrorResource() {
        // Arrange
        val error: Throwable = DeviceException.Network(null)

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_list_load_failure)

        // Assert
        assertTrue(uiText is UiText.StringResource)
        assertEquals(R.string.devices_error_network, (uiText as UiText.StringResource).resId)
    }

    /**
     * Проверяет маппинг ошибки хранилища в UI-текст:
     * - Дано: исключение DeviceException.Storage.
     * - Когда: вызывается toUiText.
     * - Ожидаем: UiText.StringResource с ресурсом devices_error_storage.
     */
    @Test
    @DisplayName("Должен маппить DeviceException.Storage в ресурс devices_error_storage")
    fun shouldMapStorageExceptionToStorageErrorResource() {
        // Arrange
        val error: Throwable = DeviceException.Storage(null)

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_edit_save_failure)

        // Assert
        assertTrue(uiText is UiText.StringResource)
        assertEquals(R.string.devices_error_storage, (uiText as UiText.StringResource).resId)
    }

    /**
     * Проверяет маппинг обычного исключения с сообщением:
     * - Дано: RuntimeException с текстом сообщения.
     * - Когда: вызывается toUiText.
     * - Ожидаем: UiText.DynamicString с текстом сообщения исключения.
     */
    @Test
    @DisplayName("Должен возвращать DynamicString с сообщением для исключения с текстом")
    fun shouldMapExceptionWithMessageToDynamicString() {
        // Arrange
        val error: Throwable = RuntimeException("Network timeout")

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_list_load_failure)

        // Assert
        assertTrue(uiText is UiText.DynamicString)
        assertEquals("Network timeout", (uiText as UiText.DynamicString).value)
    }

    /**
     * Проверяет маппинг DeviceException.NotFound:
     * - Дано: исключение NotFound с текстом сообщения, не являющееся Network или Storage.
     * - Когда: вызывается toUiText.
     * - Ожидаем: UiText.DynamicString с сообщением исключения.
     */
    @Test
    @DisplayName("Должен возвращать DynamicString с сообщением для DeviceException.NotFound")
    fun shouldMapNotFoundExceptionToDynamicString() {
        // Arrange
        val error: Throwable = DeviceException.NotFound(42L)

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_edit_save_failure)

        // Assert
        assertTrue(uiText is UiText.DynamicString)
        assertTrue((uiText as UiText.DynamicString).value.contains("42"))
    }

    /**
     * Проверяет fallback для исключения без сообщения:
     * - Дано: RuntimeException без текста сообщения.
     * - Когда: вызывается toUiText с fallback-ресурсом.
     * - Ожидаем: UiText.StringResource с переданным fallback-ресурсом.
     */
    @Test
    @DisplayName("Должен использовать fallback-ресурс для исключения без сообщения")
    fun shouldUseFallbackResourceWhenExceptionHasNoMessage() {
        // Arrange
        val error: Throwable = RuntimeException()

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_list_load_failure)

        // Assert
        assertTrue(uiText is UiText.StringResource)
        assertEquals(
            R.string.devices_list_load_failure,
            (uiText as UiText.StringResource).resId
        )
    }

    /**
     * Проверяет fallback для второго сценария использования:
     * - Дано: исключение без сообщения.
     * - Когда: вызывается toUiText с редактируемым fallback-ресурсом.
     * - Ожидаем: UiText.StringResource с ресурсом devices_edit_save_failure.
     */
    @Test
    @DisplayName("Должен использовать fallback-ресурс экрана редактирования без сообщения")
    fun shouldUseEditFallbackResourceWhenExceptionHasNoMessage() {
        // Arrange
        val error: Throwable = IllegalStateException()

        // Act
        val uiText = error.toUiText(fallbackResId = R.string.devices_edit_save_failure)

        // Assert
        assertTrue(uiText is UiText.StringResource)
        assertEquals(
            R.string.devices_edit_save_failure,
            (uiText as UiText.StringResource).resId
        )
    }
}