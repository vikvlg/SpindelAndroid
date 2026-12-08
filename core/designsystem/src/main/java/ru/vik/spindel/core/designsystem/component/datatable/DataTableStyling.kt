package ru.vik.spindel.core.designsystem.component.datatable

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

@Immutable
data class DataTableStyling(
    val gridLines: DataTableGridLines,
    val gridLineThickness: Dp,
    val headerTextStyle: TextStyle,
    val cellTextStyle: TextStyle,
    val startAnchor: Painter,
    val finishAnchor: Painter,
)