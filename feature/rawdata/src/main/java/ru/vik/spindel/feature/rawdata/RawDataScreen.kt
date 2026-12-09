package ru.vik.spindel.feature.rawdata

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.PreviewContainer
import ru.vik.spindel.core.designsystem.ScreenPreviews
import ru.vik.spindel.core.designsystem.component.ScrollToTopButton
import ru.vik.spindel.core.designsystem.component.datatable.DataTable
import ru.vik.spindel.core.designsystem.component.datatable.DataTableColumn
import ru.vik.spindel.core.designsystem.component.datatable.DataTableDefaults
import ru.vik.spindel.core.designsystem.component.datatable.DataTableState
import ru.vik.spindel.core.designsystem.component.datatable.rememberDataTableState

/** Количество строк таблицы для прокрутки, чтобы появилась кнопка "Наверх". **/
internal const val SCROLL_TO_TOP_THRESHOLD = 10

/** При режиме снятия выделения по диапазону, для выделения используем цвет [DataTableColors.selectedRowBackground] с заданной альфой. **/
internal const val RANGE_SELECTION_ALPHA = 0.5f

@Composable
fun RawDataRoute(viewModel: RawDataViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RawDataScreen(state, viewModel::handleIntent)
}

@Composable
fun RawDataScreen(
    state: RawDataState,
    onIntent: (intent: RawDataIntent) -> Unit,
) {
    val tableState = rememberDataTableState()
    val columns = rememberMetricsColumns()
    var showBrewPicker by rememberSaveable { mutableStateOf(false) }

    // Режим выделения строк по диапазону
    val inRangeMode = state.rangeSelection.inRangeMode
    val selectRange = state.rangeSelection.range

    val onRowClick: (MetricUi) -> Unit = { metric ->
        val intent = if (inRangeMode) {
            // Режим выделения по диапазону
            val index = state.metrics.list.indexOf(metric)
            if (index >= 0)
                RawDataIntent.UpdateRangeLast(index)
            else
                null
        } else {
            // Обычный режим
            RawDataIntent.ChangeRowSelected(metric.id)
        }
        if (intent != null)
            onIntent(intent)
    }

    val onRowLongClick: (MetricUi) -> Unit = { metric ->
        val index = state.metrics.list.indexOf(metric)
        if (index >= 0) {
            val anchorSelected = metric.id in state.metrics.selected
            onIntent(RawDataIntent.EnterRangeSelectionMode(index, anchorSelected))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    BrewSelectorTitle(
                        title = state.brewSelector.title.asString(),
                        subtitle = state.brewSelector.subtitle,
                        isPlaceholder = state.brewSelector.isPlaceholder,
                        expanded = showBrewPicker,
                        onClick = { showBrewPicker = true },
                    )
                },
                windowInsets = WindowInsets(), // Убираем верхний отступ
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top), // Убираем нижний отступ
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding)
        ) {
            Box(Modifier.weight(1f)) {
                // Определим цвет выделения по диапазону, если мы отменяем выделение, то за основу возьмем полупрозрачный selectedRowBackground.
                var colors = DataTableDefaults.colors()
                if (state.rangeSelection is RangeSelectionState.Active && state.rangeSelection.anchorSelected) {
                    colors = colors.copy(rangeSelectedRowBackground = colors.selectedRowBackground.copy(alpha = RANGE_SELECTION_ALPHA))
                }

                DataTable(
                    modifier = Modifier.fillMaxSize(),
                    items = state.metrics.list,
                    itemKey = { metric -> metric.id },
                    selectedKeys = state.metrics.selected,
                    selectRange = selectRange,
                    columns = columns,
                    fixedColumnCount = 1,
                    onRowClick = { metric -> onRowClick(metric) },
                    onRowLongClick = { metric -> onRowLongClick(metric) },
                    placeHolder = { TablePlaceHolder(state = state, onClick = { showBrewPicker = true }) },
                    tableState = tableState,
                    colors = colors
                )
                BottomBar(
                    state = state,
                    tableState = tableState,
                    onIntent = onIntent,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showBrewPicker) {
        BrewPickerSheet(
            brews = state.brewPicker.brews,
            selection = state.brewPicker.selection,
            unassignedCount = state.brewPicker.unassignedCount,
            onSelect = { onIntent(RawDataIntent.SelectBrew(it)) },
            onDismiss = { showBrewPicker = false },
        )
    }
}

/**
 * Плейс-холдер таблицы.
 * В зависимости от UI-состояния меняет содержимое:
 *  - действие "загрузить данные";
 *  - плашка "загрузка данных";
 *  - плашка "нет данных".
 */
@Composable
private fun TablePlaceHolder(state: RawDataState, onClick: () -> Unit) {
    val isNotSelected = (state.brewPicker.selection is BrewSelection.NotSelected)
    val strId = if (isNotSelected) {
        R.string.rawdata_table_initial
    } else if (state.metrics.isLoading) R.string.rawdata_table_loading else R.string.rawdata_table_empty
    val onClick: (() -> Unit)? = if (isNotSelected) onClick else null
    TablePlaceHolder(strId = strId, onClick = onClick)
}

/** Плейс-холдер таблицы. **/
@Composable
private fun TablePlaceHolder(@StringRes strId: Int, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (onClick == null) Modifier
                else
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.rawdata_selector_action),
                        onClick = onClick
                    )
            ),
    ) {
        Text(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentHeight(Alignment.CenterVertically),
            text = stringResource(strId),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Нижняя панель экрана:
 *  - информация по выделенным строкам таблицы;
 *  - кнопка "наверх".
 */
@Composable
private fun BottomBar(
    state: RawDataState,
    tableState: DataTableState,
    onIntent: (intent: RawDataIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { tableState.firstVisibleRowIndex > SCROLL_TO_TOP_THRESHOLD }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .height(LocalMinimumInteractiveComponentSize.current)
            .padding(horizontal = 16.dp),
    ) {
        if (state.rangeSelection.inRangeMode) {
            FloatingRangedSelectionInfo(
                text = stringResource(R.string.rawdata_range_select_info, state.rangeSelection.count),
                onConfirm = {
                    onIntent(RawDataIntent.ExitRangeMode(cancel = false))
                },
                onCancel = {
                    onIntent(RawDataIntent.ExitRangeMode(cancel = true))
                },
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            FloatingSelectionInfo(
                visible = state.metrics.selected.isNotEmpty(),
                text = stringResource(R.string.rawdata_selection_info, state.metrics.selected.size),
                onClick = {
                    // Перемещение между выделенными строками
                    scope.launch {
                        tableState.animateScrollToNextMatchingRow(state.metrics.list) { metric ->
                            metric.id in state.metrics.selected
                        }
                    }
                },
                modifier = Modifier.align(Alignment.Center),
            )
        }
        ScrollToTopButton(
            visible = showScrollToTop,
            onClick = { scope.launch { tableState.animateScrollToTop() } },
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** Плашка с информацией о выделении строк таблицы по диапазону. **/
@Composable
private fun FloatingRangedSelectionInfo(
    text: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = 36.dp
    val iconSize = 18.dp

    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(6.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onCancel,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.size(buttonSize),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.rawdata_range_select_cancel_action),
                        modifier = Modifier.size(iconSize)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Button(
                    onClick = onConfirm,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(buttonSize),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.rawdata_range_select_confirm_action),
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.rawdata_range_select_confirm_title),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/** Плашка с информацией о выделенных строках таблицы. **/
@Composable
private fun FloatingSelectionInfo(
    visible: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Card {
            Text(
                text = text,
                modifier = Modifier
                    .height(40.dp)
                    .padding(horizontal = 16.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .clickable(onClick = onClick)
            )
        }
    }
}

/** Создает описание столбцов таблицы. **/
@Composable
private fun rememberMetricsColumns(): List<DataTableColumn<MetricUi>> {
    return remember {
        listOf(
            DataTableColumn(title = R.string.rawdata_column_id, width = DataTableColumn.Width.Fixed(64.dp)) { metric -> metric.id.toString() },
            DataTableColumn(title = R.string.rawdata_column_date, width = DataTableColumn.Width.Flexed(100.dp)) { metric -> metric.dateText },
            DataTableColumn(title = R.string.rawdata_column_gravity, width = DataTableColumn.Width.Fixed(64.dp), textAlign = TextAlign.End) { metric -> metric.gravityText },
            DataTableColumn(title = R.string.rawdata_column_temperature, width = DataTableColumn.Width.Fixed(64.dp), textAlign = TextAlign.End) { metric -> metric.temperatureText },
            DataTableColumn(title = R.string.rawdata_column_debug_text, width = DataTableColumn.Width.Flexed(200.dp)) { it.debugText },
        )
    }
}

@ScreenPreviews
@Composable
private fun RawDataContentPreview() {
    PreviewContainer {
        RawDataScreen(
            state = RawDataState(
                metrics = MetricsState(list = RawPreviewData.metricList),
            ),
            onIntent = { }
        )
    }
}

/** Отладочный текст для проверки горизонтального скролла таблицы. **/
private val MetricUi.debugText: String
    get() = if (id % 2L == 0L) "Some very long long text" else "Text"
