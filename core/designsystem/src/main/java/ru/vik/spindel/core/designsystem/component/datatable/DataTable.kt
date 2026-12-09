package ru.vik.spindel.core.designsystem.component.datatable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ru.vik.spindel.core.designsystem.R
import ru.vik.spindel.core.designsystem.component.datatable.internal.Anchor
import ru.vik.spindel.core.designsystem.component.datatable.internal.DataTableSpec
import ru.vik.spindel.core.designsystem.component.datatable.internal.ResolvedColumn
import ru.vik.spindel.core.designsystem.component.datatable.internal.RowAnchor
import ru.vik.spindel.core.designsystem.component.datatable.internal.RowSelected
import kotlin.math.max

@Composable
fun <T> DataTable(
    modifier: Modifier = Modifier,
    items: List<T>,
    itemKey: (T) -> Any,
    selectedKeys: Set<Any> = emptySet(),
    selectRange: IntRange? = null,
    columns: List<DataTableColumn<T>>,
    fixedColumnCount: Int = 0,
    onRowClick: GestureCallback<T>? = null,
    onRowLongClick: GestureCallback<T>? = null,
    placeHolder: @Composable () -> Unit = { DataTableDefaults.PlaceHolder(color = colors.secondaryContent) },
    tableState: DataTableState = rememberDataTableState(),
    colors: DataTableColors = DataTableDefaults.colors(),
    styling: DataTableStyling = DataTableDefaults.styling(),
    layout: DataTableLayout = DataTableDefaults.layout(),
) {
    // Рассчитаем минимальную ширину всех колонок и вес колонок.
    val (minimumWidth, sumWeight) = remember(columns) {
        columns.fold(0.dp to 0f) { (width, weight), item ->
            (width + item.minWidth()) to (weight + item.weight())
        }
    }

    BoxWithConstraints(modifier = modifier) {
        // Конфигуратор таблицы
        val safeFixedColumnCount = fixedColumnCount.coerceIn(0, columns.size)
        val spec = remember(columns, safeFixedColumnCount, onRowClick, onRowLongClick, tableState, colors, styling, layout, maxWidth) {
            // Рассчитаем свободное место под плавающие столбцы
            val freeWidth = maxWidth - minimumWidth
            val weightRatio = if (sumWeight == 0f || freeWidth <= 0.dp) 0.dp else (freeWidth / sumWeight)
            //Log.d("TEST", "availableWidth: $maxWidth; minimumTableWidth: $minimumWidth; freeWidth: $freeWidth; weightRatio: $weightRatio")

            val resolvedColumns = columns.map { ResolvedColumn(it, it.calcWidth(weightRatio)) }

            DataTableSpec.builder<T>()
                .layout(value = layout)
                .styling(
                    colors = colors,
                    gridLines = styling.gridLines,
                    gridLineThickness = styling.gridLineThickness,
                    headerTextStyle = styling.headerTextStyle,
                    cellTextStyle = styling.cellTextStyle,
                    startAnchor = styling.startAnchor,
                    finishAnchor = styling.finishAnchor,
                )
                .callbacks(
                    onRowClick = onRowClick,
                    onRowLongClick = onRowLongClick,
                )
                .content(
                    pinnedColumns = resolvedColumns.take(safeFixedColumnCount),
                    scrollableColumns = resolvedColumns.drop(safeFixedColumnCount),
                )
                .state(
                    tableState = tableState,
                )
                .build()
                .apply {
                    // Учтем плавающий заголовок для корректной навигации между строк.
                    tableState.headerOffset = if (layout.fixedRowHeader) 0 else 1
                }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(
                    state = tableState.listState,
                    color = colors.scrollbarThumb,
                    topInset = spec.layout.fixedHeaderHeight,
                )
//                .weight(1f)
//                .then(
//                    tableState.listState.scrollIndicatorState?.let {
//                        Modifier.nonInteractiveScrollbar(it, Orientation.Vertical)
//                    } ?: Modifier
//                ),
                .overscroll(spec.tableState.overscroll) // Общий эффект овер-скролла на всю таблицу
                .horizontalScrollShadows(
                    state = tableState.horizontalScrollState,
                    pinnedWidth = spec.content.pinnedWidth, // Тень рисуем по границе зафиксированного столбца.
                    startShadowColor = colors.startShadow,
                    endShadowColor = colors.endShadow,
                )
        ) {
            // Если должен отображаться плейс-холдер, то принудительно показываем фиксированной заголовок,
            // чтобы не заморачиваться с отображением плавающего заголовка и плейс-холдера.
            val showPlaceHolder = items.isEmpty()
            spec.FixedHeader(showPlaceHolder)

            if (showPlaceHolder) {
                placeHolder()
            } else {
                LazyColumn(state = tableState.listState) {
                    flexedHeader(spec)
                    itemsIndexed(items = items, key = { _, item -> itemKey(item) }) { index, item ->

                        val inRange = selectRange != null && selectRange.contains(index)
                        val selected = when {
                            inRange -> RowSelected.Ranged
                            selectedKeys.contains(itemKey(item)) -> RowSelected.Selected
                            else -> RowSelected.NoSelected
                        }
                        val anchor = when (index) {
                            selectRange?.first if index == selectRange.last -> RowAnchor.Booth
                            selectRange?.first -> RowAnchor.First
                            selectRange?.last -> RowAnchor.Last
                            else -> RowAnchor.NoAnchor
                        }

                        spec.Row(
                            row = item,
                            rowSelected = selected,
                            rowAnchor = anchor,
                        )
                    }
                }
            }
        }
    }
}

/** Фиксированный заголовок таблицы. **/
@Composable
private fun <T> DataTableSpec<T>.FixedHeader(force: Boolean) {
    if (force || layout.fixedRowHeader) {
        Header()
    }
}

/** Плавающий заголовок таблицы. **/
private fun <T> LazyListScope.flexedHeader(spec: DataTableSpec<T>) {
    if (!spec.layout.fixedRowHeader) {
        item(key = "table_header", contentType = "header") {
            spec.Header()
        }
    }
}

/** Заголовок таблицы. **/
@Composable
private fun <T> DataTableSpec<T>.Header() {
    Row(
        modifier = Modifier
            .height(layout.headerHeight)
            .background(styling.colors.headerBackground)
            .rowGridLine(styling.gridLines, styling.colors.divider, styling.gridLineThickness)
    ) {
        // Ячейки фиксированных столбцов
        content.pinnedColumns.forEach { column ->
            HeaderCell(column)
        }
        // Ячейки плавающих столбцов
        val rowOverscroll = rememberRowOverscroll()
        Row(modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(state = tableState.horizontalScrollState, overscrollEffect = rowOverscroll) // Переведем овер-скролл строки на всю таблицу.
        ) {
            content.scrollableColumns.forEach { column ->
                HeaderCell(column)
            }
        }
    }
}

/** Ячейка заголовка таблицы. **/
@Composable
private fun <T> DataTableSpec<T>.HeaderCell(
    column: ResolvedColumn<T>,
) {
    Text(
        modifier = Modifier
            .height(layout.headerHeight)
            .width(column.width)
            .padding(layout.cellPadding)
            .wrapContentHeight(layout.headerVerticalAlign),
        text = stringResource(column.column.title),
        textAlign = column.column.titleAlign,
        color = styling.colors.headerContent,
        style = styling.headerTextStyle,
    )
}

/** Строка таблицы. **/
@Composable
private fun <T> DataTableSpec<T>.Row(
    row: T,
    rowSelected: RowSelected,
    rowAnchor: RowAnchor,
) {
    val rowBackground = when (rowSelected) {
        RowSelected.NoSelected -> styling.colors.rowBackground
        RowSelected.Ranged -> styling.colors.rangeSelectedRowBackground
        RowSelected.Selected -> styling.colors.selectedRowBackground
    }

    val clickModifier =
        if (callbacks.onRowClick != null || callbacks.onRowLongClick != null) {
            Modifier.combinedClickable(
                onClickLabel = stringResource(R.string.designsystem_datatable_select_row_action),
                onClick = { callbacks.onRowClick?.invoke(row) },
                onLongClick = callbacks.onRowLongClick?.let { { it(row) } },
            )
        } else {
            Modifier
        }

    Row(modifier = Modifier
        .height(layout.rowHeight)
        .background(rowBackground)
        .semantics(mergeDescendants = true) {
            selected = rowSelected.isSelected
        }
        .rowAnchor(rowAnchor, this)
        .then(clickModifier)
    ) {
        // Закрепленные столбцы, если они есть
        content.pinnedColumns.forEach { column ->
            Cell(
                item = row,
                column = column,
                isFixed = true,
            )
        }

        // Плавающие столбцы
        val rowOverscroll = rememberRowOverscroll()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .rowGridLine(styling.gridLines, styling.colors.divider, styling.gridLineThickness)
                .horizontalScroll(state = tableState.horizontalScrollState, overscrollEffect = rowOverscroll) // Переведем овер-скролл строки на всю таблицу.
        ) {
            content.scrollableColumns.forEach { column ->
                Cell(
                    item = row,
                    column = column,
                    isFixed = false,
                )
            }
        }
    }
}

/** Ячейка тела таблицы. **/
@Composable
private fun <T> DataTableSpec<T>.Cell(
    item: T,
    column: ResolvedColumn<T>,
    isFixed: Boolean,
) {
    val background = if (isFixed) styling.colors.pinnedBackground else Color.Unspecified
    val color = if (isFixed) styling.colors.pinnedCellContent else styling.colors.unpinnedCellContent

    Text(
        modifier = Modifier
            .height(layout.rowHeight)
            .width(column.width)
            .background(background)
            .cellGridLine(styling.gridLines, styling.colors.divider, styling.gridLineThickness)
            .padding(layout.cellPadding)
            .wrapContentHeight(layout.cellVerticalAlign),
        text = column.column.text(item),
        textAlign = column.column.textAlign,
        style = styling.cellTextStyle,
        color = color,
    )
}

/**
 * Эффект овер-скрола.
 * Нельзя использовать общий на всю таблицу, нужно получать внутри каждой строки из-за особенности Lazy-работы с элементами.
 */
@Composable
private fun <T> DataTableSpec<T>.rememberRowOverscroll(): OverscrollEffect? {
    return remember(tableState.overscroll) { tableState.overscroll?.withoutVisualEffect() }
}

/** Рисует нижнюю линию всей строки. **/
private fun Modifier.rowGridLine(
    gridLines: DataTableGridLines,
    color: Color,
    thickness: Dp,
): Modifier =
    if (!gridLines.horizontal) this
    else drawWithContent {
        drawContent()
        val stroke = thickness.toPx()
        val y = size.height - stroke / 2
        drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
    }

/** Рисует якорь на строке, если он нужен **/
private fun <T> Modifier.rowAnchor(
    anchor: RowAnchor,
    spec: DataTableSpec<T>,
): Modifier {
    val color = spec.styling.colors.anchorColor
    val anchorSize = spec.layout.anchorSize
    val anchorList = mutableListOf<Anchor>()
    if (anchor.isFirst)
        anchorList.add(Anchor(
            spec.styling.startAnchor,
            color,
            anchorSize,
            spec.content.pinnedWidth - anchorSize / 2,
            0.dp
        ))
    if (anchor.isLast)
        anchorList.add(Anchor(
            spec.styling.finishAnchor,
            color,
            anchorSize,
            spec.content.pinnedWidth - anchorSize / 2,
            spec.layout.rowHeight - anchorSize
        ))

    return this.rowAnchor(anchorList)
}

/** Рисует якорь на строке. **/
private fun Modifier.rowAnchor(
    anchorPainter: Painter,
    color: Color,
    anchorSize: Dp,
    left: Dp,
    top: Dp,
): Modifier = rowAnchor(listOf(Anchor(anchorPainter, color, anchorSize, left, top)))

/** Рисует несколько якорей на строке. **/
private fun Modifier.rowAnchor(anchorList: List<Anchor>): Modifier =
    if (anchorList.isEmpty())
        this
    else
        zIndex(1f).drawWithContent {
            drawContent()
            anchorList.forEach { anchor ->
                translate(
                    left = anchor.left.coerceAtLeast(0.dp).toPx(),
                    top = anchor.top.toPx(),
                ) {
                    with(anchor.anchorPainter) {
                        draw(
                            size = Size(anchor.anchorSize.toPx(), anchor.anchorSize.toPx()),
                            colorFilter = ColorFilter.tint(anchor.color)
                        )
                    }
                }
            }
        }

/** Рисует правую линию ячейки. **/
private fun Modifier.cellGridLine(
    gridLines: DataTableGridLines,
    color: Color,
    thickness: Dp,
): Modifier =
    if (!gridLines.vertical) this
    else drawWithContent {
        drawContent()
        val stroke = thickness.toPx()
        val x = size.width - stroke / 2
        drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
    }

/** Рисует тени для горизонтального скролла. **/
@Composable
private fun Modifier.horizontalScrollShadows(
    state: ScrollState,
    pinnedWidth: Dp,
    startShadowColor: Color,
    endShadowColor: Color,
    startShadowWidth: Dp = DataTableDefaults.StartShadowWidth,
    endShadowWidth: Dp = DataTableDefaults.EndShadowWidth,
): Modifier {
    val showStart by remember(state) { derivedStateOf { state.canScrollBackward } }
    val showEnd by remember(state) { derivedStateOf { state.canScrollForward } }
    val startAlpha by animateFloatAsState(if (showStart) 1f else 0f, label = "startShadow")
    val endAlpha by animateFloatAsState(if (showEnd) 1f else 0f, label = "endShadow")

    return drawWithContent {
        drawContent()
        val startW = startShadowWidth.toPx()
        val endW = endShadowWidth.toPx()

        if (startAlpha > 0f) {
            val x = pinnedWidth.toPx()
            drawRect(
                brush = Brush.horizontalGradient(listOf(startShadowColor, Color.Transparent), startX = x, endX = x + startW),
                topLeft = Offset(x, 0f),
                size = Size(startW, size.height),
                alpha = startAlpha,
            )
        }
        if (endAlpha > 0f) {
            val x = size.width - endW
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, endShadowColor), startX = x, endX = size.width),
                topLeft = Offset(x, 0f),
                size = Size(endW, size.height),
                alpha = endAlpha,
            )
        }
    }
}

// TODO: После выхода Material3 1.5.0 можно заменить на nonInteractiveScrollbar.
@Composable
internal fun Modifier.verticalScrollbar(
    state: ScrollableState,
    color: Color,
    topInset: Dp,
    thickness: Dp = DataTableDefaults.ScrollbarThickness,
    minThumbLength: Dp = DataTableDefaults.ScrollbarMinThumbLength,
): Modifier {
    val scrolling = state.isScrollInProgress
    val alpha by animateFloatAsState(
        targetValue = if (scrolling) 1f else 0f,
        animationSpec = if (scrolling) tween(150) else tween(300, delayMillis = 1000),
        label = "scrollbarAlpha",
    )
    val indicator = state.scrollIndicatorState ?: return this

    return drawWithContent {
        drawContent()
        val content = indicator.contentSize
        val viewport = indicator.viewportSize
        if (alpha == 0f || content <= viewport) return@drawWithContent

        val w = thickness.toPx()
        val trackTop = topInset.toPx()
        val trackHeight = size.height - trackTop
        val thumbLength = max(minThumbLength.toPx(), trackHeight * viewport / content)
        val fraction = (indicator.scrollOffset.toFloat() / (content - viewport)).coerceIn(0f, 1f)
        val top = trackTop + fraction * (trackHeight - thumbLength)

        drawRoundRect(
            color = color,
            topLeft = Offset(size.width - w, top),
            size = Size(w, thumbLength),
            cornerRadius = CornerRadius(w / 2),
            alpha = alpha,
        )
    }
}
