package ru.vik.spindel.feature.devices

import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.DeviceException

/** Преобразует исключение репозитория в текст для пользователя. */
internal fun Throwable.toUiText(fallbackResId: Int): UiText = when (this) {
    is DeviceException.Network -> UiText.StringResource(R.string.devices_error_network)
    is DeviceException.Storage -> UiText.StringResource(R.string.devices_error_storage)
    else -> message?.let { UiText.DynamicString(it) }
        ?: UiText.StringResource(fallbackResId)
}