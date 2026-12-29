package ru.vik.spindel.core.database.fake

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.vik.spindel.core.database.api.DevicesLocalDataSource
import ru.vik.spindel.core.devices.api.Device

class DevicesLocalDataSourceFake @Inject constructor() : DevicesLocalDataSource {
    private var deviceKey: Long = 0
    private val deviceList: List<Device> = listOf(
        Device(++deviceKey, "Первый"),
    )
    private val devicesState = MutableStateFlow<List<Device>>(deviceList)
    private val mutex = Mutex()

    override fun observeDevices(): Flow<List<Device>> =
        devicesState
            .asStateFlow()
            .onStart {
                simulateDbDelay()
            }

    override suspend fun getDevice(deviceId: Long): Device? =
        devicesState.value.find { it.id == deviceId }

    override suspend fun addDevice(device: Device) {
        mutex.withLock {
            upsertById(device)
        }
    }

    override suspend fun addDevices(list: List<Device>) {
        mutex.withLock {
            list.forEach(::upsertById)
        }
    }

    private fun upsertById(device: Device) {
        devicesState.update { currentList ->
            val index = currentList.indexOfFirst { it.id == device.id }
            if (index >= 0) {
                currentList.toMutableList().also { it[index] = device }
            } else {
                currentList + device
            }
        }
    }

    override suspend fun updateDevice(device: Device) {
        mutex.withLock {
            devicesState.update { currentList ->
                currentList.map {
                    if (it.id == device.id) device else it
                }
            }
        }
    }

    override suspend fun deleteDevice(deviceId: Long) {
        mutex.withLock {
            devicesState.update { currentList ->
                currentList.filterNot { it.id == deviceId }
            }
        }
    }
}