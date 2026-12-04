package ru.vik.spindel.core.network.api

import ru.vik.spindel.core.devices.api.Device

/** Удаленный источник данных для работы с устройствами. **/
interface DevicesRemoteDataSource {
    //    fun createDevice(): DeviceDto
    suspend fun getDevice(deviceId: Long): Result<Device>
    suspend fun getDeviceList(): Result<List<Device>>
}