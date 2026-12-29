package ru.vik.spindel.feature.devices.edit

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.vik.spindel.core.designsystem.PreviewContainer
import ru.vik.spindel.core.designsystem.ScreenPreviews
import ru.vik.spindel.feature.devices.DevicePreviewData
import ru.vik.spindel.feature.devices.R
import ru.vik.spindel.feature.devices.brew.BrewPickerSheet
import ru.vik.spindel.feature.devices.brew.BrewSelection
import ru.vik.spindel.feature.devices.brew.BrewSelectorTitle

@Composable
fun DeviceEditRoute(
    onBackClick: () -> Unit,
    viewModel: DeviceEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Показать ошибку пользователю через Toast.
    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DeviceEditEffect.ShowError ->
                    Toast.makeText(
                        context,
                        effect.message.asString(context),
                        Toast.LENGTH_LONG
                    ).show()
            }
        }
    }

    DeviceEditScreen(
        state = state,
        onIntent = viewModel::handleIntent,
        onBackClick = onBackClick
    )
}

/** Экран редактирования устройства. */
@Composable
fun DeviceEditScreen(
    state: DeviceEditState,
    onIntent: (DeviceEditIntent) -> Unit,
    onBackClick: () -> Unit,
) {
    var showBrewPicker by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Column(modifier = Modifier.padding(16.dp)) {
                val device = state.device
                if (device == null) {
                    Text(
                        text = stringResource(R.string.devices_edit_not_found),
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.devices_edit_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.devices_edit_back)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Имя устройства — редактируемое поле
                    OutlinedTextField(
                        value = state.nameDraft,
                        onValueChange = { onIntent(DeviceEditIntent.NameChanged(it)) },
                        label = { Text(stringResource(R.string.devices_edit_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Выбор варки устройства
                    Text(
                        text = stringResource(R.string.devices_edit_brew_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    BrewSelectorTitle(
                        title = state.brewSelection.toTitle(state),
                        subtitle = state.brewSelection.toSubtitle(state),
                        isPlaceholder = state.brewSelection is BrewSelection.Unassigned,
                        expanded = showBrewPicker,
                        onClick = { showBrewPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Параметры устройства
                    KeyValueRow(
                        key = stringResource(R.string.devices_edit_id),
                        value = device.id.toString()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { onIntent(DeviceEditIntent.SaveDevice) },
                        enabled = !state.isSaving && state.hasChanges(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                if (state.isSaving) R.string.devices_edit_saving
                                else R.string.devices_edit_save
                            )
                        )
                    }
                } // if device
            }
        }
    }

    if (showBrewPicker) {
        // Пикер переиспользуется с текущим выбором,
        // чтобы выбранная варка была подсвечена галочкой.
        BrewPickerSheet(
            brews = state.brews,
            selection = state.brewSelection,
            onSelect = { selection -> onIntent(DeviceEditIntent.BrewSelected(selection)) },
            onDismiss = { showBrewPicker = false },
        )
    }
}

/** Заголовок поля выбора варки. */
@Composable
private fun BrewSelection.toTitle(state: DeviceEditState): String {
    return when (this) {
        is BrewSelection.Unassigned ->
            stringResource(R.string.devices_brew_unassigned)
        is BrewSelection.Brew ->
            name.ifBlank { stringResource(R.string.devices_edit_brew_id_empty) }
    }
}

/** Подзаголовок поля выбора варки — дата выбранной варки. */
@Composable
private fun BrewSelection.toSubtitle(state: DeviceEditState): String? {
    if (this !is BrewSelection.Brew) return null
    val brew = state.brews.firstOrNull { it.id == brewId }
    return brew?.dateText
}

/** Есть ли несохранённые изменения на экране. **/
private fun DeviceEditState.hasChanges(): Boolean {
    val device = device ?: return false
    val isNameChanged = nameDraft.isNotBlank() && nameDraft.trim() != device.name
    val isBrewChanged = brewSelection.brewId != device.brewId
    return isNameChanged || isBrewChanged
}

/** Строка "ключ — значение". */
@Composable
private fun KeyValueRow(
    key: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = key,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@ScreenPreviews
@Composable
private fun DeviceEditLoadingPreview() {
    PreviewContainer {
        DeviceEditScreen(
            state = DeviceEditState(isLoading = true),
            onIntent = {},
            onBackClick = {}
        )
    }
}

@ScreenPreviews
@Composable
private fun DeviceEditContentPreview() {
    val device = DevicePreviewData.deviceList.first()
    val brew = DevicePreviewData.brewList.first()
    PreviewContainer {
        DeviceEditScreen(
            state = DeviceEditState(
                device = device,
                nameDraft = device.name,
                brews = DevicePreviewData.brewList,
                brewSelection = BrewSelection.Brew(brew.id, brew.name)
            ),
            onIntent = {},
            onBackClick = {}
        )
    }
}

@ScreenPreviews
@Composable
private fun DeviceEditNotFoundPreview() {
    PreviewContainer {
        DeviceEditScreen(
            state = DeviceEditState(),
            onIntent = {},
            onBackClick = {}
        )
    }
}