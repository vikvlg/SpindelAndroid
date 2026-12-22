package ru.vik.spindel.feature.brewing.list

/** Намерения пользователя при работе со списком варок. **/
sealed interface BrewListIntent {
    /** Обновление списка варок. **/
    object RefreshBrewList : BrewListIntent
}