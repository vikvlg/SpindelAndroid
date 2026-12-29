package ru.vik.spindel.feature.devices.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.feature.devices.R
import ru.vik.spindel.feature.devices.toDeviceUi
import ru.vik.spindel.feature.devices.toUiText

@HiltViewModel
class DeviceListViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository
) : ViewModel() {

    /** Флаг-событие первой загрузки данных. **/
    private val _isFirstLoading = MutableStateFlow(true)

    /** Флаг-событие начала загрузки данных. **/
    private val _isLoading = MutableStateFlow(true)

    /** Единое UI-состояние экрана списка устройств. **/
    val uiState: StateFlow<DeviceListState> = deviceRepository.observeDevices()
        .combine(_isLoading) { dbItems, loading ->
            DeviceListState(_isFirstLoading.value, loading, dbItems.toDeviceUi())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DeviceListState()
        )

    private val _effect = MutableSharedFlow<DeviceListEffect>()
    /** События списка устройств. **/
    val effect = _effect.asSharedFlow()

    init {
        // Первичная загрузка данных
        handleIntent(DeviceListIntent.RefreshDeviceList)
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: DeviceListIntent) {
        when (intent) {
            is DeviceListIntent.RefreshDeviceList -> loadDeviceList()
            is DeviceListIntent.AddDevice -> addDevice(intent.name)
            is DeviceListIntent.DeleteDevice -> deleteDevice(intent.deviceId)
        }
    }

    /** Обновляет список устройств. **/
    private fun loadDeviceList() {
        viewModelScope.launch {
            _isLoading.value = true

            deviceRepository.refreshDevices()
                .also { _isLoading.value = false }
                // Уберем флаг isFirstLoading при успешной загрузке данных
                .onSuccess { _isFirstLoading.value = false }
                .onFailure { error ->
                    _effect.emit(DeviceListEffect.ShowError(error.toUiText()))
                }
        }
    }

    /** Добавляет новое устройство. **/
    private fun addDevice(name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        viewModelScope.launch {
            _isLoading.value = true

            deviceRepository.createDevice(trimmedName)
                .also { _isLoading.value = false }
                .onFailure { error ->
                    _effect.emit(DeviceListEffect.ShowError(error.toUiText()))
                }
        }
    }

    /** Удаляет устройство. **/
    private fun deleteDevice(deviceId: Long) {
        viewModelScope.launch {
            _isLoading.value = true

            deviceRepository.deleteDevice(deviceId)
                .also { _isLoading.value = false }
                .onFailure { error ->
                    _effect.emit(DeviceListEffect.ShowError(error.toUiText()))
                }
        }
    }
}

/** Преобразует ошибку списка устройств в текст для пользователя. **/
private fun Throwable.toUiText(): UiText = toUiText(R.string.devices_list_load_failure)