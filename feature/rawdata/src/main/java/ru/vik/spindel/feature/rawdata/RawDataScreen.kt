package ru.vik.spindel.feature.rawdata

import android.widget.Toast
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

/** Резервируемая ширина под кнопку "наверх" справа от информационной панели. **/
private val SCROLL_TO_TOP_RESERVED_WIDTH = 40.dp

/** Резервируемый горизонтальный отступ кнопки "наверх". **/
private val SCROLL_TO_TOP_RESERVED_HORIZONTAL_PADDING = 4.dp

/** Ширина зеркальной кнопки внутри плашки выделения. **/
private val SELECTION_BUTTON_WIDTH = SCROLL_TO_TOP_RESERVED_WIDTH

@Composable
fun RawDataRoute(viewModel: RawDataViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Показать ошибку пользователю через Toast.
    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is RawDataEffect.ShowError ->
                    Toast.makeText(context, effect.message.asString(context), Toast.LENGTH_SHORT).show()
            }
        }
    }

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
    var showBatchActionMenu by rememberSaveable { mutableStateOf(false) }
    var showBatchBrewPicker by rememberSaveable { mutableStateOf(false) }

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
                if (state.rangeSelection is RangeSelectionState.Active && !state.rangeSelection.expandSelection) {
                    colors = colors.copy(rangeSelectedRowBackground = colors.selectedRowBackground.copy(alpha = RANGE_SELECTION_ALPHA))
                }

                DataTable(
                    modifier = Modifier.fillMaxSize(),
                    items = state.metrics.list,
                    itemKey = { metric -> metric.id },
                    selectedKeys = state.metrics.selected,
                    selectRange = state.rangeSelection.range,
                    columns = columns,
                    fixedColumnCount = 1,
                    onRowClick = { metric -> onIntent(RawDataIntent.RowClick(metric)) },
                    onRowLongClick = { metric -> onIntent(RawDataIntent.RowLongClick(metric)) },
                    placeHolder = { TablePlaceHolder(state = state, onClick = { showBrewPicker = true }) },
                    tableState = tableState,
                    colors = colors
                )
                BottomBar(
                    state = state,
                    tableState = tableState,
                    onIntent = onIntent,
                    onBatchAction = { showBatchActionMenu = true },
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

    if (showBatchActionMenu) {
        BatchActionSheet(
            onAction = { action -> onIntent(RawDataIntent.BatchAction(action)) },
            onChangeBrew = { showBatchBrewPicker = true },
            onDismiss = { showBatchActionMenu = false },
        )
    }

    if (showBatchBrewPicker) {
        // Смена варки выделенных метрик: пикер переиспользуется с текущим выбором,
        // чтобы текущая варка была подсвечена галочкой.
        BrewPickerSheet(
            brews = state.brewPicker.brews,
            selection = state.brewPicker.selection,
            unassignedCount = state.brewPicker.unassignedCount,
            onSelect = {
                onIntent(RawDataIntent.BatchChangeBrew(it))
                showBatchBrewPicker = false
            },
            onDismiss = { showBatchBrewPicker = false },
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
    TablePlaceHolder(strId = strId, onClick = if (isNotSelected) onClick else null)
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
    onBatchAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { tableState.firstVisibleRowIndex > SCROLL_TO_TOP_THRESHOLD }
    }

    // Перемещение между выделенными строками
    val scrollToSelection: () -> Unit = {
        scope.launch {
            tableState.animateScrollToNextMatchingRow(state.metrics.list) { metric ->
                metric.id in state.metrics.selected
            }
        }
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
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = SCROLL_TO_TOP_RESERVED_HORIZONTAL_PADDING, end = SCROLL_TO_TOP_RESERVED_WIDTH + SCROLL_TO_TOP_RESERVED_HORIZONTAL_PADDING)
                    .fillMaxWidth(),
            )
        } else {
            FloatingSelectionInfo(
                visible = state.metrics.selected.isNotEmpty(),
                text = stringResource(R.string.rawdata_selection_info, state.metrics.selected.size),
                onScrollToSelection = scrollToSelection,
                onBatchAction = onBatchAction,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = SCROLL_TO_TOP_RESERVED_HORIZONTAL_PADDING, end = SCROLL_TO_TOP_RESERVED_WIDTH + SCROLL_TO_TOP_RESERVED_HORIZONTAL_PADDING)
                    .fillMaxWidth(),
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
            modifier = Modifier.padding(end = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(6.dp).fillMaxWidth()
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
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp).weight(1f)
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
    onScrollToSelection: () -> Unit,
    onBatchAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row {
            BatchActionButton(
                onClick = onBatchAction,
            )
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clickable(
                    onClick = onScrollToSelection,
                    onClickLabel = stringResource(R.string.rawdata_scroll_to_selection_action),
                ),
            ) {
                Text(
                    text = text,
                    modifier = Modifier
                        .height(40.dp)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

/** Кнопка пакетной обработки метрик — зеркальное отображение [ScrollToTopButton]. **/
@Composable
private fun BatchActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SmallFloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(SELECTION_BUTTON_WIDTH),
    ) {
        Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.rawdata_batch_action),
        )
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
