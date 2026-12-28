package ru.vik.spindel.feature.rawdata

sealed interface RawDataIntent {
    /** Клик по строке: одиночное выделение или изменение диапазона выделения. **/
    data class RowClick(val metric: MetricUi) : RawDataIntent
    /** Выбор варки для отображения метрик. **/
    data class SelectBrew(val selection: BrewSelection) : RawDataIntent
    /** Долгий клик по строке: вход в режим выбора по диапазону. **/
    data class RowLongClick(val metric: MetricUi) : RawDataIntent
    /** Выход из режима выбора по диапазону. **/
    data class ExitRangeMode(val cancel: Boolean) : RawDataIntent
    /** Пакетное действие по выделенным метрикам. **/
    data class BatchAction(val action: BatchActionType) : RawDataIntent
    /** Подтверждённая смена варки для выделенных метрик. **/
    data class BatchChangeBrew(val selection: BrewSelection) : RawDataIntent
}

/** Тип пакетного действия по выделенным метрикам. **/
enum class BatchActionType {
    /** Удалить выделенные метрики. **/
    Delete,

    /** Очистить выделение. **/
    ClearSelection,
}
