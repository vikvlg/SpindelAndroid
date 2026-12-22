package ru.vik.spindel.core.network.fake

import jakarta.inject.Inject
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource

/** Удаленный источник фейковых данных для работы с устройствами. **/
class DevicesRemoteDataSourceFake @Inject constructor() : DevicesRemoteDataSource {
    private var deviceKey: Long = 0
    private val deviceList: List<Device> = listOf(
        Device(++deviceKey, "Второй"),
    )

    override suspend fun getDevice(deviceId: Long): Result<Device> = suspendRunCatching {
        deviceList.find { it.id == deviceId } ?: throw NoSuchElementException("Устройство с id=$deviceId не найдено")
    }

    override suspend fun getDeviceList(): Result<List<Device>> = suspendRunCatching {
        deviceList
    }
}