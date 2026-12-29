package ru.vik.spindel.feature.devices.edit

/** Намерения пользователя при редактировании устройства. **/
sealed interface DeviceEditIntent {
    /** Загрузка данных устройства. **/
    object LoadDevice : DeviceEditIntent

    /** Изменение имени устройства. **/
    data class NameChanged(val name: String) : DeviceEditIntent

    /** Сохранение изменений устройства. **/
    object SaveDevice : DeviceEditIntent
}