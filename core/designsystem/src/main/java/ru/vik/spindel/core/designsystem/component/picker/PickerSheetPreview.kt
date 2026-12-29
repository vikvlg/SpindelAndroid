package ru.vik.spindel.core.designsystem.component.picker

import androidx.compose.runtime.Composable
import ru.vik.spindel.core.designsystem.PreviewContainer
import ru.vik.spindel.core.designsystem.ScreenPreviews

/** Демо-данные для превью пикера. */
private data class PickerDemoItem(
    val id: Long,
    val name: String,
    val subtitle: String?,
)

@ScreenPreviews
@Composable
private fun PickerSheetPreview() {
    val sections = listOf(
        PickerSection(
            title = "Активные",
            items = listOf(
                PickerDemoItem(id = 1L, name = "IPA №5", subtitle = "5 окт. 2026 г."),
                PickerDemoItem(id = 2L, name = "Портер №1", subtitle = "1 окт. 2026 г."),
            )
        ),
        PickerSection(
            title = "Завершённые",
            items = listOf(
                PickerDemoItem(id = 3L, name = "Лагер №7", subtitle = "20 сент. 2026 г."),
            )
        ),
    )

    PreviewContainer {
        PickerSheet(
            title = "Выбор варки",
            sections = sections,
            selection = PickerSelection.Item(id = 1L),
            idOf = { it.id },
            itemTitle = { it.name },
            itemSubtitle = { it.subtitle },
            onItemSelected = {},
            extraItem = PickerItem(headline = "Без привязки"),
            onExtraItemClick = {},
            onDismiss = {},
        )
    }
}