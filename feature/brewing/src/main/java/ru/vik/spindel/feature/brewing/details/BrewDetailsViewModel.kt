package ru.vik.spindel.feature.brewing.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vik.spindel.core.brews.api.BrewRepository
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.feature.brewing.BrewingRoutes
import ru.vik.spindel.feature.brewing.R
import ru.vik.spindel.feature.brewing.toBrewDetailsData
import ru.vik.spindel.feature.brewing.toBrewUi

@HiltViewModel
class BrewDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val brewRepository: BrewRepository
) : ViewModel() {
    private val route: BrewingRoutes.Details = savedStateHandle.toRoute<BrewingRoutes.Details>()
    val brewId = route.brewId
    private val _uiState = MutableStateFlow(BrewDetailsState())
    val uiState: StateFlow<BrewDetailsState> = _uiState.asStateFlow()
    private val _effect = MutableSharedFlow<BrewDetailsEffect>()
    val effect = _effect.asSharedFlow()

    init {
        handleIntent(BrewDetailsIntent.LoadDetails)
    }

    fun handleIntent(intent: BrewDetailsIntent) {
        when (intent) {
            is BrewDetailsIntent.LoadDetails -> loadBrew()
        }
    }

    private fun loadBrew() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val jobBrew = this.async {
                brewRepository.getBrew(brewId)
            }
            val jobStats = this.async {
                brewRepository.getBrewStats(brewId)
            }
            val resultBrew = jobBrew.await()
            val resultStats = jobStats.await()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    brew = resultBrew.getOrDefault(null)?.toBrewUi(),
                    details = resultStats.getOrDefault(null)?.toBrewDetailsData(),
                )
            }

            if (resultBrew.isFailure || resultStats.isFailure)
                _effect.emit(BrewDetailsEffect.ShowError(UiText.StringResource(R.string.brewing_details_load_failure)))
        }
    }
}
