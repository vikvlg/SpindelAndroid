package ru.vik.spindel.feature.brewing.chart

import ru.vik.spindel.core.designsystem.UiText

sealed interface BrewChartEffect {
    data class ShowError(val message: UiText) : BrewChartEffect
}
