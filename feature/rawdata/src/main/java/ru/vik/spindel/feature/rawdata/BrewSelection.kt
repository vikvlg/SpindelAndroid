package ru.vik.spindel.feature.rawdata

/** Выбор варки. **/
sealed interface BrewSelection {
    /** Варка не выбрана. **/
    data object NotSelected : BrewSelection

    /** Данные без привязки к какой-либо варке. **/
    data object Unassigned : BrewSelection

    /** Выбор конкретной варки. **/
    data class Brew(val brew: BrewUi) : BrewSelection

    /** Проверяет выбрана ли целевая варка. **/
    fun isSelected(target: BrewUi): Boolean =
        this is Brew && this.brew.id == target.id
}
