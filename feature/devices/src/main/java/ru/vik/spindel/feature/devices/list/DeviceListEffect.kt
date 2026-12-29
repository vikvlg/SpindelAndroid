package ru.vik.spindel.feature.devices.list

import ru.vik.spindel.core.designsystem.UiText

/** Эффекты при работе со списком устройств. **/
sealed interface DeviceListEffect {
    /** Отображение ошибки операции. **/
    data class ShowError(val message: UiText) : DeviceListEffect
}