package ru.vik.spindel.feature.devices.edit

import ru.vik.spindel.core.designsystem.UiText

/** Эффекты при редактировании устройства. **/
sealed interface DeviceEditEffect {
    /** Отображение ошибки операции. **/
    data class ShowError(val message: UiText) : DeviceEditEffect
}