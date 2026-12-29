package ru.vik.spindel.core.network.api

import ru.vik.spindel.core.devices.api.Device

/** Удаленный источник данных для работы с устройствами. **/
interface DevicesRemoteDataSource {
    /** Возвращает устройство по идентификатору. */
    suspend fun getDevice(deviceId: Long): Result<Device>

    /** Возвращает список устройств. */
    suspend fun getDeviceList(): Result<List<Device>>

    /** Создает новое устройство и возвращает его с присвоенным идентификатором. */
    suspend fun createDevice(name: String, brewId: Long?): Result<Device>

    /** Обновляет название и привязку к варке устройства; возвращает обновленное устройство. */
    suspend fun updateDevice(device: Device): Result<Device>

    /** Удаляет устройство по идентификатору. */
    suspend fun deleteDevice(deviceId: Long): Result<Unit>
}