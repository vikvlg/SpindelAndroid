package ru.vik.spindel.core.designsystem.component.picker

/** Секция пикера: заголовок и список элементов. **/
data class PickerSection<T>(
    val title: String,
    val items: List<T>,
)

/** Дополнительный элемент пикера (например, «Без привязки»). **/
data class PickerItem(
    val headline: String,
    val supporting: String? = null,
)