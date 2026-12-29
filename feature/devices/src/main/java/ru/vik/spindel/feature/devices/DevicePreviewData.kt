package ru.vik.spindel.feature.devices

import ru.vik.spindel.feature.devices.model.DeviceUi

/** Данные для превью экранов. */
object DevicePreviewData {
    val deviceList = listOf(
        DeviceUi(id = 1L, name = "Шпиндель", brewId = 42L),
        DeviceUi(id = 2L, name = "iSpindel"),
        DeviceUi(id = 3L, name = "Супер-шпиндель"),
    )
}