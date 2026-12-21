package ru.vik.spindel.feature.brewing.chart

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.metrics.api.MetricsRepository
import ru.vik.spindel.feature.brewing.BrewingRoutes
import ru.vik.spindel.feature.brewing.R

@HiltViewModel
class BrewChartViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: MetricsRepository
) : ViewModel() {
    private val route: BrewingRoutes.Chart = savedStateHandle.toRoute<BrewingRoutes.Chart>()
    val brewId: Long = route.brewId

    private val _effect = MutableSharedFlow<BrewChartEffect>()
    val effect = _effect.asSharedFlow()

    /** UI-состояние экрана графика брожения. **/
    val uiState = repository.observeMetrics(brewId)
        .map { metrics ->
            BrewChartState(false, metrics)
        }
        .onStart {
            emit(BrewChartState(true))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BrewChartState(isLoading = true)
        )

    init {
        viewModelScope.launch {
            repository.refreshMetrics(brewId).onFailure {
                _effect.emit(BrewChartEffect.ShowError(UiText.StringResource(R.string.brewing_chart_load_failure)))
            }
        }
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: BrewChartIntent) {
    }
}