package ru.vik.spindel.core.designsystem.component.datatable

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times

/** Данные столбца таблицы. **/
@Immutable
data class DataTableColumn<T>(
    /** Заголовок столбца. **/
    @StringRes val title: Int,
    /** Выравнивание текста заголовка столбца. **/
    val titleAlign: TextAlign? = TextAlign.Center,
    /** Ширина столбца. **/
    val width: Width,
    /** Выравнивание текста внутри ячейки. **/
    val textAlign: TextAlign? = null,
    /** Текст ячейки. **/
    val text: (T) -> String
) {
    /** Ширина столбца. **/
    sealed interface Width {
        /** Фиксированная ширина столбца. **/
        data class Fixed(val fixedWidth: Dp) : Width
        /** Плавающая ширина столбца. **/
        data class Flexed(val minWidth: Dp, val weight: Float = 1f) : Width
    }

    /** Возвращает ширину столбца с учетом свободного места. **/
    internal fun calcWidth(weightRatio: Dp): Dp {
        return when (width) {
            is Width.Fixed -> width.fixedWidth
            is Width.Flexed -> width.minWidth + width.weight * weightRatio
        }
    }

    /** Возвращает минимальную ширину столбца. **/
    internal fun minWidth(): Dp {
        return when (width) {
            is Width.Fixed -> width.fixedWidth
            is Width.Flexed -> width.minWidth
        }
    }

    /** Возвращает вес ширины колонки. **/
    internal fun weight(): Float {
        return when (width) {
            is Width.Fixed -> 0f
            is Width.Flexed -> width.weight
        }
    }
}
