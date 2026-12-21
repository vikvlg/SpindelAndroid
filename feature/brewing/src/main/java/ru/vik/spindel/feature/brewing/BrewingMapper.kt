package ru.vik.spindel.feature.brewing

import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.brews.api.BrewStats
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.feature.brewing.details.BrewDetailsData
import ru.vik.spindel.feature.brewing.model.BrewUi
import ru.vik.spindel.feature.brewing.model.MetricUi
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun Brew.toBrewUi(): BrewUi {
    return BrewUi(id, name, date.toBrewDateText(), isActive)
}

internal fun List<Brew>.toBrewUi(): List<BrewUi> = map(Brew::toBrewUi)

internal fun Metric.toMetricUi(locale: Locale = Locale.getDefault()): MetricUi {
    return MetricUi(
        id = id,
        dateText = date.toMetricDateText(locale),
        gravityText = gravity.formattedOneDecimal(locale),
        temperatureText = temperature.formattedOneDecimal(locale),
    )
}

internal fun List<Metric>.toMetricUi(locale: Locale = Locale.getDefault()): List<MetricUi> = map { it.toMetricUi(locale) }

internal fun BrewStats.toBrewDetailsData(locale: Locale = Locale.getDefault()): BrewDetailsData {
    return BrewDetailsData(
        minGravity.formattedOneDecimal(locale),
        maxGravity.formattedOneDecimal(locale),
        minTemperature.formattedOneDecimal(locale),
        maxTemperature.formattedOneDecimal(locale),
        duration)
}

private fun LocalDateTime.toBrewDateText(
    dateStyle: FormatStyle = FormatStyle.MEDIUM,
): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(dateStyle)
    return this.format(formatter)
}

private fun LocalDateTime.toMetricDateText(
    locale: Locale,
    dateStyle: FormatStyle = FormatStyle.SHORT,
    timeStyle: FormatStyle = FormatStyle.SHORT,
): String {
    val formatter = DateTimeFormatter.ofLocalizedDateTime(dateStyle, timeStyle).withLocale(locale)
    return this.format(formatter)
}

private fun Double.formattedOneDecimal(locale: Locale): String {
    return String.format(locale, "%.1f", this)
}
