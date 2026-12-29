package ru.vik.spindel.core.designsystem.component.picker

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.vik.spindel.core.designsystem.R

/**
 * Всплывающий пикер с поиском и секциями.
 *
 * Доменно-независимый: элементы передаются секциями [sections],
 * идентичность определяется лямбдой [idOf], отображение — [itemTitle]/[itemSubtitle].
 *
 * @param title Заголовок пикера.
 * @param sections Секции элементов (пустые секции скрываются).
 * @param selection Текущий выбор; определяет подсветку выбранного элемента.
 * @param idOf Идентификатор элемента для сравнения с [selection].
 * @param itemTitle Отображаемое имя элемента (используется и для поиска).
 * @param itemSubtitle Дополнительный текст элемента; `null` — не отображается.
 * @param onItemSelected Выбор элемента.
 * @param extraItem Дополнительный элемент сверху (например, «Без привязки»).
 * @param onExtraItemClick Клик по [extraItem].
 * @param onDismiss Закрытие пикера.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Any> PickerSheet(
    title: String,
    sections: List<PickerSection<T>>,
    selection: PickerSelection,
    idOf: (T) -> Long,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String?,
    onItemSelected: (T) -> Unit,
    extraItem: PickerItem? = null,
    onExtraItemClick: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    // Сразу на всю высоту: верхние секции видны без прокрутки
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()

    // В режиме поиска фильтруем элементы внутри секций, пустые секции скрываем
    val visibleSections = remember(sections, q, itemTitle) {
        if (q.isEmpty()) sections
        else sections.mapNotNull { section ->
            val filtered = section.items.filter { itemTitle(it).contains(q, ignoreCase = true) }
            if (filtered.isEmpty()) null else section.copy(items = filtered)
        }
    }

    val isNothingFound = q.isNotEmpty() && visibleSections.isEmpty() && extraItem == null

    // Закрытие пикера с анимацией скрытия
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )

        PickerSearchField(
            query = query,
            onQueryChange = { query = it },
        )

        LazyColumn {
            if (extraItem != null && onExtraItemClick != null) {
                item(key = "picker_extra") {
                    PickerListItem(
                        headline = extraItem.headline,
                        supporting = extraItem.supporting,
                        selected = selection is PickerSelection.Unassigned,
                        onClick = {
                            onExtraItemClick()
                            dismiss()
                        },
                    )
                    HorizontalDivider()
                }
            }

            if (isNothingFound) {
                item(key = "picker_nothing_found") {
                    Text(
                        text = stringResource(R.string.designsystem_picker_nothing_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                visibleSections.forEach { section ->
                    pickerSection(
                        title = section.title,
                        items = section.items,
                        idOf = idOf,
                        itemTitle = itemTitle,
                        itemSubtitle = itemSubtitle,
                        selection = selection,
                        onItemSelected = { item ->
                            onItemSelected(item)
                            dismiss()
                        },
                    )
                }
            }
        }
    }
}

/** Секция пикера с липким заголовком. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
private fun <T : Any> LazyListScope.pickerSection(
    title: String,
    items: List<T>,
    idOf: (T) -> Long,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String?,
    selection: PickerSelection,
    onItemSelected: (T) -> Unit,
) {
    if (items.isEmpty()) return

    stickyHeader(key = "picker_header_$title") {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .background(BottomSheetDefaults.ContainerColor) // чтобы под заголовком не просвечивали пункты
                .padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
    items(items, key = { idOf(it) }) { item ->
        PickerListItem(
            headline = itemTitle(item),
            supporting = itemSubtitle(item),
            selected = selection is PickerSelection.Item && selection.id == idOf(item),
            onClick = { onItemSelected(item) },
        )
    }
}

/** Элемент списка пикера. */
@Composable
private fun PickerListItem(
    headline: String,
    supporting: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(headline, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = supporting?.let { { Text(it) } },
        trailingContent = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                Color.Transparent
            },
        ),
        modifier = Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onClick,
        ),
    )
}

/** Поле поиска внутри пикера. */
@Composable
private fun PickerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.designsystem_picker_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.designsystem_picker_clear),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}