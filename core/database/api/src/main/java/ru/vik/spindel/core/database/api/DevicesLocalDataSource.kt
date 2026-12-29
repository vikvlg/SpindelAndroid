package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.devices.api.Device

/** Локальный источник данных для работы с устройствами. **/
interface DevicesLocalDataSource {
    /** Наблюдает за списком устройств. */
    fun observeDevices(): Flow<List<Device>>

    /** Возвращает устройство по идентификатору или `null`, если оно не найдено. */
    suspend fun getDevice(deviceId: Long): Device?

    /** Добавляет или обновляет одно устройство. */
    suspend fun addDevice(device: Device)

    /** Добавляет или обновляет список устройств. */
    suspend fun addDevices(list: List<Device>)

    /** Обновляет название и привязку к варке устройства. */
    suspend fun updateDevice(device: Device)

    /** Удаляет устройство по идентификатору. */
    suspend fun deleteDevice(deviceId: Long)
}