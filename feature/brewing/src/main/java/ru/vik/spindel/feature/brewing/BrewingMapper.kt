package ru.vik.spindel.feature.brewing

import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.metrics.api.Metric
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

fun Metric.toMetricUi(locale: Locale = Locale.getDefault()): MetricUi {
    return MetricUi(
        id = id,
        dateText = date.toMetricDateText(),
        gravityText = gravity.formattedOneDecimal(locale),
        temperatureText = temperature.formattedOneDecimal(locale),
    )
}

fun List<Metric>.toMetricUi(locale: Locale = Locale.getDefault()): List<MetricUi> = map { it.toMetricUi(locale) }

private fun LocalDateTime.toBrewDateText(
    dateStyle: FormatStyle = FormatStyle.MEDIUM,
): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(dateStyle)
    return this.format(formatter)
}

private fun LocalDateTime.toMetricDateText(
    dateStyle: FormatStyle = FormatStyle.SHORT,
    timeStyle: FormatStyle = FormatStyle.SHORT,
): String {
    val formatter = DateTimeFormatter.ofLocalizedDateTime(dateStyle, timeStyle)
    return this.format(formatter)
}

private fun Double.formattedOneDecimal(locale: Locale): String {
    return String.format(locale, "%.1f", this)
}
