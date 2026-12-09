package ru.vik.spindel.core.designsystem.component.datatable

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class DataTableColors(
    val headerBackground: Color,
    val pinnedBackground: Color,
    val rowBackground: Color,
    val selectedRowBackground: Color,
    val rangeSelectedRowBackground: Color,
    val anchorColor: Color,
    val headerContent: Color,
    val pinnedCellContent: Color,
    val unpinnedCellContent: Color,
    val secondaryContent: Color,
    /** TODO:
     * - Сетка между строками и столбцами (gridLine = outlineVariant)
     * - Под шапкой (headerDivider = outlineVariant)
     * - Граница закреплённого столбца (pinnedDivider = outlineVariant или outline)
     */
    val divider: Color,
    val startShadow: Color,
    val endShadow: Color,
    val scrollbarThumb: Color,
)
