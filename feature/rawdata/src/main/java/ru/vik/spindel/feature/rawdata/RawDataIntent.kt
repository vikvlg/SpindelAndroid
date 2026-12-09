package ru.vik.spindel.feature.rawdata

sealed interface RawDataIntent {
    /** Клик по строке: одиночное выделение или изменение диапазона выделения. **/
    data class RowClick(val metric: MetricUi) : RawDataIntent
    data class SelectBrew(val selection: BrewSelection) : RawDataIntent
    /** Долгий клик по строке: вход в режим выбора по диапазону. **/
    data class RowLongClick(val metric: MetricUi) : RawDataIntent
    data class ExitRangeMode(val cancel: Boolean) : RawDataIntent
}
