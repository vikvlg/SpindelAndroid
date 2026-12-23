package ru.vik.spindel.core.devices.api

import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    /** Наблюдает за списком устройств из локального источника данных. */
    fun observeDevices(): Flow<List<Device>>

    /** Синхронизирует список устройств с удалённым источником данных. */
    suspend fun refreshDevices(): Result<Unit>
}