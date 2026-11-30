package ru.vik.spindel.core.devices.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.api.DeviceLocalDataSource
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.core.network.api.NetworkRepository

class DeviceRepositoryImpl @Inject constructor(
    private val dataSource: DeviceLocalDataSource,
    private val network: NetworkRepository
) : DeviceRepository {
    override fun observeDevices(): Flow<List<Device>> = dataSource.observeDevices()

    override suspend fun refreshDevices(): Result<Unit> {
        return network.getDeviceList().mapCatching { list ->
            dataSource.addDevices(list)
        }
    }
}