package ru.vik.spindel.feature.devices.brew

/** UI-представление варки для селектора. */
data class BrewUi(
    val id: Long,
    val name: String,
    val dateText: String,
    val isActive: Boolean,
)