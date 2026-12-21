package ru.vik.spindel.feature.brewing.chart

import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ChartToolsTest {

    @Nested
    inner class CoordinateConversion {

        /**
         * Проверяет перевод полуночи 1 января 1970 года в координату X:
         * - Дано: LocalDateTime 00:00 01.01.1970 (начало эпохи Unix).
         * - Когда: вызывается toChartX.
         * - Ожидаем: результат равен 0.0.
         */
        @Test
        @DisplayName("Должен возвращать 0.0 для начала эпохи Unix")
        fun shouldReturnZeroForEpochStart() {
            // Arrange
            val epochStart = LocalDateTime.of(1970, 1, 1, 0, 0)

            // Act
            val x = epochStart.toChartX()

            // Assert
            assertEquals(0.0, x)
        }

        /**
         * Проверяет перевод полночных суток в целые координаты X:
         * - Дано: LocalDateTime 00:00 двух последовательных суток после эпохи.
         * - Когда: вызывается toChartX.
         * - Ожидаем: значения кратны 1.0 и отличаются ровно на сутки.
         */
        @Test
        @DisplayName("Должен возвращать целые значения X для полночных моментов")
        fun shouldReturnWholeDaysForMidnightMoments() {
            // Arrange
            val day1 = LocalDateTime.of(1970, 1, 2, 0, 0)
            val day5 = LocalDateTime.of(1970, 1, 6, 0, 0)

            // Act
            val x1 = day1.toChartX()
            val x5 = day5.toChartX()

            // Assert
            assertEquals(1.0, x1)
            assertEquals(5.0, x5)
        }

        /**
         * Проверяет перевод промежуточного времени суток:
         * - Дано: LocalDateTime в 12:00 дня с известным номером суток от эпохи.
         * - Когда: вызывается toChartX.
         * - Ожидаем: результат равен номеру суток плюс половина суток (0.5).
         */
        @Test
        @DisplayName("Должен возвращать дробную координату X для промежуточного времени суток")
        fun shouldReturnFractionalXForMidday() {
            // Arrange
            val date = LocalDate.of(2024, 3, 5)
            val noon = date.atTime(12, 0)

            // Act
            val x = noon.toChartX()

            // Assert
            assertEquals(date.toEpochDay() + 0.5, x)
        }

        /**
         * Проверяет обратное преобразование координаты X в дату (округление к ближайшим суткам):
         * - Дано: координаты X с разными дробными частями (0.4, 1.6, 2.5).
         * - Когда: вызывается toChartDate.
         * - Ожидаем: дата округляется к ближайшим целым суткам (0, 2, 3).
         */
        @Test
        @DisplayName("Должен округлять координату X к ближайшим целым суткам")
        fun shouldRoundXCoordinateToNearestDay() {
            // Arrange & Act & Assert
            assertEquals(LocalDate.of(1970, 1, 1), 0.4.toChartDate())
            assertEquals(LocalDate.of(1970, 1, 3), 1.6.toChartDate())
            assertEquals(LocalDate.of(1970, 1, 4), 2.5.toChartDate())
        }

        /**
         * Проверяет симметричное округление отрицательных координат X:
         * - Дано: отрицательные координаты X (-0.4 и -1.6).
         * - Когда: вызывается toChartDate.
         * - Ожидаем: -0.4 округляется к 0, -1.6 к -2 (суткам до эпохи).
         */
        @Test
        @DisplayName("Должен корректно округлять отрицательные координаты X")
        fun shouldRoundNegativeXCoordinates() {
            // Arrange & Act & Assert
            assertEquals(LocalDate.of(1970, 1, 1), (-0.4).toChartDate())
            assertEquals(LocalDate.of(1969, 12, 30), (-1.6).toChartDate())
        }

        /**
         * Проверяет сквозное преобразование даты и времени через координату X:
         * - Дано: LocalDateTime около полуночи (11:59) — момент, не переходящий через границу суток при округлении.
         * - Когда: вызывается toChartX и затем toChartDate.
         * - Ожидаем: исходная дата восстановлена без изменений.
         */
        @Test
        @DisplayName("Должен восстанавливать дату при сквозном преобразовании туда и обратно")
        fun shouldRestoreDateAfterRoundTripConversion() {
            // Arrange
            val dateTime = LocalDateTime.of(1970, 1, 5, 11, 59)

            // Act
            val restored = dateTime.toChartX().toChartDate()

            // Assert
            assertEquals(dateTime.toLocalDate(), restored)
        }
    }

    @Nested
    inner class RangeProviders {

        private val delegate = object : CartesianLayerRangeProvider {}

        /**
         * Проверяет расширение диапазона X до целых суток:
         * - Дано: диапазон X от 0.3 до 5.7.
         * - Когда: вызываются getMinX и getMaxX у WholeDaysRangeProvider.
         * - Ожидаем: минимум округляется вниз до 0.0, максимум вверх до 6.0.
         */
        @Test
        @DisplayName("Должен расширять диапазон X до целых суток вниз и вверх")
        fun shouldExpandXRangeToWholeDays() {
            // Arrange
            val provider = WholeDaysRangeProvider(delegate)

            // Act & Assert
            assertEquals(0.0, provider.getMinX(0.3, 5.7, ExtraStoreHolder.store))
            assertEquals(6.0, provider.getMaxX(0.3, 5.7, ExtraStoreHolder.store))
        }

        /**
         * Проверяет, что диапазон X уже выровнен по суткам:
         * - Дано: диапазон X от 2.0 до 5.0 (целые значения).
         * - Когда: вызываются getMinX и getMaxX у WholeDaysRangeProvider.
         * - Ожидаем: значения не изменяются.
         */
        @Test
        @DisplayName("Не должен изменять уже выровненный по суткам диапазон X")
        fun shouldNotChangeWholeDayXRange() {
            // Arrange
            val provider = WholeDaysRangeProvider(delegate)

            // Act & Assert
            assertEquals(2.0, provider.getMinX(2.0, 5.0, ExtraStoreHolder.store))
            assertEquals(5.0, provider.getMaxX(2.0, 5.0, ExtraStoreHolder.store))
        }

        /**
         * Проверяет добавление запаса по Y вокруг данных:
         * - Дано: данные от 0.5 до 9.5 и запас 1.0.
         * - Когда: вызываются getMinY и getMaxY у PaddedYRange с запасом 1.0.
         * - Ожидаем: минимум опущен до -1.0 (floor от -0.5), максимум поднят до 11.0 (ceil от 10.5).
         */
        @Test
        @DisplayName("Должен добавлять запас по Y и округлять наружу")
        fun shouldPadYRangeOutwards() {
            // Arrange
            val provider = PaddedYRange(padding = 1.0)

            // Act & Assert
            assertEquals(-1.0, provider.getMinY(0.5, 9.5, ExtraStoreHolder.store))
            assertEquals(11.0, provider.getMaxY(0.5, 9.5, ExtraStoreHolder.store))
        }

        /**
         * Проверяет добавление запаса по Y для отрицательного диапазона:
         * - Дано: данные от -3.2 до -1.1 и запас 1.0.
         * - Когда: вызываются getMinY и getMaxY у PaddedYRange.
         * - Ожидаем: минимум опущен до -5.0 (floor от -4.2), максимум поднят до -0.0 (ceil от -0.1).
         */
        @Test
        @DisplayName("Должен корректно добавлять запас по Y для отрицательного диапазона")
        fun shouldPadNegativeYRange() {
            // Arrange
            val provider = PaddedYRange(padding = 1.0)

            // Act & Assert
            assertEquals(-5.0, provider.getMinY(-3.2, -1.1, ExtraStoreHolder.store))
            assertEquals(-0.0, provider.getMaxY(-3.2, -1.1, ExtraStoreHolder.store))
        }

        /**
         * Проверяет нулевой запас по Y:
         * - Дано: данные от 0.2 до 0.8 и запас 0.0.
         * - Когда: вызываются getMinY и getMaxY у PaddedYRange с нулевым запасом.
         * - Ожидаем: границы округляются наружу до 0.0 и 1.0.
         */
        @Test
        @DisplayName("Не должен добавлять запас при нулевом значении padding")
        fun shouldNotPadWhenPaddingIsZero() {
            // Arrange
            val provider = PaddedYRange(padding = 0.0)

            // Act & Assert
            assertEquals(0.0, provider.getMinY(0.2, 0.8, ExtraStoreHolder.store))
            assertEquals(1.0, provider.getMaxY(0.2, 0.8, ExtraStoreHolder.store))
        }
    }

    private object ExtraStoreHolder {
        val store: ExtraStore = mockk()
    }
}