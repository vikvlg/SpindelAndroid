package ru.vik.spindel.core.designsystem.component.datatable.internal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp

/** Якорь строки. **/
internal enum class RowAnchor(
    internal val isFirst: Boolean = false,
    internal val isLast: Boolean = false,
) {
    /** Обычная строка без якоря. **/
    NoAnchor(),
    /** Якорь начала диапазона. **/
    First(isFirst = true),
    /** Якорь окончания диапазона. **/
    Last(isLast = true),
    /** Оба якоря на одной строке. **/
    Booth(isFirst = true, isLast = true)
}

/** Детализация отрисовки якоря. **/
internal data class Anchor(
    val anchorPainter: Painter,
    val color: Color,
    val anchorSize: Dp,
    val left: Dp,
    val top: Dp,
)