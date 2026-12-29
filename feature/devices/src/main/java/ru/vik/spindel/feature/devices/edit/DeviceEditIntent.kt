package ru.vik.spindel.feature.devices.edit

import ru.vik.spindel.core.designsystem.component.picker.PickerSelection

/** Намерения пользователя при редактировании устройства. **/
sealed interface DeviceEditIntent {
    /** Загрузка данных устройства. **/
    object LoadDevice : DeviceEditIntent

    /** Изменение имени устройства. **/
    data class NameChanged(val name: String) : DeviceEditIntent

    /** Выбор варки устройства. **/
    data class BrewSelected(val selection: PickerSelection) : DeviceEditIntent

    /** Сохранение изменений устройства. **/
    object SaveDevice : DeviceEditIntent
}