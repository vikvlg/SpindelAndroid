package ru.vik.spindel.core.database.api

import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.devices.api.Device

interface DeviceLocalDataSource {
    fun observeDevices(): Flow<List<Device>>

    suspend fun addDevice(device: Device)
    suspend fun addDevices(list: List<Device>)
}