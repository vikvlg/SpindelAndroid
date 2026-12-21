package ru.vik.spindel.feature.brewing

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.metrics.api.Metric
import java.time.LocalDateTime
import java.util.Locale

class BrewingMapperTest {

    private lateinit var originalLocale: Locale

    @BeforeEach
    fun setUp() {
        originalLocale = Locale.getDefault()
    }

    @AfterEach
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Nested
    inner class BrewMapping {

        /**
         * Проверяет перенос всех полей Brew в BrewUi:
         * - Дано: Brew с известными полями.
         * - Когда: вызывается toBrewUi.
         * - Ожидаем: id, name, isActive скопированы, dateText заполнен и не пуст.
         */
        @Test
        @DisplayName("Должен переносить все поля Brew в BrewUi")
        fun shouldMapAllBrewFields() {
            // Arrange
            Locale.setDefault(Locale.US)
            val brew = Brew(
                id = 42L,
                name = "Hazy IPA",
                date = LocalDateTime.of(2026, 9, 1, 12, 30),
                isActive = true,
            )

            // Act
            val brewUi = brew.toBrewUi()

            // Assert
            assertEquals(42L, brewUi.id)
            assertEquals("Hazy IPA", brewUi.name)
            assertTrue(brewUi.isActive)
            assertTrue(brewUi.dateText.isNotEmpty())
        }

        /**
         * Проверяет маппинг списка Brew:
         * - Дано: список из двух варок.
         * - Когда: вызывается List<Brew>.toBrewUi.
         * - Ожидаем: список того же размера, элементы смэплены по порядку.
         */
        @Test
        @DisplayName("Должен маппить список Brew в список BrewUi с сохранением порядка")
        fun shouldMapBrewListInOrder() {
            // Arrange
            Locale.setDefault(Locale.US)
            val brews = listOf(
                Brew(1L, "Stout", LocalDateTime.of(2024, 1, 10, 8, 0), false),
                Brew(2L, "Lager", LocalDateTime.of(2024, 2, 20, 9, 0), true),
            )

            // Act
            val brewUiList = brews.toBrewUi()

            // Assert
            assertEquals(2, brewUiList.size)
            assertEquals(1L, brewUiList[0].id)
            assertEquals("Stout", brewUiList[0].name)
            assertEquals(2L, brewUiList[1].id)
            assertEquals("Lager", brewUiList[1].name)
        }

        /**
         * Проверяет форматирование даты варки (MEDIUM) для локали US:
         * - Дано: Brew с датой 5 марта 2024 года и локаль US.
         * - Когда: вызывается toBrewUi.
         * - Ожидаем: dateText равен "Mar 5, 2024".
         */
        @Test
        @DisplayName("Форматирует дату варки по стилю MEDIUM для локали US")
        fun shouldFormatBrewDateWithMediumStyleForUsLocale() {
            // Arrange
            Locale.setDefault(Locale.US)
            val brew = Brew(
                id = 1L,
                name = "Stout",
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                isActive = false,
            )

            // Act
            val brewUi = brew.toBrewUi()

            // Assert
            assertEquals("Mar 5, 2024", brewUi.dateText)
        }

        /**
         * Проверяет форматирование даты варки (MEDIUM) для локали ru-RU:
         * - Дано: Brew с датой 5 марта 2024 года и локаль ru-RU.
         * - Когда: вызывается toBrewUi.
         * - Ожидаем: dateText равен "05.03.2024".
         */
        @Test
        @DisplayName("Форматирует дату варки по стилю MEDIUM для локали ru-RU")
        fun shouldFormatBrewDateWithMediumStyleForRuLocale() {
            // Arrange
            Locale.setDefault(Locale.forLanguageTag("ru-RU"))
            val brew = Brew(
                id = 1L,
                name = "Stout",
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                isActive = false,
            )

            // Act
            val brewUi = brew.toBrewUi()

            // Assert
            // В формате CLDR перед "г." используется узкий неразрывный пробел (U+202F)
            assertEquals("5 мар. 2024\u202fг.", brewUi.dateText)
        }
    }

    @Nested
    inner class MetricMapping {

        /**
         * Проверяет маппинг Metric в MetricUi для локали US:
         * - Дано: Metric с датой 5 марта 2024 18:30, плотностью 1.25 и температурой -2.5.
         * - Когда: вызывается toMetricUi с локалью US.
         * - Ожидаем: id скопирован, числовые значения отформатированы с одним знаком после запятой, дата в коротком формате.
         */
        @Test
        @DisplayName("Должен маппить Metric в MetricUi с форматированием для локали US")
        fun shouldMapMetricToUiForUsLocale() {
            // Arrange
            val metric = Metric(
                id = 7L,
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                gravity = 1.25,
                temperature = -2.5,
            )

            // Act
            val metricUi = metric.toMetricUi(locale = Locale.US)

            // Assert
            assertEquals(7L, metricUi.id)
            assertEquals("1.3", metricUi.gravityText)
            assertEquals("-2.5", metricUi.temperatureText)
            // В формате CLDR перед "PM" используется узкий неразрывный пробел (U+202F)
            assertEquals("3/5/24, 6:30\u202fPM", metricUi.dateText)
        }

        /**
         * Проверяет форматирование Metric для локали ru-RU:
         * - Дано: Metric с плотностью 1.25 и локаль ru-RU.
         * - Когда: вызывается toMetricUi с локалью ru-RU.
         * - Ожидаем: десятичный разделитель - запятая, дата по локальному короткому формату.
         */
        @Test
        @DisplayName("Должен маппить Metric в MetricUi с десятичной запятой для локали ru-RU")
        fun shouldMapMetricToUiForRuLocale() {
            // Arrange
            val metric = Metric(
                id = 7L,
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                gravity = 1.25,
                temperature = 20.46,
            )

            // Act
            val metricUi = metric.toMetricUi(locale = Locale.forLanguageTag("ru-RU"))

            // Assert
            assertEquals("1,3", metricUi.gravityText)
            assertEquals("20,5", metricUi.temperatureText)
            assertEquals("05.03.2024, 18:30", metricUi.dateText)
        }

        /**
         * Проверяет приоритет явно переданной локали над локалью по умолчанию:
         * - Дано: локаль по умолчанию ru-RU и Metric с плотностью 1.25.
         * - Когда: вызывается toMetricUi с явной локалью US.
         * - Ожидаем: gravityText отформатирован точкой ("1.3"), несмотря на дефолтную локаль.
         */
        @Test
        @DisplayName("Должен использовать явно переданную локаль вместо локали по умолчанию")
        fun shouldUseExplicitLocaleOverDefault() {
            // Arrange
            Locale.setDefault(Locale.forLanguageTag("ru-RU"))
            val metric = Metric(
                id = 7L,
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                gravity = 1.25,
                temperature = 1.0,
            )

            // Act
            val metricUi = metric.toMetricUi(locale = Locale.US)

            // Assert
            assertEquals("1.3", metricUi.gravityText)
        }

        /**
         * Проверяет маппинг списка Metric:
         * - Дано: список из двух метрик.
         * - Когда: вызывается List<Metric>.toMetricUi.
         * - Ожидаем: список того же размера, значения смэплены по порядку.
         */
        @Test
        @DisplayName("Должен маппить список Metric в список MetricUi с сохранением порядка")
        fun shouldMapMetricListInOrder() {
            // Arrange
            val metrics = listOf(
                Metric(1L, LocalDateTime.of(2024, 1, 1, 10, 0), 1.040, 19.0),
                Metric(2L, LocalDateTime.of(2024, 1, 2, 11, 0), 1.020, 20.0),
            )

            // Act
            val metricUiList = metrics.toMetricUi(locale = Locale.US)

            // Assert
            assertEquals(2, metricUiList.size)
            assertEquals("1.0", metricUiList[0].gravityText)
            assertEquals("1.0", metricUiList[1].gravityText)
            assertEquals("19.0", metricUiList[0].temperatureText)
            assertEquals("20.0", metricUiList[1].temperatureText)
        }
    }

    @Nested
    inner class BrewStatsMapping {

        /**
         * Проверяет маппинг BrewStats в BrewDetailsData для локали US:
         * - Дано: BrewStats с известными минимальными/максимальными значениями и длительностью.
         * - Когда: вызывается toBrewDetailsData с локалью US.
         * - Ожидаем: все числовые поля отформатированы с одним знаком после запятой, duration проброшен.
         */
        @Test
        @DisplayName("Должен маппить BrewStats в BrewDetailsData для локали US")
        fun shouldMapBrewStatsToDetailsDataForUsLocale() {
            // Arrange
            val stats = BrewStats(
                brewId = 5L,
                minGravity = 1.045,
                maxGravity = 1.060,
                minTemperature = -2.5,
                maxTemperature = 20.46,
                duration = 12,
            )

            // Act
            val data = stats.toBrewDetailsData(locale = Locale.US)

            // Assert
            assertEquals("1.0", data.minGravityText)
            assertEquals("1.1", data.maxGravityText)
            assertEquals("-2.5", data.minTemperatureText)
            assertEquals("20.5", data.maxTemperatureText)
            assertEquals(12, data.duration)
        }

        /**
         * Проверяет форматирование BrewStats для локали ru-RU:
         * - Дано: BrewStats с минимальной плотностью 1.25 и локаль ru-RU.
         * - Когда: вызывается toBrewDetailsData с локалью ru-RU.
         * - Ожидаем: десятичный разделитель - запятая.
         */
        @Test
        @DisplayName("Должен маппить BrewStats в BrewDetailsData с десятичной запятой для локали ru-RU")
        fun shouldMapBrewStatsToDetailsDataForRuLocale() {
            // Arrange
            val stats = BrewStats(
                brewId = 5L,
                minGravity = 1.25,
                maxGravity = 1.25,
                minTemperature = 0.0,
                maxTemperature = 0.0,
                duration = 0,
            )

            // Act
            val data = stats.toBrewDetailsData(locale = Locale.forLanguageTag("ru-RU"))

            // Assert
            assertEquals("1,3", data.minGravityText)
            assertEquals("1,3", data.maxGravityText)
            assertEquals("0,0", data.minTemperatureText)
            assertEquals("0,0", data.maxTemperatureText)
            assertEquals(0, data.duration)
        }
    }
}