package ru.vik.spindel.feature.rawdata

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class BrewSelectionTest {

    private val brew = BrewUi(
        id = 1L,
        name = "Hazy IPA",
        date = LocalDateTime.of(2026, 9, 1, 12, 0),
        dateText = "Sep 1, 2026",
        isActive = true,
        metricsCount = 0,
    )

    /**
     * Проверяет выбор варки по идентификатору:
     * - Дано: BrewSelection.Brew с варкой и целевая варка с тем же id, но другими полями.
     * - Когда: вызывается isSelected(target).
     * - Ожидаем: true - сравнение идёт только по id.
     */
    @Test
    @DisplayName("Считает варку выбранной при совпадении id, игнорируя другие поля")
    fun shouldReturnTrueWhenTargetIdMatches() {
        // Arrange
        val sameIdDifferentFields = brew.copy(name = "Hazy IPA (обновлено)", metricsCount = 5)
        val selection = BrewSelection.Brew(brew)

        // Act & Assert
        assertTrue(selection.isSelected(sameIdDifferentFields))
        assertTrue(selection.isSelected(brew))
    }

    /**
     * Проверяет выбор варки при несовпадении идентификаторов:
     * - Дано: BrewSelection.Brew(id = 1) и целевая варка с id = 2.
     * - Когда: вызывается isSelected(target).
     * - Ожидаем: false.
     */
    @Test
    @DisplayName("Не считает варку выбранной при несовпадении id")
    fun shouldReturnFalseWhenTargetIdDiffers() {
        // Arrange
        val otherBrew = brew.copy(id = 2L)
        val selection = BrewSelection.Brew(brew)

        // Act & Assert
        assertFalse(selection.isSelected(otherBrew))
    }

    /**
     * Проверяет выбор варки для состояний без конкретной варки:
     * - Дано: BrewSelection.NotSelected и BrewSelection.Unassigned.
     * - Когда: вызывается isSelected(target).
     * - Ожидаем: false в обоих случаях.
     */
    @Test
    @DisplayName("Не считает варку выбранной для NotSelected и Unassigned")
    fun shouldReturnFalseForNonBrewSelections() {
        // Act & Assert
        assertFalse(BrewSelection.NotSelected.isSelected(brew))
        assertFalse(BrewSelection.Unassigned.isSelected(brew))
    }
}