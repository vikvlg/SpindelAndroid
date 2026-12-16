package ru.vik.spindel.feature.rawdata

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.vik.spindel.core.designsystem.UiText

class RawDataStateTest {

    /**
     * Проверяет нормализацию диапазона при обратном порядке индексов:
     * - Дано: Active с anchorIndex = 5 и lastIndex = 2.
     * - Когда: запрашивается selectRange.
     * - Ожидаем: диапазон нормализован в 2..5.
     */
    @Test
    @DisplayName("Нормализует selectRange, когда anchorIndex больше lastIndex")
    fun shouldNormalizeSelectRangeWhenAnchorGreaterThanLast() {
        // Arrange
        val state = RangeSelectionState.Active(anchorIndex = 5, expandSelection = true, lastIndex = 2)

        // Act
        val range = state.selectRange

        // Assert
        assertEquals(2..5, range)
    }

    /**
     * Проверяет диапазон по умолчанию:
     * - Дано: Active без явного lastIndex.
     * - Когда: lastIndex по умолчанию равен anchorIndex.
     * - Ожидаем: selectRange состоит из одной строки.
     */
    @Test
    @DisplayName("Возвращает одноэлементный диапазон, когда lastIndex равен anchorIndex")
    fun shouldReturnSingleElementRangeWhenLastEqualsAnchor() {
        // Arrange
        val state = RangeSelectionState.Active(anchorIndex = 3, expandSelection = false)

        // Act & Assert
        assertEquals(3, state.lastIndex)
        assertEquals(3..3, state.selectRange)
    }

    /**
     * Проверяет extension-свойства состояния неактивного режима:
     * - Дано: RangeSelectionState.NotActive.
     * - Когда: запрашиваются range, count и inRangeMode.
     * - Ожидаем: range = null, count = 0, inRangeMode = false.
     */
    @Test
    @DisplayName("Возвращает null и 0 для range/count в неактивном режиме")
    fun shouldReportEmptyRangeAndZeroCountWhenNotActive() {
        // Arrange
        val state: RangeSelectionState = RangeSelectionState.NotActive

        // Act & Assert
        assertNull(state.range)
        assertEquals(0, state.count)
        assertFalse(state.inRangeMode)
    }

    /**
     * Проверяет extension-свойства активного режима с включённым расширением:
     * - Дано: Active(anchor = 1, last = 4, expand = true).
     * - Когда: запрашиваются range, count и inRangeMode.
     * - Ожидаем: range = 1..4, count = 4 (включительно), inRangeMode = true.
     */
    @Test
    @DisplayName("Считает размер диапазона включительно для активного режима")
    fun shouldReportInclusiveRangeSizeWhenActive() {
        // Arrange
        val state = RangeSelectionState.Active(anchorIndex = 1, expandSelection = true, lastIndex = 4)

        // Act & Assert
        assertEquals(1..4, state.range)
        assertEquals(4, state.count)
        assertTrue(state.inRangeMode)
    }

    /**
     * Проверяет состояние селектора для выбора NotSelected:
     * - Дано: BrewSelection.NotSelected.
     * - Когда: вызывается toSelectorState().
     * - Ожидаем: заголовок из строкового ресурса, подзаголовок null, isPlaceholder = true.
     */
    @Test
    @DisplayName("Формирует селектор с placeholder-заголовком для NotSelected")
    fun shouldBuildPlaceholderSelectorStateForNotSelected() {
        // Act
        val selectorState = BrewSelection.NotSelected.toSelectorState()

        // Assert
        assertTrue(selectorState.title is UiText.StringResource)
        assertEquals(R.string.rawdata_brew_not_selected, (selectorState.title as UiText.StringResource).resId)
        assertNull(selectorState.subtitle)
        assertTrue(selectorState.isPlaceholder)
    }

    /**
     * Проверяет состояние селектора для выбора Unassigned:
     * - Дано: BrewSelection.Unassigned.
     * - Когда: вызывается toSelectorState().
     * - Ожидаем: заголовок из строкового ресурса unassigned, isPlaceholder = false.
     */
    @Test
    @DisplayName("Формирует селектор с заголовком Unassigned без placeholder")
    fun shouldBuildUnassignedSelectorState() {
        // Act
        val selectorState = BrewSelection.Unassigned.toSelectorState()

        // Assert
        assertTrue(selectorState.title is UiText.StringResource)
        assertEquals(R.string.rawdata_brew_unassigned, (selectorState.title as UiText.StringResource).resId)
        assertNull(selectorState.subtitle)
        assertFalse(selectorState.isPlaceholder)
    }

    /**
     * Проверяет состояние селектора для выбора конкретной варки:
     * - Дано: BrewSelection.Brew с именем и датой.
     * - Когда: вызывается toSelectorState().
     * - Ожидаем: заголовок - DynamicString с именем варки, подзаголовок - текст даты.
     */
    @Test
    @DisplayName("Формирует селектор с именем варки и подзаголовком-датой для Brew")
    fun shouldBuildBrewSelectorState() {
        // Arrange
        val brew = BrewUi(
            id = 1L,
            name = "Hazy IPA",
            date = java.time.LocalDateTime.of(2026, 9, 1, 12, 0),
            dateText = "Sep 1, 2026",
            isActive = true,
            metricsCount = 0,
        )

        // Act
        val selectorState = BrewSelection.Brew(brew).toSelectorState()

        // Assert
        assertTrue(selectorState.title is UiText.DynamicString)
        assertEquals("Hazy IPA", (selectorState.title as UiText.DynamicString).value)
        assertEquals("Sep 1, 2026", selectorState.subtitle)
        assertFalse(selectorState.isPlaceholder)
    }

    /**
     * Проверяет начальное состояние RawDataState:
     * - Дано: создание RawDataState() без параметров.
     * - Когда: читаются поля по умолчанию.
     * - Ожидаем: метрики и варки пустые, выбор NotSelected, режим диапазона неактивен.
     */
    @Test
    @DisplayName("Инициализирует состояние значениями по умолчанию")
    fun shouldInitializeDefaultState() {
        // Act
        val state = RawDataState()

        // Assert
        assertEquals(false, state.metrics.isLoading)
        assertEquals(emptyList<MetricUi>(), state.metrics.list)
        assertEquals(emptySet<Long>(), state.metrics.selected)
        assertEquals(emptyList<BrewUi>(), state.brewPicker.brews)
        assertEquals(BrewSelection.NotSelected, state.brewPicker.selection)
        assertEquals(0, state.brewPicker.unassignedCount)
        assertTrue(state.brewSelector.title is UiText.StringResource)
        assertEquals(R.string.rawdata_brew_not_selected, (state.brewSelector.title as UiText.StringResource).resId)
        assertEquals(RangeSelectionState.NotActive, state.rangeSelection)
    }
}