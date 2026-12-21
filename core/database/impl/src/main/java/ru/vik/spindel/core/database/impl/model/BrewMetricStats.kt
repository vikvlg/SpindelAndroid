package ru.vik.spindel.core.database.impl.model

import androidx.room.ColumnInfo
import java.time.LocalDateTime

data class BrewMetricStats(
    @ColumnInfo(name = "brew_id")
    val brewId: Long,
    @ColumnInfo(name = "min_gravity")
    val minGravity: Double,
    @ColumnInfo(name = "max_gravity")
    val maxGravity: Double,
    @ColumnInfo(name = "min_temperature")
    val minTemperature: Double,
    @ColumnInfo(name = "max_temperature")
    val maxTemperature: Double,
    @ColumnInfo(name = "min_date")
    val minDate: LocalDateTime,
    @ColumnInfo(name = "max_date")
    val maxDate: LocalDateTime,
)
