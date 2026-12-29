package ru.vik.spindel.feature.devices.list

/** Намерения пользователя при работе со списком устройств. **/
sealed interface DeviceListIntent {
    /** Обновление списка устройств. **/
    object RefreshDeviceList : DeviceListIntent

    /** Добавление нового устройства. **/
    data class AddDevice(val name: String) : DeviceListIntent

    /** Удаление устройства. **/
    data class DeleteDevice(val deviceId: Long) : DeviceListIntent
}