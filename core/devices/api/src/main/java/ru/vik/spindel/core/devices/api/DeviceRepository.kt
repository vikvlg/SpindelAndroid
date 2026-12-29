package ru.vik.spindel.core.devices.api

import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    /** Наблюдает за списком устройств из локального источника данных. */
    fun observeDevices(): Flow<List<Device>>

    /** Возвращает устройство по идентификатору из локального источника данных. */
    suspend fun getDevice(deviceId: Long): Result<Device>

    /** Создает устройство на удаленном источнике данных и сохраняет его локально. */
    suspend fun createDevice(name: String, brewId: Long? = null): Result<Device>

    /** Обновляет устройство на удаленном источнике данных и локально. */
    suspend fun updateDevice(device: Device): Result<Device>

    /** Удаляет устройство с удаленного источника данных и из локального хранилища. */
    suspend fun deleteDevice(deviceId: Long): Result<Unit>

    /** Синхронизирует список устройств с удаленным источником данных. */
    suspend fun refreshDevices(): Result<Unit>
}