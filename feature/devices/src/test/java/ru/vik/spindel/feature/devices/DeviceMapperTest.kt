package ru.vik.spindel.feature.devices

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.devices.api.Device
import java.time.LocalDateTime
import java.util.Locale

class DeviceMapperTest {

    @Nested
    inner class DeviceMapping {

        /**
         * Проверяет маппинг устройства в UI-модель:
         * - Дано: устройство с id, именем и привязанной варкой.
         * - Когда: вызывается toDeviceUi.
         * - Ожидаем: поля UI-модели совпадают с полями доменной модели.
         */
        @Test
        @DisplayName("Должен маппить все поля устройства в DeviceUi")
        fun shouldMapAllDeviceFields() {
            // Arrange
            val device = Device(id = 1L, name = "Spindel One", brewId = 10L)

            // Act
            val ui = device.toDeviceUi()

            // Assert
            assertEquals(1L, ui.id)
            assertEquals("Spindel One", ui.name)
            assertEquals(10L, ui.brewId)
        }

        /**
         * Проверяет маппинг устройства без привязки к варке:
         * - Дано: устройство с brewId = null.
         * - Когда: вызывается toDeviceUi.
         * - Ожидаем: brewId UI-модели равен null.
         */
        @Test
        @DisplayName("Должен сохранять null в brewId при отсутствии привязки к варке")
        fun shouldKeepNullBrewIdWhenDeviceIsUnassigned() {
            // Arrange
            val device = Device(id = 2L, name = "Free Sensor", brewId = null)

            // Act
            val ui = device.toDeviceUi()

            // Assert
            assertEquals(null, ui.brewId)
        }

        /**
         * Проверяет маппинг списка устройств:
         * - Дано: список из двух устройств.
         * - Когда: вызывается toDeviceUi для списка.
         * - Ожидаем: список UI-моделей содержит два элемента с теми же данными.
         */
        @Test
        @DisplayName("Должен маппить список устройств в список DeviceUi")
        fun shouldMapDeviceList() {
            // Arrange
            val devices = listOf(
                Device(id = 1L, name = "One", brewId = null),
                Device(id = 2L, name = "Two", brewId = 5L),
            )

            // Act
            val uiList = devices.toDeviceUi()

            // Assert
            assertEquals(2, uiList.size)
            assertEquals("One", uiList[0].name)
            assertEquals("Two", uiList[1].name)
            assertEquals(5L, uiList[1].brewId)
        }

        /**
         * Проверяет маппинг пустого списка устройств:
         * - Дано: пустой список устройств.
         * - Когда: вызывается toDeviceUi для списка.
         * - Ожидаем: результат — пустой список.
         */
        @Test
        @DisplayName("Должен возвращать пустой список для пустого списка устройств")
        fun shouldReturnEmptyListWhenSourceIsEmpty() {
            // Arrange
            val devices = emptyList<Device>()

            // Act
            val uiList = devices.toDeviceUi()

            // Assert
            assertEquals(emptyList<ru.vik.spindel.feature.devices.model.DeviceUi>(), uiList)
        }
    }

    @Nested
    inner class BrewMapping {

        /**
         * Проверяет маппинг варки в UI-модель:
         * - Дано: варка с id, именем, датой и флагом активности.
         * - Когда: вызывается toBrewUi с локалью по умолчанию.
         * - Ожидаем: поля UI-модели совпадают с полями доменной модели,
         *   дата отформатирована по стилю MEDIUM.
         */
        @Test
        @DisplayName("Должен маппировать все поля варки в BrewUi")
        fun shouldMapAllBrewFields() {
            // Arrange
            val brew = Brew(
                id = 7L,
                name = "Stout",
                date = LocalDateTime.of(2024, 3, 5, 18, 0),
                isActive = true,
            )
            val originalLocale = Locale.getDefault()
            try {
                Locale.setDefault(Locale.US)

                // Act
                val ui = brew.toBrewUi()

                // Assert
                assertEquals(7L, ui.id)
                assertEquals("Stout", ui.name)
                assertEquals(true, ui.isActive)
                assertEquals("Mar 5, 2024", ui.dateText)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

        /**
         * Проверяет форматирование даты варки для локали ru-RU:
         * - Дано: варка с фиксированной датой и локаль ru-RU.
         * - Когда: вызывается toBrewUi.
         * - Ожидаем: дата отформатирована по русскому среднему формату.
         */
        @Test
        @DisplayName("Должен форматировать дату варки по локали ru-RU")
        fun shouldFormatBrewDateWithRussianLocale() {
            // Arrange
            val brew = Brew(
                id = 8L,
                name = "Портер",
                date = LocalDateTime.of(2024, 3, 5, 18, 0),
                isActive = false,
            )
            val originalLocale = Locale.getDefault()
            try {
                Locale.setDefault(Locale.forLanguageTag("ru-RU"))

                // Act
                val ui = brew.toBrewUi()

                // Assert
                // В локали ru-RU перед сокращением «г.» используется узкий неразрывный пробел
                assertEquals("5 мар. 2024\u202Fг.", ui.dateText)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

        /**
         * Проверяет маппинг списка варок:
         * - Дано: список из двух варок.
         * - Когда: вызывается toBrewUi для списка.
         * - Ожидаем: список UI-моделей содержит две варки с теми же идентификаторами.
         */
        @Test
        @DisplayName("Должен маппить список варок в список BrewUi")
        fun shouldMapBrewList() {
            // Arrange
            val brews = listOf(
                Brew(1L, "Stout", LocalDateTime.of(2024, 3, 5, 18, 0), false),
                Brew(2L, "Lager", LocalDateTime.of(2024, 4, 10, 12, 0), true),
            )
            val originalLocale = Locale.getDefault()
            try {
                Locale.setDefault(Locale.US)

                // Act
                val uiList = brews.toBrewUi()

                // Assert
                assertEquals(2, uiList.size)
                assertEquals(1L, uiList[0].id)
                assertEquals(2L, uiList[1].id)
                assertEquals(true, uiList[1].isActive)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

        /**
         * Проверяет маппинг пустого списка варок:
         * - Дано: пустой список варок.
         * - Когда: вызывается toBrewUi для списка.
         * - Ожидаем: результат — пустой список.
         */
        @Test
        @DisplayName("Должен возвращать пустой список для пустого списка варок")
        fun shouldReturnEmptyBrewListWhenSourceIsEmpty() {
            // Arrange
            val brews = emptyList<Brew>()

            // Act
            val uiList = brews.toBrewUi()

            // Assert
            assertEquals(emptyList<ru.vik.spindel.feature.devices.brew.BrewUi>(), uiList)
        }
    }
}