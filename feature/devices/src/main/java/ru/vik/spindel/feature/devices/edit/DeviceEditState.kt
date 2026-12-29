package ru.vik.spindel.feature.devices.edit

import ru.vik.spindel.feature.devices.model.DeviceUi

/** Единое UI-состояние экрана редактирования устройства. **/
data class DeviceEditState(
    /** Флаг загрузки данных устройства. **/
    val isLoading: Boolean = false,
    /** Флаг сохранения изменений. **/
    val isSaving: Boolean = false,
    /** Редактируемое устройство; `null` — устройство не найдено. **/
    val device: DeviceUi? = null,
    /** Черновик имени устройства. **/
    val nameDraft: String = "",
)