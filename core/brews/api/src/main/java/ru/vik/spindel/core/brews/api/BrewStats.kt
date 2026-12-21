package ru.vik.spindel.core.brews.api

data class BrewStats(
    val brewId: Long,
    val minGravity: Double,
    val maxGravity: Double,
    val minTemperature: Double,
    val maxTemperature: Double,
    val duration: Int
)
