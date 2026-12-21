package ru.vik.spindel.feature.brewing.list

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
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.feature.brewing.R
import ru.vik.spindel.feature.brewing.toBrewUi

@HiltViewModel
class BrewListViewModel @Inject constructor(
    private val repository: BrewRepository
) : ViewModel() {

    /** Флаг-событие первой загрузки данных. **/
    private val _isFirstLoading = MutableStateFlow(true)

    /** Флаг-событие начала загрузки данных. **/
    private val _isLoading = MutableStateFlow(true)

    /** Единое UI-состояние экрана списка варок. **/
    val uiState: StateFlow<BrewListState> = repository.observeBrews()
        .combine(_isLoading) { dbItems, loading ->
            BrewListState(_isFirstLoading.value, loading, dbItems.toBrewUi())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BrewListState()
        )

    private val _effect = MutableSharedFlow<BrewListEffect>()
    /** События списка варок. **/
    val effect = _effect.asSharedFlow()

    init {
        // Первичная загрузка данных
        handleIntent(BrewListIntent.RefreshBrewList)
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: BrewListIntent) {
        when (intent) {
            is BrewListIntent.RefreshBrewList -> loadBrewList()
        }
    }

    /** Подгружает список варок. **/
    private fun loadBrewList() {
        viewModelScope.launch {
            _isLoading.value = true

            repository.refreshBrews()
                .also { _isLoading.value = false }
                // Уберем флаг isFirstLoading при успешной загрузке данных
                .onSuccess { _isFirstLoading.value = false }
                .onFailure { error ->
                    val errorText = error.message
                    val message = if (errorText == null)
                        UiText.StringResource(R.string.brewing_list_load_failure)
                    else
                        UiText.DynamicString(errorText)
                    _effect.emit(BrewListEffect.ShowError(message))
                }
        }
    }
}