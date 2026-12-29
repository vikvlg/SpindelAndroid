package ru.vik.spindel.core.network.fake

import jakarta.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource

/** Удаленный источник фейковых данных для работы с устройствами. **/
class DevicesRemoteDataSourceFake @Inject constructor() : DevicesRemoteDataSource {
    private var deviceKey: Long = 0
    private val deviceList: MutableList<Device> = mutableListOf(
        Device(++deviceKey, "Второй"),
    )
    private val mutex = Mutex()

    override suspend fun getDevice(deviceId: Long): Result<Device> = suspendRunCatching {
        simulateNetDelay()
        mutex.withLock {
            deviceList.find { it.id == deviceId }
                ?: throw NoSuchElementException("Устройство с id=$deviceId не найдено")
        }
    }

    override suspend fun getDeviceList(): Result<List<Device>> = suspendRunCatching {
        simulateNetDelay()
        mutex.withLock {
            deviceList.toList()
        }
    }

    override suspend fun createDevice(name: String, brewId: Long?): Result<Device> = suspendRunCatching {
        simulateNetDelay()
        mutex.withLock {
            Device(++deviceKey, name, brewId).also { deviceList += it }
        }
    }

    override suspend fun updateDevice(device: Device): Result<Device> = suspendRunCatching {
        simulateNetDelay()
        mutex.withLock {
            val index = deviceList.indexOfFirst { it.id == device.id }
            check(index >= 0) { "Устройство с id=${device.id} не найдено" }
            deviceList[index] = device
            device
        }
    }

    override suspend fun deleteDevice(deviceId: Long): Result<Unit> = suspendRunCatching {
        simulateNetDelay()
        mutex.withLock {
            val removed = deviceList.removeIf { it.id == deviceId }
            check(removed) { "Устройство с id=$deviceId не найдено" }
        }
    }
}