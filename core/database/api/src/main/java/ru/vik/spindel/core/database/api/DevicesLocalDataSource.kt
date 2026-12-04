package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.devices.api.Device

/** Локальный источник данных для работы с устройствами. **/
interface DevicesLocalDataSource {
    fun observeDevices(): Flow<List<Device>>

    suspend fun addDevice(device: Device)
    suspend fun addDevices(list: List<Device>)
}