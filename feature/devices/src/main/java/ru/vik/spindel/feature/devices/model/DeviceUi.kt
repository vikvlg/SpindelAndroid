package ru.vik.spindel.feature.devices.model

/** UI-представление устройства. */
data class DeviceUi(
    val id: Long,
    val name: String,
    /** Идентификатор варки, к которой привязано устройство; `null` — не привязано. */
    val brewId: Long? = null,
)