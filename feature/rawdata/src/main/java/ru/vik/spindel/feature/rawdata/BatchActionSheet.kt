package ru.vik.spindel.feature.rawdata

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Всплывающее меню пакетных действий по выделенным метрикам:
 *  - изменение варки;
 *  - удаление;
 *  - очистка выделения.
 * По стилю повторяет [BrewPickerSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchActionSheet(
    onAction: (BatchActionType) -> Unit,
    onChangeBrew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    val select: (() -> Unit) -> Unit = { action ->
        action()
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Text(
            text = stringResource(R.string.rawdata_batch_action_sheet_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )

        BatchActionItem(
            icon = Icons.Filled.Edit,
            text = stringResource(R.string.rawdata_batch_action_change_brew),
            onClick = { select(onChangeBrew) },
        )
        BatchActionItem(
            icon = Icons.Filled.Delete,
            text = stringResource(R.string.rawdata_batch_action_delete),
            onClick = { select { onAction(BatchActionType.Delete) } },
        )
        BatchActionItem(
            icon = Icons.Filled.Clear,
            text = stringResource(R.string.rawdata_batch_action_clear_selection),
            onClick = { select { onAction(BatchActionType.ClearSelection) } },
        )
    }
}

/** Пункт меню пакетных действий. **/
@Composable
private fun BatchActionItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(text) },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.clickable(onClick = onClick),
    )
}