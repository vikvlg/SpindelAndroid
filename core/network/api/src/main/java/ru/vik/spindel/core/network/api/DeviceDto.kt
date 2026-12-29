package ru.vik.spindel.core.network.api

/**
 * DTO устройства, передаваемое через сеть.
 *
 * @property id Идентификатор устройства.
 * @property name Название устройства.
 * @property brewId Идентификатор варки, к которой привязано устройство;
 * `null` — устройство не привязано ни к одной варке.
 */
data class DeviceDto(
    val id: Long,
    val name: String,
    val brewId: Long? = null,
)