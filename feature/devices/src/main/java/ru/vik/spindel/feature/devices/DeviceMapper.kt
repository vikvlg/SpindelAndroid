package ru.vik.spindel.feature.devices

import ru.vik.spindel.core.brews.api.Brew
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.feature.devices.brew.BrewUi
import ru.vik.spindel.feature.devices.model.DeviceUi
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun Device.toDeviceUi(): DeviceUi {
    return DeviceUi(id, name, brewId)
}

internal fun List<Device>.toDeviceUi(): List<DeviceUi> = map(Device::toDeviceUi)

internal fun Brew.toBrewUi(): BrewUi {
    return BrewUi(id, name, date.toBrewDateText(), isActive)
}

internal fun List<Brew>.toBrewUi(): List<BrewUi> = map(Brew::toBrewUi)

private fun LocalDateTime.toBrewDateText(
    dateStyle: FormatStyle = FormatStyle.MEDIUM,
): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(dateStyle)
    return this.format(formatter)
}