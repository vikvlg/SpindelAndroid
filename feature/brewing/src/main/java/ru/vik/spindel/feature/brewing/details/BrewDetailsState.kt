package ru.vik.spindel.feature.brewing.details

import ru.vik.spindel.feature.brewing.model.BrewUi

data class BrewDetailsState(
    val isLoading: Boolean = false,
    val brew: BrewUi? = null,
    val details: BrewDetailsData? = null
)
