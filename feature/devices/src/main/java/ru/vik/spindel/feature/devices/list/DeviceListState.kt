package ru.vik.spindel.feature.devices.list

import ru.vik.spindel.feature.devices.model.DeviceUi

/** Единое UI-состояние экрана со списком устройств. **/
data class DeviceListState(
    /** Флаг первой загрузки данных. **/
    val isFirstLoading: Boolean = true,
    /** Флаг подгрузки данных. **/
    val isLoading: Boolean = false,
    /** Список устройств. **/
    val deviceList: List<DeviceUi> = emptyList(),
)