package ru.vik.spindel.feature.devices

import ru.vik.spindel.feature.devices.brew.BrewUi
import ru.vik.spindel.feature.devices.model.DeviceUi

/** Данные для превью экранов. */
object DevicePreviewData {
    val deviceList = listOf(
        DeviceUi(id = 1L, name = "Шпиндель", brewId = 42L),
        DeviceUi(id = 2L, name = "iSpindel"),
        DeviceUi(id = 3L, name = "Супер-шпиндель"),
    )

    val brewList = listOf(
        BrewUi(id = 42L, name = "IPA №5", dateText = "5 окт. 2026 г.", isActive = true),
        BrewUi(id = 43L, name = "Стаут №2", dateText = "1 окт. 2026 г.", isActive = false),
        BrewUi(id = 44L, name = "Лагер №7", dateText = "20 сент. 2026 г.", isActive = false),
    )
}