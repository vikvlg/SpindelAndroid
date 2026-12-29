package ru.vik.spindel.feature.devices.list

import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.vik.spindel.core.designsystem.PreviewContainer
import ru.vik.spindel.core.designsystem.ScreenPreviews
import ru.vik.spindel.feature.devices.DevicePreviewData
import ru.vik.spindel.feature.devices.R
import ru.vik.spindel.feature.devices.model.DeviceUi

@Composable
fun DeviceListRoute(
    onDeviceClick: (deviceId: Long) -> Unit,
    viewModel: DeviceListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Сообщение об ошибке
    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DeviceListEffect.ShowError ->
                    Toast.makeText(
                        context,
                        effect.message.asString(context),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }

    DeviceListScreen(
        state = state,
        onIntent = viewModel::handleIntent,
        onDeviceClick = onDeviceClick
    )
}

/** Экран со списком устройств. */
@Composable
fun DeviceListScreen(
    state: DeviceListState,
    onIntent: (intent: DeviceListIntent) -> Unit,
    onDeviceClick: (deviceId: Long) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var deviceToDelete by remember { mutableStateOf<DeviceUi?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.devices_list_add)
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top), // Убираем нижний отступ
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (state.deviceList.isEmpty() && state.isFirstLoading && state.isLoading) {
                // Если данных вообще нет и идет первая подгрузка, то покажем только значок подгрузки
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { onIntent(DeviceListIntent.RefreshDeviceList) },
                    state = rememberPullToRefreshState(),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Список устройств
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.deviceList.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier.fillParentMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.devices_list_empty),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        } else {
                            items(
                                items = state.deviceList,
                                key = { device -> device.id }
                            ) { device ->
                                DeviceItemRow(
                                    device = device,
                                    onDeviceClick = onDeviceClick,
                                    onDeleteClick = { deviceToDelete = it }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddDeviceDialog(
            onConfirm = { name ->
                showAddDialog = false
                onIntent(DeviceListIntent.AddDevice(name))
            },
            onDismiss = { showAddDialog = false }
        )
    }

    deviceToDelete?.let { device ->
        DeleteDeviceDialog(
            deviceName = device.name,
            onConfirm = {
                deviceToDelete = null
                onIntent(DeviceListIntent.DeleteDevice(device.id))
            },
            onDismiss = { deviceToDelete = null }
        )
    }
}

/** Элемент устройства. */
@Composable
fun DeviceItemRow(
    device: DeviceUi,
    onDeviceClick: (deviceId: Long) -> Unit,
    onDeleteClick: (DeviceUi) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var pressOffset by remember { mutableStateOf(Offset.Zero) }

    // Переводим координаты тапа в DP
    val density = LocalDensity.current
    val tapDpOffset = remember(pressOffset, density) {
        with(density) {
            DpOffset(pressOffset.x.toDp(), pressOffset.y.toDp())
        }
    }

    Box {
        // Элемент устройства
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(device.id) {
                    detectTapGestures(
                        onTap = { onDeviceClick(device.id) },
                        onLongPress = { offset ->
                            pressOffset = offset
                            showMenu = true
                        }
                    )
                }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = device.name, style = MaterialTheme.typography.titleMedium)
            }
        }

        // Всплывающее меню
        Box(
            // Смещаем Box в позицию тапа
            modifier = Modifier.offset(x = tapDpOffset.x, y = tapDpOffset.y)
        ) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.devices_list_menu_delete)) },
                    onClick = {
                        showMenu = false
                        onDeleteClick(device)
                    }
                )
            }
        }
    }
}

/** Диалог добавления нового устройства. */
@Composable
private fun AddDeviceDialog(
    onConfirm: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var deviceName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.devices_add_dialog_title)) },
        text = {
            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text(stringResource(R.string.devices_add_dialog_label)) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(deviceName) },
                enabled = deviceName.isNotBlank()
            ) {
                Text(stringResource(R.string.devices_add_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.devices_add_dialog_cancel))
            }
        }
    )
}

/** Диалог подтверждения удаления устройства. */
@Composable
private fun DeleteDeviceDialog(
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.devices_delete_dialog_title)) },
        text = {
            Text(stringResource(R.string.devices_delete_dialog_message, deviceName))
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.devices_delete_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.devices_delete_dialog_cancel))
            }
        }
    )
}

@ScreenPreviews
@Composable
private fun DeviceListFirstLoadingPreview() {
    PreviewContainer {
        DeviceListScreen(
            state = DeviceListState(isFirstLoading = true, isLoading = true, deviceList = emptyList()),
            onIntent = {},
            onDeviceClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun DeviceListAnotherLoadingPreview() {
    PreviewContainer {
        DeviceListScreen(
            state = DeviceListState(isFirstLoading = false, isLoading = true, deviceList = DevicePreviewData.deviceList),
            onIntent = {},
            onDeviceClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun DeviceListContentPreview() {
    PreviewContainer {
        DeviceListScreen(
            state = DeviceListState(isFirstLoading = false, isLoading = false, deviceList = DevicePreviewData.deviceList),
            onIntent = {},
            onDeviceClick = {},
        )
    }
}