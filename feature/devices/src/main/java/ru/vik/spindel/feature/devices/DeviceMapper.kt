package ru.vik.spindel.feature.devices

import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.feature.devices.model.DeviceUi

internal fun Device.toDeviceUi(): DeviceUi {
    return DeviceUi(id, name, brewId)
}

internal fun List<Device>.toDeviceUi(): List<DeviceUi> = map(Device::toDeviceUi)