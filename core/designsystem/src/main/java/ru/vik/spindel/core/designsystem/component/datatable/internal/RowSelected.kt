package ru.vik.spindel.core.designsystem.component.datatable.internal

/** Тип выделения строки таблицы. **/
internal enum class RowSelected(
    internal val isSelected: Boolean,
) {
    /** Обычная строка. **/
    NoSelected(false),
    /** Выделение по диапазону. **/
    Ranged(true),
    /** Обычное выделение. **/
    Selected(true),
}
