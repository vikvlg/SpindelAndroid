package ru.vik.spindel.core.designsystem.component.datatable.internal

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.vik.spindel.core.designsystem.component.datatable.DataTableColors
import ru.vik.spindel.core.designsystem.component.datatable.DataTableColumn
import ru.vik.spindel.core.designsystem.component.datatable.DataTableGridLines
import ru.vik.spindel.core.designsystem.component.datatable.DataTableState
import ru.vik.spindel.core.designsystem.component.datatable.GestureCallback

/** UI-параметры таблицы. **/
@ConsistentCopyVisibility
@Immutable
internal data class DataTableSpec<T> private constructor(
    /** Размеры, отступы, позиционирование заголовка. **/
    val layout: LayoutSpec,
    /** Цвета, сетка, шрифты **/
    val styling: StylingSpec,
    /** Обработчики кликов. **/
    val callbacks: Callbacks<T>,
    /** Контент: закрепленные/скроллируемые колонки. **/
    val content: ContentSpec<T>,
    /** Состояние прокрутки таблицы. **/
    val tableState: DataTableState,
) {
    /** Размеры, отступы и позиционирование. **/
    internal data class LayoutSpec(
        val fixedRowHeader: Boolean,
        val headerHeight: Dp,
        val fixedHeaderHeight: Dp,
        val rowHeight: Dp,
        val cellPadding: PaddingValues,
        val headerVerticalAlign: Alignment.Vertical,
        val cellVerticalAlign: Alignment.Vertical,
    )

    /** Визуальное оформление. **/
    internal data class StylingSpec(
        val colors: DataTableColors,
        val gridLines: DataTableGridLines,
        val gridLineThickness: Dp,
        val headerTextStyle: TextStyle,
        val cellTextStyle: TextStyle,
    )

    /** Обработчики событий. **/
    internal data class Callbacks<T>(
        val onRowClick: GestureCallback<T>?,
        val onRowLongClick: GestureCallback<T>?,
    )

    /** Контент таблицы. **/
    internal data class ContentSpec<T>(
        val pinnedColumns: List<ResolvedColumn<T>>,
        val scrollableColumns: List<ResolvedColumn<T>>,
        val pinnedWidth: Dp,
    )

    internal companion object {
        /** Билдер UI-параметров. **/
        fun <T> builder(): Builder<T> = Builder()
    }

    /** Билдер-класс для пошагового создания DataTableSpec. */
    internal class Builder<T> {
        private var _layout: LayoutSpec? = null
        private var _styling: StylingSpec? = null
        private var _callbacks: Callbacks<T>? = null
        private var _content: ContentSpec<T>? = null
        private var _tableState: DataTableState? = null

        fun layout(
            fixedRowHeader: Boolean,
            headerHeight: Dp,
            fixedHeaderHeight: Dp,
            rowHeight: Dp,
            cellPadding: PaddingValues,
            headerVerticalAlign: Alignment.Vertical,
            cellVerticalAlign: Alignment.Vertical,
        ): Builder<T> {
            _layout = LayoutSpec(
                fixedRowHeader = fixedRowHeader,
                headerHeight = headerHeight,
                fixedHeaderHeight = fixedHeaderHeight,
                rowHeight = rowHeight,
                cellPadding = cellPadding,
                headerVerticalAlign = headerVerticalAlign,
                cellVerticalAlign = cellVerticalAlign,
            )
            return this
        }

        fun styling(
            colors: DataTableColors,
            gridLines: DataTableGridLines,
            gridLineThickness: Dp,
            headerTextStyle: TextStyle,
            cellTextStyle: TextStyle,
        ): Builder<T> {
            _styling = StylingSpec(
                colors = colors,
                gridLines = gridLines,
                gridLineThickness = gridLineThickness,
                headerTextStyle = headerTextStyle,
                cellTextStyle = cellTextStyle,
            )
            return this
        }

        fun callbacks(
            onRowClick: GestureCallback<T>?,
            onRowLongClick: GestureCallback<T>?,
        ): Builder<T> {
            _callbacks = Callbacks(
                onRowClick = onRowClick,
                onRowLongClick = onRowLongClick,
            )
            return this
        }

        fun content(
            pinnedColumns: List<ResolvedColumn<T>>,
            scrollableColumns: List<ResolvedColumn<T>>,
        ): Builder<T> {
            _content = ContentSpec(
                pinnedColumns = pinnedColumns,
                scrollableColumns = scrollableColumns,
                pinnedWidth = pinnedColumns.sumOf { it.width }
            )
            return this
        }

        fun state(tableState: DataTableState): Builder<T> {
            this._tableState = tableState
            return this
        }

        fun build(): DataTableSpec<T> {
            return DataTableSpec(
                layout = _layout ?: throw IllegalStateException("LayoutSpec not set"),
                styling = _styling ?: throw IllegalStateException("StylingSpec not set"),
                callbacks = _callbacks ?: throw IllegalStateException("Callbacks not set"),
                content = _content ?: throw IllegalStateException("ContentSpec not set"),
                tableState = _tableState ?: throw IllegalStateException("tableState not set"),
            )
        }
    }
}

/** UI-параметры столбца таблицы. **/
internal data class ResolvedColumn<T>(
    val column: DataTableColumn<T>,
    val width: Dp,
)

/** Суммирование Dp-параметра. **/
private inline fun <T> Iterable<T>.sumOf(selector: (T) -> Dp): Dp {
    var sum = 0f
    for (element in this) {
        sum += selector(element).value
    }
    return sum.dp
}