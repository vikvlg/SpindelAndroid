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

    override suspend fun addDevice(device: Device) {
        mutex.withLock {
            if (devicesState.value.none { it.name == device.name })
                devicesState.update { it + device.copy(id = ++deviceKey) }
        }
    }

    override suspend fun addDevices(list: List<Device>) {
        mutex.withLock {
            val currentList = devicesState.value
            val updatedList = list
                // Простенький фильтр дублей по имени
                .filter { device ->
                    currentList.none { it.name == device.name }
                }.map { device ->
                    device.copy(id = ++deviceKey)
                }

            devicesState.update { currentList ->
                currentList + updatedList
            }
        }
    }
}