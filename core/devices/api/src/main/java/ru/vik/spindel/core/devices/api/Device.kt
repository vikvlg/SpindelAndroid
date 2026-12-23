package ru.vik.spindel.core.devices.api

/**
 * Устройство для съёма показаний сусла.
 *
 * @property id Идентификатор устройства.
 * @property name Название устройства.
 * @property brewId Идентификатор варки, к которой привязано устройство;
 * `null` — устройство не привязано ни к одной варке.
 */
data class Device(
    val id: Long,
    val name: String,
    val brewId: Long? = null,
)