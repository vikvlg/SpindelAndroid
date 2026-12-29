package ru.vik.spindel.feature.devices.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceException
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.feature.devices.DevicesRoutes
import ru.vik.spindel.feature.devices.R
import ru.vik.spindel.feature.devices.toDeviceUi

@HiltViewModel
class DeviceEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val deviceRepository: DeviceRepository
) : ViewModel() {
    private val route: DevicesRoutes.Edit = savedStateHandle.toRoute<DevicesRoutes.Edit>()
    private val deviceId = route.deviceId

    private val _uiState = MutableStateFlow(DeviceEditState())
    /** Единое UI-состояние экрана редактирования устройства. **/
    val uiState: StateFlow<DeviceEditState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<DeviceEditEffect>()
    /** События экрана редактирования устройства. **/
    val effect = _effect.asSharedFlow()

    init {
        handleIntent(DeviceEditIntent.LoadDevice)
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: DeviceEditIntent) {
        when (intent) {
            is DeviceEditIntent.LoadDevice -> loadDevice()
            is DeviceEditIntent.NameChanged -> onNameChanged(intent.name)
            is DeviceEditIntent.SaveDevice -> saveDevice()
        }
    }

    /** Загружает данные устройства. **/
    private fun loadDevice() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val result = deviceRepository.getDevice(deviceId)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    device = result.getOrNull()?.toDeviceUi(),
                    nameDraft = result.getOrNull()?.name.orEmpty()
                )
            }

            result.onFailure { error ->
                _effect.emit(DeviceEditEffect.ShowError(error.toUiText()))
            }
        }
    }

    /** Обрабатывает изменение имени устройства. **/
    private fun onNameChanged(name: String) {
        _uiState.update { it.copy(nameDraft = name) }
    }

    /** Сохраняет изменения устройства. **/
    private fun saveDevice() {
        val state = _uiState.value
        val deviceUi = state.device ?: return
        val newName = state.nameDraft.trim()
        if (newName.isEmpty() || newName == deviceUi.name) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            // brewId пока не изменяем
            val device = Device(
                id = deviceUi.id,
                name = newName,
                brewId = deviceUi.brewId
            )
            val result = deviceRepository.updateDevice(device)

            _uiState.update { it.copy(isSaving = false) }

            result
                .onSuccess { updated -> _uiState.update { s -> s.copy(device = updated.toDeviceUi()) } }
                .onFailure { error ->
                    _effect.emit(DeviceEditEffect.ShowError(error.toUiText()))
                }
        }
    }
}

/** Преобразует исключение репозитория в текст для пользователя. **/
private fun Throwable.toUiText(): UiText = when (this) {
    is DeviceException.Network -> UiText.StringResource(R.string.devices_error_network)
    is DeviceException.Storage -> UiText.StringResource(R.string.devices_error_storage)
    else -> message?.let { UiText.DynamicString(it) }
        ?: UiText.StringResource(R.string.devices_edit_save_failure)
}