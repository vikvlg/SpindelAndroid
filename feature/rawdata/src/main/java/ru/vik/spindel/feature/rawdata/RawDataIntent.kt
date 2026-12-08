package ru.vik.spindel.feature.rawdata

sealed interface RawDataIntent {
    data class ChangeRowSelected(val id: Long) : RawDataIntent
    data class SelectBrew(val selection: BrewSelection) : RawDataIntent
    data class EnterRangeSelectionMode(val index: Int, val anchorSelected: Boolean) : RawDataIntent
    data class UpdateRangeLast(val index: Int) : RawDataIntent
    data class ExitRangeMode(val cancel: Boolean) : RawDataIntent
}
