package ru.vik.spindel.feature.rawdata

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.metrics.api.Metric
import java.time.LocalDateTime
import java.util.Locale

class RawDataMapperTest {

    private lateinit var originalLocale: Locale

    @BeforeEach
    fun setUp() {
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @AfterEach
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Nested
    inner class BrewMapping {

        /**
         * Проверяет полное отображение полей Brew в BrewUi:
         * - Дано: Brew с известными полями и переданным count.
         * - Когда: вызывается toBrewUi.
         * - Ожидаем: все поля скопированы, metricsCount проброшен, dateText не пуст.
         */
        @Test
        @DisplayName("Должен переносить все поля Brew в BrewUi, включая metricsCount")
        fun shouldMapAllBrewFields() {
            // Arrange
            val brew = Brew(
                id = 42L,
                name = "Hazy IPA",
                date = LocalDateTime.of(2026, 9, 1, 12, 30),
                isActive = true,
            )

            // Act
            val brewUi = brew.toBrewUi(metricsCount = 7)

            // Assert
            assertEquals(42L, brewUi.id)
            assertEquals("Hazy IPA", brewUi.name)
            assertEquals(brew.date, brewUi.date)
            assertTrue(brewUi.isActive)
            assertEquals(7, brewUi.metricsCount)
            assertTrue(brewUi.dateText.isNotEmpty())
        }

        /**
         * Проверяет форматирование даты варки (MEDIUM, локаль US):
         * - Дано: Brew с датой 5 марта 2024 года.
         * - Когда: вызывается toBrewUi с локалью по умолчанию US.
         * - Ожидаем: dateText отформатирован как "Mar 5, 2024".
         */
        @Test
        @DisplayName("Форматирует дату варки по стилю MEDIUM для локали US")
        fun shouldFormatBrewDateWithMediumStyleForUsLocale() {
            // Arrange
            val brew = Brew(
                id = 1L,
                name = "Stout",
                date = LocalDateTime.of(2024, 3, 5, 18, 30),
                isActive = false,
            )

            // Act
            val brewUi = brew.toBrewUi(metricsCount = 0)

            // Assert
            assertEquals("Mar 5, 2024", brewUi.dateText)
        }
    }

    @Nested
    inner class MetricMapping {

        /**
         * Проверяет маппинг Metric в MetricUi для локали US:
         * - Дано: Metric с gravity = 1.25 и temperature = 20.6.
         * - Когда: вызывается toMetricUi(Locale.US).
         * - Ожидаем: значения отформатированы с одним знаком после точки ("1.3", "20.6").
         */
        @Test
        @DisplayName("Форматирует гравитацию и температуру с одним знаком для локали US")
        fun shouldFormatOneDecimalForUsLocale() {
            // Arrange
            val metric = Metric(1L, LocalDateTime.of(2026, 9, 1, 14, 30), gravity = 1.25, temperature = 20.6)

            // Act
            val metricUi = metric.toMetricUi(Locale.US)

            // Assert
            assertEquals(1L, metricUi.id)
            assertEquals("1.3", metricUi.gravityText)
            assertEquals("20.6", metricUi.temperatureText)
        }

        /**
         * Проверяет форматирование для локали ru-RU:
         * - Дано: тот же Metric с gravity = 1.25 и temperature = 20.6.
         * - Когда: вызывается toMetricUi(ru-RU).
         * - Ожидаем: десятичный разделитель - запятая ("1,3", "20,6").
         */
        @Test
        @DisplayName("Форматирует гравитацию и температуру с запятой для локали ru-RU")
        fun shouldFormatOneDecimalForRussianLocale() {
            // Arrange
            val metric = Metric(1L, LocalDateTime.of(2026, 9, 1, 14, 30), gravity = 1.25, temperature = 20.6)

            // Act
            val metricUi = metric.toMetricUi(Locale.forLanguageTag("ru-RU"))

            // Assert
            assertEquals("1,3", metricUi.gravityText)
            assertEquals("20,6", metricUi.temperatureText)
        }

        /**
         * Проверяет форматирование даты метрики (SHORT + SHORT, локаль по умолчанию US):
         * - Дано: Metric с датой 2024-03-05 14:30.
         * - Когда: вызывается toMetricUi.
         * - Ожидаем: dateText содержит короткую дату и время.
         */
        @Test
        @DisplayName("Форматирует дату и время метрики коротким стилем для локали US")
        fun shouldFormatMetricDateTextForUsLocale() {
            // Arrange
            val metric = Metric(1L, LocalDateTime.of(2024, 3, 5, 14, 30), gravity = 1.0, temperature = 20.0)

            // Act
            val metricUi = metric.toMetricUi(Locale.US)

            // Assert
            // В CLDR-формате US перед PM используется узкий неразрывный пробел (U+202F).
            assertEquals("3/5/24, 2:30\u202FPM", metricUi.dateText)
        }

        /**
         * Проверяет маппинг списка метрик:
         * - Дано: список из двух метрик и пустой список.
         * - Когда: вызывается List<Metric>.toMetricUi().
         * - Ожидаем: порядок элементов сохранён, пустой список маппится в пустой.
         */
        @Test
        @DisplayName("Маппит список метрик с сохранением порядка и корректно обрабатывает пустой список")
        fun shouldMapMetricListPreservingOrder() {
            // Arrange
            val metric1 = Metric(1L, LocalDateTime.of(2026, 9, 1, 12, 0), gravity = 1.05, temperature = 20.0)
            val metric2 = Metric(2L, LocalDateTime.of(2026, 9, 1, 13, 0), gravity = 1.06, temperature = 20.5)

            // Act
            val mapped = listOf(metric1, metric2).toMetricUi(Locale.US)
            val emptyMapped = emptyList<Metric>().toMetricUi(Locale.US)

            // Assert
            assertEquals(listOf(metric1.toMetricUi(Locale.US), metric2.toMetricUi(Locale.US)), mapped)
            assertEquals(emptyList<MetricUi>(), emptyMapped)
        }
    }
}