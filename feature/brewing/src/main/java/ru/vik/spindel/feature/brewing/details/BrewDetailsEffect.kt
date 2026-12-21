package ru.vik.spindel.feature.brewing.details

import ru.vik.spindel.core.designsystem.UiText

sealed interface BrewDetailsEffect {
    data class ShowError(val message: UiText) : BrewDetailsEffect
}