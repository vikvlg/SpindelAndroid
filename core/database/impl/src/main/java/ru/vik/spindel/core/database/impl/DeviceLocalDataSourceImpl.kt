package ru.vik.spindel.core.database.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.vik.spindel.core.database.api.DeviceLocalDataSource
import ru.vik.spindel.core.database.impl.model.DeviceDto
import ru.vik.spindel.core.devices.api.Device

class DeviceLocalDataSourceImpl @Inject internal constructor(
    private val deviceDao: DeviceDao,
) : DeviceLocalDataSource {
    override fun observeDevices(): Flow<List<Device>> {
        return deviceDao.observeAll().map(List<DeviceDto>::toDeviceDomain)
    }

    override suspend fun addDevice(device: Device) {
        deviceDao.insert(device.toDeviceDto())
    }

    override suspend fun addDevices(list: List<Device>) {
        val dtoList = list.map { it.toDeviceDto() }
        deviceDao.upsertAll(dtoList)
    }
}