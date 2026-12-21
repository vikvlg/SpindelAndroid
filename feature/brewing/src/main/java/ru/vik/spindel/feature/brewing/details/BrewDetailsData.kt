package ru.vik.spindel.feature.brewing.details

data class BrewDetailsData(
    val minGravityText: String,
    val maxGravityText: String,
    val minTemperatureText: String,
    val maxTemperatureText: String,
    /** Продолжительность брожения, сутки. **/
    val duration: Int,
)
