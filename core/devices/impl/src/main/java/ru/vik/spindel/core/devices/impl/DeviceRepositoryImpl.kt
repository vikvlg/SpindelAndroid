package ru.vik.spindel.core.devices.impl

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.api.DevicesLocalDataSource
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceException
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.network.api.DevicesRemoteDataSource

class DeviceRepositoryImpl @Inject constructor(
    private val devicesLocalDs: DevicesLocalDataSource,
    private val devicesRemoteDs: DevicesRemoteDataSource,
) : DeviceRepository {
    override fun observeDevices(): Flow<List<Device>> = devicesLocalDs.observeDevices()

    override suspend fun getDevice(deviceId: Long): Result<Device> = suspendRunCatching {
        devicesLocalDs.getDevice(deviceId)
            ?: throw DeviceException.NotFound(deviceId)
    }

    override suspend fun createDevice(name: String, brewId: Long?): Result<Device> = suspendRunCatching {
        val device = devicesRemoteDs.createDevice(name, brewId)
            .getOrElse { throw DeviceException.Network(it) }
        addDevice(device)
        device
    }

    override suspend fun updateDevice(device: Device): Result<Device> = suspendRunCatching {
        val updatedDevice = devicesRemoteDs.updateDevice(device)
            .getOrElse { throw DeviceException.Network(it) }
        saveDevice(updatedDevice)
        updatedDevice
    }

    override suspend fun deleteDevice(deviceId: Long): Result<Unit> = suspendRunCatching {
        devicesRemoteDs.deleteDevice(deviceId)
            .getOrElse { throw DeviceException.Network(it) }
        devicesLocalDs.deleteDevice(deviceId)
    }

    override suspend fun refreshDevices(): Result<Unit> = suspendRunCatching {
        val devices = devicesRemoteDs.getDeviceList().getOrElse { throw DeviceException.Network(it) }
        saveDevices(devices)
    }

    private suspend fun addDevice(device: Device) = suspendRunCatching {
        devicesLocalDs.addDevice(device)
    }.onFailure { e ->
        throw DeviceException.Storage(e)
    }

    private suspend fun saveDevice(device: Device) = suspendRunCatching {
        devicesLocalDs.updateDevice(device)
    }.onFailure { e ->
        throw DeviceException.Storage(e)
    }

    private suspend fun saveDevices(devices: List<Device>) = suspendRunCatching {
        devicesLocalDs.addDevices(devices)
    }.onFailure { e ->
        throw DeviceException.Storage(e)
    }
}