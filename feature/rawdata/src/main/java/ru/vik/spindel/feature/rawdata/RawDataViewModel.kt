package ru.vik.spindel.feature.rawdata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.UiText
import ru.vik.spindel.core.kotlin.suspendRunCatching
import ru.vik.spindel.core.metrics.api.Metric
import ru.vik.spindel.core.metrics.api.MetricsRepository

@HiltViewModel
class RawDataViewModel @Inject constructor(
    private val metricsRepository: MetricsRepository,
    private val brewListUseCase: BrewListUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RawDataState())
    val uiState = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<RawDataEffect>()

    /** Одноразовые побочные эффекты экрана (например, показ ошибки). **/
    val effect = _effect.asSharedFlow()

    init {
        observeBrewList()
        observeMetricsByBrewSelection()
    }

    /** Обработчик действий пользователя. **/
    fun handleIntent(intent: RawDataIntent) {
        when (intent) {
            is RawDataIntent.RowClick -> onRowClick(intent.metric)
            is RawDataIntent.SelectBrew -> onSelectBrew(intent.selection)
            is RawDataIntent.RowLongClick -> onEnterRangeSelectionMode(intent.metric)
            is RawDataIntent.ExitRangeMode -> onExitRangeMode(intent.cancel)
            is RawDataIntent.BatchAction -> onBatchAction(intent.action)
            is RawDataIntent.BatchChangeBrew -> onBatchChangeBrew(intent.selection)
        }
    }

    /** Выбор варки для отображения метрик. **/
    private fun onSelectBrew(selection: BrewSelection) {
        val brewSelector = selection.toSelectorState()
        _uiState.update { value ->
            value.copy(
                brewPicker = value.brewPicker.copy(selection = selection),
                brewSelector = brewSelector
            )
        }
        when (selection) {
            is BrewSelection.NotSelected -> clearBrewMetricsForNonSelectedBrew()
            is BrewSelection.Unassigned -> loadBrewMetrics(brew = null)
            is BrewSelection.Brew -> loadBrewMetrics(selection.brew)
        }
    }

    /** Обработка клика по строке. **/
    private fun onRowClick(metric: MetricUi) {
        val inRangeMode = _uiState.value.rangeSelection.inRangeMode
        if (inRangeMode) {
            // Режим выделения по диапазону
            val index = metricIndexOf(metric)
            if (index >= 0)
                onUpdateRangeLast(index)
        } else {
            // Обычный режим
            onRowChangeSelected(metric.id)
        }
    }

    /** Изменение выделения элемента таблицы (построчное переключение). **/
    private fun onRowChangeSelected(id: Long) {
        if (!isExistMetric(id))
            return
        _uiState.update { it.toggledRowSelection(id) }
    }

    /** Переход в режим выделения строк по диапазону. */
    private fun onEnterRangeSelectionMode(metric: MetricUi) {
        val index = metricIndexOf(metric)
        if (index < 0)
            return

        val expandSelection = metric.id !in _uiState.value.metrics.selected
        _uiState.update { state ->
            state.copy(
                rangeSelection = RangeSelectionState.Active(
                    anchorIndex = index,
                    expandSelection = expandSelection,
                )
            )
        }
    }

    /** Расширение диапазона последней выбранной строкой (пока режим активен). */
    private fun onUpdateRangeLast(index: Int) {
        _uiState.update { state ->
            val current = state.rangeSelection
            if (current !is RangeSelectionState.Active) return@update state
            state.copy(
                rangeSelection = current.copy(lastIndex = index)
            )
        }
    }

    /** Выход из режима выделения по диапазону. */
    private fun onExitRangeMode(cancel: Boolean) {
        _uiState.update { state ->
            val current = state.rangeSelection
            if (current !is RangeSelectionState.Active) return@update state
            if (cancel) {
                // Отмена: просто сбрасываем диапазон и выходим из режима.
                state.copy(rangeSelection = RangeSelectionState.NotActive)
            } else {
                // Подтверждение: применяем диапазон к selectedKeys.
                // Диапазон задан индексами строк (Int), а selected хранит Long-идентификаторы.
                // Сопоставляем индекс строки с её id через текущий список метрик.
                val rangeIds = current.selectRange.mapNotNull { index ->
                    state.metrics.list.getOrNull(index)?.id
                }.toSet()
                val newSelected = if (current.expandSelection) {
                    // Строка-якорь не была выделена: добавляем выделение диапазона.
                    state.metrics.selected + rangeIds
                } else {
                    // Строка-якорь была выделена: убираем выделение диапазона.
                    state.metrics.selected - rangeIds
                }
                state.copy(
                    metrics = state.metrics.copy(selected = newSelected),
                    rangeSelection = RangeSelectionState.NotActive,
                )
            }
        }
    }

    /** Обработка пакетного действия по выделенным метрикам. **/
    private fun onBatchAction(action: BatchActionType) {
        when (action) {
            BatchActionType.Delete -> onBatchDelete()
            BatchActionType.ClearSelection -> onBatchClearSelection()
        }
    }

    /**
     * Смена варки для выделенных метрик.
     *
     * @param selection Выбор варки: [BrewSelection.Brew] — привязать к варке,
     * [BrewSelection.Unassigned] — отвязать от варки (null).
     */
    private fun onBatchChangeBrew(selection: BrewSelection) {
        val ids = _uiState.value.metrics.selected.toList()
        if (ids.isEmpty())
            return
        val brewId = when (selection) {
            is BrewSelection.NotSelected -> return
            is BrewSelection.Unassigned -> null
            is BrewSelection.Brew -> selection.brew.id
        }

        viewModelScope.launch {
            // updateBrewId возвращает Result: при ошибке сообщаем пользователю.
            if (metricsRepository.updateBrewId(ids, brewId).isFailure) {
                _effect.emit(RawDataEffect.ShowError(UiText.StringResource(R.string.rawdata_error_metrics_change_brew)))
                return@launch
            }
            clearSelection()
        }
    }

    /** Удаление выделенных метрик. **/
    private fun onBatchDelete() {
        val ids = _uiState.value.metrics.selected.toList()
        if (ids.isEmpty())
            return

        viewModelScope.launch {
            // removeMetrics возвращает Result: при ошибке сообщаем пользователю.
            if (metricsRepository.removeMetrics(ids).isFailure) {
                _effect.emit(RawDataEffect.ShowError(UiText.StringResource(R.string.rawdata_error_metrics_delete)))
                return@launch
            }
            // Список метрик обновится через observeMetrics; сбрасываем устаревшее выделение.
            clearSelection()
        }
    }

    /** Обработчик очистки выделения. **/
    private fun onBatchClearSelection() {
        clearSelection()
    }

    /** Очистка выделения. **/
    private fun clearSelection() {
        _uiState.update { it.clearedSelection() }
    }

    /** Очистка списка метрик, когда варка не выбрана. **/
    private fun clearBrewMetricsForNonSelectedBrew() {
        _uiState.update { it.clearMetrics() }
    }

    /**
     * Загрузка списка метрик варки.
     *
     * @param brew Выбранная варка.
     * При brew = null будут подгружены метрики без привязки к какой-либо варке.
     */
    private fun loadBrewMetrics(brew: BrewUi?) {
        viewModelScope.launch {
            _uiState.update { it.initMetricsLoading() }
            // refreshMetrics может вернуть Result.failure либо бросить исключение -
            // в обоих случаях снимаем флаг загрузки, иначе UI останется с вечным спиннером.
            metricsRepository.refreshMetrics(brew?.id).onFailure {
                _uiState.update { it.stopMetricsLoading() }
                _effect.emit(RawDataEffect.ShowError(UiText.StringResource(R.string.rawdata_error_metrics_refresh)))
            }
        }
    }

    /** Отслеживает список варок. **/
    private fun observeBrewList() {
        viewModelScope.launch {
            suspendRunCatching {
                brewListUseCase()
                    .collect { (unassignedCount, brewUiList) ->
                        _uiState.update { value ->
                            value.copy(
                                brewPicker = value.brewPicker.copy(
                                    brews = brewUiList,
                                    unassignedCount = unassignedCount
                                )
                            )
                        }
                    }
            }.onFailure {
                // Ошибка источника данных: оставляем текущее состояние, не роняя экран.
                _effect.emit(RawDataEffect.ShowError(UiText.StringResource(R.string.rawdata_error_brews_load)))
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    /**
     * Отслеживает список метрик для выбранной варки.
     * Подписывается на [текущую выбранную варку][BrewPickerState.selection] в [UI-состоянии][uiState].
     */
    private fun observeMetricsByBrewSelection() {
        // При обновлении варки будем менять подписку на список метрик.
        viewModelScope.launch {
            _uiState
                .map { it.brewPicker.selection }
                .distinctUntilChanged()
                .flatMapLatest { selection ->
                    channelFlow {
                        val brewId = when (selection) {
                            is BrewSelection.NotSelected -> return@channelFlow
                            is BrewSelection.Unassigned -> null
                            is BrewSelection.Brew -> selection.brew.id
                        }

                        suspendRunCatching {
                            metricsRepository.observeMetrics(brewId).collect { list ->
                                send(list)
                            }
                        }.onFailure {
                            // Ошибка источника данных: показываем пустой список,
                            // чтобы не оставить экран с устаревшими или зависшими данными.
                            send(emptyList())
                            _effect.emit(RawDataEffect.ShowError(UiText.StringResource(R.string.rawdata_error_metrics_load)))
                        }
                    }
                }
                .map(List<Metric>::toMetricUi)
                .collect { metricsUi ->
                    _uiState.update { it.finalizeMetricsList(metricsUi) }
                }
        }
    }

    /** Возвращает индекс метрики в [UI-состоянии][_uiState]. **/
    private fun metricIndexOf(metricId: Long) = _uiState.value.metrics.list.indexOfFirst { it.id == metricId }

    /** Возвращает индекс метрики в [UI-состоянии][_uiState]. **/
    private fun metricIndexOf(metric: MetricUi) = metricIndexOf(metric.id)

    /** Проверяет наличие метрики в [UI-состоянии][_uiState]. **/
    private fun isExistMetric(metricId: Long): Boolean = (metricIndexOf(metricId) >= 0)
}

/** Очищает выделение метрик. **/
private fun RawDataState.clearedSelection(): RawDataState = copy(
    metrics = metrics.copy(selected = emptySet())
)

/** Изменяет выделение строки таблицы. **/
private fun RawDataState.toggledRowSelection(id: Long): RawDataState = copy(
    metrics = metrics.copy(
        selected = metrics.selected.toggled(id)
    )
)

/** Изменяет выделение элемента-строки. **/
private fun <T> Set<T>.toggled(element: T): Set<T> =
    if (element in this) this - element else this + element

/** Очищает список метрик варки. **/
private fun RawDataState.clearMetrics(): RawDataState = copy(
    metrics = MetricsState(),
)

/**
 * Инициализирует процесс загрузки списка метрик.
 * Устанавливает флаг загрузки списка метрик.
 */
private fun RawDataState.initMetricsLoading(): RawDataState = copy(
    metrics = MetricsState().copy(isLoading = true),
    rangeSelection = RangeSelectionState.NotActive,
)

/** Устанавливает список метрик, снимает флаг загрузки. **/
private fun RawDataState.finalizeMetricsList(metricsUi: List<MetricUi>): RawDataState = copy(
    metrics = metrics.copy(
        list = metricsUi,
        isLoading = false,
    )
)

/** Снимает флаг загрузки без изменения списка (после сбоя обновления данных). **/
private fun RawDataState.stopMetricsLoading(): RawDataState = copy(
    metrics = metrics.copy(
        isLoading = false,
    )
)
