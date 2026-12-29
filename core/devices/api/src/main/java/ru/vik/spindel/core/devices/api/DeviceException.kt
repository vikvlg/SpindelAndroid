package ru.vik.spindel.core.devices.api

/**
 * Исключения репозитория устройств.
 *
 * Несут техническую (отладочную) информацию для диагностики.
 * Маппинг в понятные пользователю сообщения должен выполняться на UI-слое.
 */
sealed class DeviceException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** Ошибка обращения к удалённому источнику данных. */
    class Network(cause: Throwable?) :
        DeviceException("Failed to fetch devices from remote data source", cause)

    /** Ошибка обращения к локальному хранилищу. */
    class Storage(cause: Throwable?) :
        DeviceException("Failed to save devices to local storage", cause)

    /** Устройство не найдено в локальном хранилище. */
    class NotFound(deviceId: Long) :
        DeviceException("Device with id=$deviceId not found in local storage")
}