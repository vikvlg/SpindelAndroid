package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.devices.api.Device

/** Локальный источник данных для работы с устройствами. **/
interface DevicesLocalDataSource {
    /** Наблюдает за списком устройств. */
    fun observeDevices(): Flow<List<Device>>

    /** Добавляет или обновляет одно устройство. */
    suspend fun addDevice(device: Device)

    /** Добавляет или обновляет список устройств. */
    suspend fun addDevices(list: List<Device>)
}