package ru.vik.spindel.core.network.fake

import jakarta.inject.Inject
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource

/** Удаленный источник фейковых данных для работы с устройствами. **/
class DevicesRemoteDataSourceFake @Inject constructor() : DevicesRemoteDataSource {
    private var deviceKey: Long = 0
    private val deviceList: List<Device> = listOf(
        Device(++deviceKey, "Второй"),
    )

    override suspend fun getDevice(deviceId: Long): Result<Device> {
        val device = deviceList.find { it.id == deviceId }
        return if (device != null)
            Result.success(device)
        else
            Result.failure(Exception("Не найдено"))
    }

    override suspend fun getDeviceList(): Result<List<Device>> {
        return Result.success(deviceList)
    }
}