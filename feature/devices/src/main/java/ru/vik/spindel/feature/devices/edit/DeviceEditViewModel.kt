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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.devices.api.Device
import ru.vik.spindel.core.devices.api.DeviceException
import ru.vik.spindel.core.devices.api.DeviceRepository
import ru.vik.spindel.feature.devices.DevicesRoutes
import ru.vik.spindel.feature.devices.R
import ru.vik.spindel.feature.devices.brew.BrewSelection
import ru.vik.spindel.feature.devices.toBrewUi
import ru.vik.spindel.feature.devices.toDeviceUi

@HiltViewModel
class DeviceEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val deviceRepository: DeviceRepository,
    private val brewRepository: BrewRepository,
) : ViewModel() {
    private val route: DevicesRoutes.Edit = savedStateHandle.toRoute<DevicesRoutes.Edit>()
    private val deviceId = route.deviceId

    private val _uiState = MutableStateFlow(DeviceEditState())
    /** Единое UI-состояние экрана редактирования устройства. **/
    val uiState: StateFlow<DeviceEditState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<DeviceEditEffect>()
    /** События экрана редактирования устройства. **/
    val effect = _effect.asSharedFlow()

    /** Текущий выбор варки устройства; `null` — без привязки. **/
    private var selectedBrewId: Long? = null

    init {
        handleIntent(DeviceEditIntent.LoadDevice)
        observeBrewList()
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: DeviceEditIntent) {
        when (intent) {
            is DeviceEditIntent.LoadDevice -> loadDevice()
            is DeviceEditIntent.NameChanged -> onNameChanged(intent.name)
            is DeviceEditIntent.BrewSelected -> onBrewSelected(intent.selection)
            is DeviceEditIntent.SaveDevice -> saveDevice()
        }
    }

    /** Загружает данные устройства. **/
    private fun loadDevice() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val result = deviceRepository.getDevice(deviceId)

            result.getOrNull()?.let { device ->
                selectedBrewId = device.brewId
                _uiState.update {
                    it.copy(
                        device = device.toDeviceUi(),
                        nameDraft = device.name,
                    )
                }
                refreshBrewSelection()
            }

            _uiState.update { it.copy(isLoading = false) }

            result.onFailure { error ->
                _effect.emit(DeviceEditEffect.ShowError(error.toUiText()))
            }
        }
    }

    /** Обрабатывает изменение имени устройства. **/
    private fun onNameChanged(name: String) {
        _uiState.update { it.copy(nameDraft = name) }
    }

    /** Обрабатывает выбор варки устройства. **/
    private fun onBrewSelected(selection: BrewSelection) {
        selectedBrewId = selection.brewId
        refreshBrewSelection()
    }

    /** Сохраняет изменения устройства. **/
    private fun saveDevice() {
        val state = _uiState.value
        val deviceUi = state.device ?: return
        val newName = state.nameDraft.trim()
        val newBrewId = selectedBrewId
        val isNameChanged = newName.isNotEmpty() && newName != deviceUi.name
        if (!isNameChanged && newBrewId == deviceUi.brewId) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            val device = Device(
                id = deviceUi.id,
                name = if (isNameChanged) newName else deviceUi.name,
                brewId = newBrewId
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

    /** Отслеживает список варок для селектора. **/
    private fun observeBrewList() {
        viewModelScope.launch {
            brewRepository.observeBrews()
                .catch { error ->
                    // Ошибка источника данных: оставляем текущее состояние, не роняя экран.
                    _effect.emit(DeviceEditEffect.ShowError(error.toUiText()))
                }
                .collect { brews ->
                    // Свежие варки сверху
                    val brewUiList = brews.sortedByDescending { it.date }.toBrewUi()
                    _uiState.update { it.copy(brews = brewUiList) }
                    refreshBrewSelection()
                }
        }
    }

    /** Пересчитывает выбор варки по текущему [selectedBrewId] и списку варок. **/
    private fun refreshBrewSelection() {
        val id = selectedBrewId
        val selection = when {
            id == null -> BrewSelection.Unassigned
            else -> {
                val brew = _uiState.value.brews.firstOrNull { it.id == id }
                if (brew != null) BrewSelection.Brew(brew.id, brew.name)
                // Варка ещё не загружена — оставляем выбор с известным id
                else BrewSelection.Brew(id, "")
            }
        }
        _uiState.update { it.copy(brewSelection = selection) }
    }
}

/** Преобразует исключение репозитория в текст для пользователя. **/
private fun Throwable.toUiText(): UiText = when (this) {
    is DeviceException.Network -> UiText.StringResource(R.string.devices_error_network)
    is DeviceException.Storage -> UiText.StringResource(R.string.devices_error_storage)
    else -> message?.let { UiText.DynamicString(it) }
        ?: UiText.StringResource(R.string.devices_edit_save_failure)
}