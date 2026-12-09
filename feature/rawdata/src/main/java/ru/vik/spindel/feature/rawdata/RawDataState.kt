package ru.vik.spindel.feature.rawdata

import ru.vik.spindel.core.designsystem.UiText
import kotlin.math.max
import kotlin.math.min

data class RawDataState(
    val metrics: MetricsState = MetricsState(),
    val brewPicker: BrewPickerState = BrewPickerState(),
    val brewSelector: BrewSelectorState = BrewSelection.NotSelected.toSelectorState(),
    val rangeSelection: RangeSelectionState = RangeSelectionState.NotActive,
)

/** Режим выделения строк таблицы по диапазону (MVI-состояние). */
sealed interface RangeSelectionState {
    /** Режим выделения по диапазону не активен. */
    data object NotActive : RangeSelectionState

    /** Режим выделения по диапазону активен. */
    data class Active(
        /** Индекс строки-якоря (первой строки диапазона). */
        val anchorIndex: Int,
        /** Значение true - диапазон выделения расширяет выделение пользователя, false - убирает (снимает) выделение с ранее выделенных строк. */
        val expandSelection: Boolean,
        /** Индекс конечной строки выделения. */
        val lastIndex: Int = anchorIndex,
    ) : RangeSelectionState {
        /** Текущий диапазон строк (first всегда <= last). */
        val selectRange: IntRange
            get() {
                return IntRange(min(anchorIndex, lastIndex), max(anchorIndex, lastIndex))
            }
    }
}

/** Флаг активности режима выделения по диапазону. **/
val RangeSelectionState.inRangeMode: Boolean
    get() = this is RangeSelectionState.Active

/** Диапазон выделения. **/
val RangeSelectionState.range: IntRange?
    get() = (this as? RangeSelectionState.Active)?.selectRange

/** Количество выбранных строк в диапазоне. **/
val RangeSelectionState.count: Int
    get() {
        val range = range ?: return 0
        return range.last - range.first + 1
    }

data class MetricsState(
    /** Флаг загрузки списка метрик. **/
    val isLoading: Boolean = false,
    /** Список метрик. **/
    val list: List<MetricUi> = emptyList(),
    /** Список идентификаторов выделенных строк. **/
    val selected: Set<Long> = emptySet(),
)

data class BrewPickerState(
    /** Список варок, доступных в селекторе. **/
    val brews: List<BrewUi> = emptyList(),
    /** Текущий вариант селектора варок. **/
    val selection: BrewSelection = BrewSelection.NotSelected,
    /** Количество метрик без привязки к конкретной варке. **/
    val unassignedCount: Int = 0,
)

data class BrewSelectorState(
    /** Основной заголовок селектора. **/
    val title: UiText = UiText.DynamicString(""),
    /** Подзаголовок селектора. **/
    val subtitle: String? = null,
    /** THINKING [2026.11.16]: Проверить необходимость поля и удалить, если в нем больше нет смысла. **/
    val isPlaceholder: Boolean = false,
)

// THINKING: Подходящее ли место для подобной функции?
fun BrewSelection.toSelectorState(): BrewSelectorState {
    val (title, subtitle, isPlaceholder) = when (this) {
        is BrewSelection.NotSelected -> Triple(UiText.StringResource(R.string.rawdata_brew_not_selected), null, true)
        is BrewSelection.Unassigned -> Triple(UiText.StringResource(R.string.rawdata_brew_unassigned), null, false)
        is BrewSelection.Brew -> Triple(UiText.DynamicString(brew.name), brew.dateText, false)
    }

    return BrewSelectorState(title, subtitle, isPlaceholder)
}
