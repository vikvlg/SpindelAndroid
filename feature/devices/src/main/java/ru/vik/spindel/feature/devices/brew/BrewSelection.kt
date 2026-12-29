package ru.vik.spindel.feature.devices.brew

/** Выбор варки. **/
sealed interface BrewSelection {
    /** Идентификатор выбранной варки; `null` — привязки нет. **/
    val brewId: Long?

    /** Устройство не привязано ни к одной варке. **/
    data object Unassigned : BrewSelection {
        override val brewId: Long? = null
    }

    /** Привязка к конкретной варке. **/
    data class Brew(val id: Long, val name: String) : BrewSelection {
        override val brewId: Long? = id
    }
}