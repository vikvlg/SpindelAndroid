package ru.vik.spindel.feature.brewing.list

import ru.vik.spindel.core.designsystem.UiText

/** Эффекты при работе со списком варок. **/
sealed interface BrewListEffect {
    /** Отображение ошибки обновления данных. **/
    data class ShowError(val message: UiText) : BrewListEffect
}