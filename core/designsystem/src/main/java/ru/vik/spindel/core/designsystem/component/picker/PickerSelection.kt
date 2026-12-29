package ru.vik.spindel.core.designsystem.component.picker

/**
 * Выбор в пикере.
 *
 * Нейтральный по отношению к домену: оперирует только идентификаторами элементов.
 */
sealed interface PickerSelection {
    /** Ничего не выбрано. **/
    data object None : PickerSelection

    /** Выбран пункт «Без привязки». **/
    data object Unassigned : PickerSelection

    /** Выбран конкретный элемент. **/
    data class Item(val id: Long) : PickerSelection
}