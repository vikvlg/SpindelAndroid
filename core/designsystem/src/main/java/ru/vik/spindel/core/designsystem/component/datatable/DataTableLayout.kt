package ru.vik.spindel.core.designsystem.component.datatable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Размеры, отступы и позиционирование. **/
@Immutable
data class DataTableLayout(
    val fixedRowHeader: Boolean,
    val headerHeight: Dp,
    val rowHeight: Dp,
    val anchorSize: Dp,
    val cellPadding: PaddingValues,
    val headerVerticalAlign: Alignment.Vertical,
    val cellVerticalAlign: Alignment.Vertical,
) {
    internal val fixedHeaderHeight: Dp
        get() = if (fixedRowHeader) headerHeight else 0.dp
}
