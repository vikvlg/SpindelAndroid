package ru.vik.spindel.core.designsystem.component.datatable

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.vik.spindel.core.designsystem.R

enum class DataTableGridLines(
    internal val horizontal: Boolean,
    internal val vertical: Boolean,
) {
    None(horizontal = false, vertical = false),
    Horizontal(horizontal = true, vertical = false),
    Vertical(horizontal = false, vertical = true),
    All(horizontal = true, vertical = true),
}

typealias GestureCallback<T> = (T) -> Unit

object DataTableDefaults {

    // Параметры компоновки

    val HeaderHeight = 48.dp
    val RowHeight = 48.dp
    val AnchorSize = 16.dp
    val CellPadding = PaddingValues(horizontal = 8.dp)
    val ScrollbarThickness = 4.dp
    val ScrollbarMinThumbLength = 24.dp
    val headerVerticalAlign = Alignment.CenterVertically
    val cellVerticalAlign = Alignment.CenterVertically
    internal val StartShadowWidth = 8.dp
    internal val EndShadowWidth = 8.dp

    // Параметры стиля

    val GridLines = DataTableGridLines.All
    val GridLineThickness = 1.dp
    val headerTextStyle: TextStyle
        @Composable get() = MaterialTheme.typography.labelLarge
    val cellTextStyle: TextStyle
        @Composable get() = MaterialTheme.typography.bodyMedium


    // Параметры цветов

    const val SHADOW_ALPHA = 0.2f
    const val SCROLLBAR_ALPHA = 0.5f

    @Composable
    fun colors(
        headerBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        pinnedBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        rowBackground: Color = MaterialTheme.colorScheme.surface,
        selectedRowBackground: Color = MaterialTheme.colorScheme.secondaryContainer,
        rangeSelectedRowBackground: Color = MaterialTheme.colorScheme.tertiaryContainer,
        anchorColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
        headerContent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        pinnedCellContent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unpinnedCellContent: Color = MaterialTheme.colorScheme.onSurface,
        secondaryContent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        divider: Color = MaterialTheme.colorScheme.outlineVariant,
        startShadow: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = SHADOW_ALPHA),
        endShadow: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = SHADOW_ALPHA),
        scrollbarThumb: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = SCROLLBAR_ALPHA),
    ): DataTableColors = DataTableColors(
        headerBackground = headerBackground,
        pinnedBackground = pinnedBackground,
        rowBackground = rowBackground,
        selectedRowBackground = selectedRowBackground,
        rangeSelectedRowBackground = rangeSelectedRowBackground,
        anchorColor = anchorColor,
        headerContent = headerContent,
        pinnedCellContent = pinnedCellContent,
        unpinnedCellContent = unpinnedCellContent,
        secondaryContent = secondaryContent,
        divider = divider,
        startShadow = startShadow,
        endShadow = endShadow,
        scrollbarThumb = scrollbarThumb
    )

    @Composable
    fun styling(
        gridLines: DataTableGridLines = GridLines,
        gridLineThickness: Dp = GridLineThickness,
        headerTextStyle: TextStyle = DataTableDefaults.headerTextStyle,
        cellTextStyle: TextStyle = DataTableDefaults.cellTextStyle,
        startAnchor: Painter = rememberVectorPainter(image = Icons.Default.KeyboardDoubleArrowUp),
        finishAnchor: Painter = rememberVectorPainter(image = Icons.Default.KeyboardDoubleArrowDown),
    ): DataTableStyling = DataTableStyling(
        gridLines = gridLines,
        gridLineThickness = gridLineThickness,
        headerTextStyle = headerTextStyle,
        cellTextStyle = cellTextStyle,
        startAnchor = startAnchor,
        finishAnchor = finishAnchor,
    )

    @Composable
    fun layout(
        fixedRowHeader: Boolean = true,
        headerHeight: Dp = HeaderHeight,
        rowHeight: Dp = RowHeight,
        anchorSize: Dp = AnchorSize,
        cellPadding: PaddingValues = CellPadding,
        headerVerticalAlign: Alignment.Vertical = DataTableDefaults.headerVerticalAlign,
        cellVerticalAlign: Alignment.Vertical = DataTableDefaults.cellVerticalAlign,
    ): DataTableLayout = DataTableLayout(
        fixedRowHeader = fixedRowHeader,
        headerHeight = headerHeight,
        rowHeight = rowHeight,
        anchorSize = anchorSize,
        cellPadding = cellPadding,
        headerVerticalAlign = headerVerticalAlign,
        cellVerticalAlign = cellVerticalAlign,
    )

    @Composable
    fun PlaceHolder(
        @StringRes strId: Int = R.string.designsystem_datatable_empty_list,
        color: Color = colors().secondaryContent
    ) {
        Text(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentHeight(Alignment.CenterVertically),
            text = stringResource(strId),
            textAlign = TextAlign.Center,
            color = color
        )
    }
}
