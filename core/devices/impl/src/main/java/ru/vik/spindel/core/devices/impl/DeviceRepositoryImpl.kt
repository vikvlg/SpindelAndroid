package ru.vik.spindel.core.devices.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.api.DevicesLocalDataSource
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource

class DeviceRepositoryImpl @Inject constructor(
    private val devicesLocalDs: DevicesLocalDataSource,
    private val devicesRemoteDs: DevicesRemoteDataSource
) : DeviceRepository {
    override fun observeDevices(): Flow<List<Device>> = devicesLocalDs.observeDevices()

    override suspend fun refreshDevices(): Result<Unit> {
        return devicesRemoteDs.getDeviceList().mapCatching { list ->
            devicesLocalDs.addDevices(list)
        }
    }
}