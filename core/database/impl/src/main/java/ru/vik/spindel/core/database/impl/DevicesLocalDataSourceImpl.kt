package ru.vik.spindel.core.database.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.vik.spindel.core.database.api.DevicesLocalDataSource
import ru.vik.spindel.core.database.impl.model.DeviceDto
import ru.vik.spindel.core.devices.api.Device

class DevicesLocalDataSourceImpl @Inject internal constructor(
    private val deviceDao: DeviceDao,
) : DevicesLocalDataSource {
    override fun observeDevices(): Flow<List<Device>> {
        return deviceDao.observeAll().map(List<DeviceDto>::toDeviceDomain)
    }

    override suspend fun getDevice(deviceId: Long): Device? {
        return deviceDao.findById(deviceId)?.toDeviceDomain()
    }

    override suspend fun addDevice(device: Device) {
        deviceDao.insert(device.toDeviceDto())
    }

    override suspend fun addDevices(list: List<Device>) {
        val dtoList = list.map { it.toDeviceDto() }
        deviceDao.upsertAll(dtoList)
    }

    override suspend fun updateDevice(device: Device) {
        deviceDao.update(device.toDeviceDto())
    }

    override suspend fun deleteDevice(deviceId: Long) {
        deviceDao.deleteById(deviceId)
    }
}